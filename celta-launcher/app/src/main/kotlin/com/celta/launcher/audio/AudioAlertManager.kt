package com.celta.launcher.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Interface ouvinte do ciclo de reprodução de voz do Jarvis.
 * Permite que o microfone / Speech-to-Text pause imediatamente a escuta enquanto o Jarvis fala,
 * impedindo retroalimentação acústica (eco) e a auto-chamada acidental.
 */
interface AudioPlaybackListener {
    fun onPlaybackStarted()
    fun onPlaybackFinished()
}

/**
 * Voz do J.A.R.V.I.S.
 *
 * - Clipes pré-renderizados com voz neural masculina pt-BR (Piper faber) em assets/jarvis/<chave>.wav.
 *   Priorizados para máxima fidelidade e funcionamento 100% offline em centrais multimídia automotivas.
 * - Detecção automática de motor de TTS: se ausente no sistema (como na multimídia ADAK K2401),
 *   utiliza mapeamento semântico direto para os clipes WAV neurais.
 * - Supressão de eco / Anti-auto-chamada através de [AudioPlaybackListener].
 * - Audio Ducking: atenua suavemente o som de fundo enquanto fala.
 * - Suporte a modo mudo e interrupção imediata (stop/silêncio).
 */
class AudioAlertManager(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) : TextToSpeech.OnInitListener {

    companion object {
        const val JARVIS_PITCH = 1.0f
        const val JARVIS_SPEECH_RATE = 0.97f
    }

    private val TAG = "JarvisVoice"
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var sequenceJob: Job? = null

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var queuedSpeech: Pair<String, Boolean>? = null
    private var queuedFallbackClip: JarvisClip? = null
    private var ttsInitFailed = false

    var playbackListener: AudioPlaybackListener? = null

    @Volatile
    var isSpeaking: Boolean = false
        private set

    @Volatile
    var isJarvisMuted: Boolean = false
        private set

    private var isAudioDucked = false
    private var focusRequest: AudioFocusRequest? = null

    private val finishRunnable = Runnable {
        isSpeaking = false
        duckAudio(false)
        Log.d(TAG, "Jarvis áudio finalizado - microfone liberado após dissipação de eco.")
        playbackListener?.onPlaybackFinished()
    }

    init {
        // Verifica se o dispositivo possui serviço de TTS registrado
        val hasTts = isTtsEngineAvailable()
        if (hasTts) {
            try {
                Log.i(TAG, "Mecanismo TTS detectado. Inicializando suporte a TTS dinâmico...")
                tts = TextToSpeech(appContext, this)
                // Timeout de segurança: se onInit não responder em 1.5s, cai para modo WAV
                mainHandler.postDelayed({
                    if (!ttsReady && !ttsInitFailed) {
                        Log.w(TAG, "TTS não respondeu a tempo; ativando modo 100% WAV neural.")
                        ttsInitFailed = true
                        queuedSpeech?.let { (text, _) ->
                            queuedSpeech = null
                            queuedFallbackClip?.let { playWav(it) }
                            queuedFallbackClip = null
                            Log.w(TAG, "TTS indisponível para resposta dinâmica: $text")
                        }
                    }
                }, 1500L)
            } catch (e: Exception) {
                Log.w(TAG, "Falha ao inicializar TextToSpeech", e)
                ttsInitFailed = true
            }
        } else {
            Log.i(TAG, "Dispositivo sem TTS instalado (padrão em multimídias automotivas). Modo WAV neural ativo.")
            ttsInitFailed = true
        }

        // Toca a saudação de inicialização do Jarvis após breve atraso para layout da UI
        mainHandler.postDelayed({
            play(JarvisClip.BOOT)
        }, 700L)
    }

    private fun isTtsEngineAvailable(): Boolean {
        return try {
            val intent = Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE)
            val services = appContext.packageManager.queryIntentServices(intent, 0)
            services.isNotEmpty()
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Audio Ducking: reduz o volume da música de fundo para o motorista
     * escutar o Jarvis com clareza.
     */
    fun duckAudio(duck: Boolean) {
        try {
            if (duck) {
                if (!isAudioDucked) {
                    isAudioDucked = true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                            .setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build()
                            )
                            .setAcceptsDelayedFocusGain(false)
                            .setWillPauseWhenDucked(false)
                            .build()
                        focusRequest = req
                        audioManager.requestAudioFocus(req)
                    } else {
                        @Suppress("DEPRECATION")
                        audioManager.requestAudioFocus(
                            null,
                            AudioManager.STREAM_MUSIC,
                            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                        )
                    }
                    Log.d(TAG, "Audio Ducking ativado.")
                }
            } else {
                if (isAudioDucked) {
                    isAudioDucked = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                    } else {
                        @Suppress("DEPRECATION")
                        audioManager.abandonAudioFocus(null)
                    }
                    Log.d(TAG, "Audio Ducking desativado.")
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao gerenciar AudioFocus/Ducking", e)
        }
    }

    /**
     * Interrompe instantaneamente qualquer fala ativa do Jarvis (comando "silêncio" ou "parar").
     */
    fun stopSpeaking() {
        sequenceJob?.cancel()
        sequenceJob = null
        mainHandler.removeCallbacks(finishRunnable)
        try {
            player?.stop()
            player?.reset()
        } catch (e: Exception) {
            Log.w(TAG, "Erro ao parar MediaPlayer", e)
        }
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Erro ao parar TTS", e)
        }
        isSpeaking = false
        duckAudio(false)
        playbackListener?.onPlaybackFinished()
    }

    /**
     * Ativa ou desativa o modo silencioso do Jarvis.
     */
    fun setJarvisMuted(muted: Boolean, stopImmediately: Boolean = false) {
        isJarvisMuted = muted
        if (muted && stopImmediately) {
            stopSpeaking()
        }
    }

    private fun notifyStarted() {
        mainHandler.removeCallbacks(finishRunnable)
        isSpeaking = true
        duckAudio(true)
        Log.d(TAG, "Jarvis iniciou fala - pausando escuta do microfone.")
        playbackListener?.onPlaybackStarted()
    }

    private fun notifyFinished() {
        mainHandler.removeCallbacks(finishRunnable)
        // Aguarda 650ms para que o som dos alto-falantes se dissipe na cabine do carro
        mainHandler.postDelayed(finishRunnable, 650L)
    }

    private var lastWarningTempTime = 0L
    private var lastCriticalTempTime = 0L
    private var lastFuelAlertTime = 0L
    private var lastAlternatorTime = 0L
    private var lastScannerWaitingAlertTime = 0L
    private var lastStaleTelemetryAlertTime = 0L
    private var lastNoResponseAlertTime = 0L

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            ttsInitFailed = true
            ttsReady = false
            Log.e(TAG, "TTS indisponível (status=$status); usando clipes WAV locais.")
            queuedFallbackClip?.let { playWav(it) }
            queuedFallbackClip = null
            queuedSpeech = null
            return
        }
        val ptBr = Locale.forLanguageTag("pt-BR")
        val languageStatus = tts?.setLanguage(ptBr) ?: TextToSpeech.LANG_NOT_SUPPORTED
        if (languageStatus == TextToSpeech.LANG_MISSING_DATA || languageStatus == TextToSpeech.LANG_NOT_SUPPORTED) {
            ttsInitFailed = true
            ttsReady = false
            Log.e(TAG, "Idioma pt-BR indisponível no TTS (status=$languageStatus); usando WAV local.")
            queuedFallbackClip?.let { playWav(it) }
            queuedFallbackClip = null
            queuedSpeech = null
            return
        }
        tts?.setPitch(JARVIS_PITCH)
        tts?.setSpeechRate(JARVIS_SPEECH_RATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            tts?.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
        }
        tts?.voices
            ?.filter { it.locale.language == "pt" && it.locale.country == "BR" && !it.isNetworkConnectionRequired }
            ?.sortedWith(compareByDescending<android.speech.tts.Voice> { it.quality }
                .thenBy { it.latency }.thenBy { it.name })
            ?.firstOrNull()
            ?.let { tts?.voice = it; Log.i(TAG, "Voz TTS selecionada: ${it.name}") }

        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                notifyStarted()
            }

            override fun onDone(utteranceId: String?) {
                notifyFinished()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                notifyFinished()
            }
        })

        ttsInitFailed = false
        ttsReady = true
        queuedSpeech?.let { (text, flush) ->
            queuedSpeech = null
            val fallback = queuedFallbackClip
            queuedFallbackClip = null
            speak(text, flush, fallback)
        }
    }

    /**
     * Toca um clipe pré-gravado do Jarvis em alta fidelidade neural (WAV).
     */
    fun play(clip: JarvisClip) {
        if (isJarvisMuted) {
            Log.d(TAG, "Jarvis no modo mudo. Clipe ${clip.file} suprimido.")
            return
        }
        playWavFile(clip.file, "fish_jarvis")
    }

    private fun playWav(clip: JarvisClip, folder: String = "fish_jarvis") = playWavFile(clip.file, folder)

    private fun playWavFile(name: String, folder: String) {
        mainHandler.post {
            try {
                notifyStarted()
                player?.let {
                    try {
                        if (it.isPlaying) it.stop()
                        it.release()
                    } catch (ignored: Exception) {}
                    player = null
                }

                val afd = try {
                    appContext.assets.openFd("$folder/$name.wav")
                } catch (e: Exception) {
                    try {
                        appContext.assets.openFd("jarvis/$name.wav")
                    } catch (e2: Exception) {
                        Log.w(TAG, "Arquivo de áudio $name.wav não encontrado em $folder nem em jarvis", e2)
                        notifyFinished()
                        return@post
                    }
                }
                val mp = MediaPlayer()
                player = mp

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    mp.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                } else {
                    @Suppress("DEPRECATION")
                    mp.setAudioStreamType(AudioManager.STREAM_MUSIC)
                }

                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()

                mp.setOnCompletionListener {
                    try {
                        it.release()
                    } catch (ignored: Exception) {}
                    if (player === it) player = null
                    notifyFinished()
                }

                mp.setOnErrorListener { mpErr, what, extra ->
                    Log.e(TAG, "MediaPlayer erro ao tocar $name: what=$what, extra=$extra")
                    try {
                        mpErr.release()
                    } catch (ignored: Exception) {}
                    if (player === mpErr) player = null
                    notifyFinished()
                    true
                }

                mp.prepare()
                mp.start()
                Log.i(TAG, "Reproduzindo clipe Jarvis: $name.wav")
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao reproduzir clipe WAV: $name", e)
                notifyFinished()
            }
        }
    }

    private fun writeWavHeader(
        out: OutputStream,
        pcmDataSize: Int,
        channels: Short = 1,
        sampleRate: Int = 44100,
        bitsPerSample: Short = 16
    ) {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val totalDataLen = pcmDataSize + 36

        val header = ByteArray(44)
        header[0] = 'R'.code.toByte()
        header[1] = 'I'.code.toByte()
        header[2] = 'F'.code.toByte()
        header[3] = 'F'.code.toByte()
        header[4] = (totalDataLen and 0xff).toByte()
        header[5] = ((totalDataLen shr 8) and 0xff).toByte()
        header[6] = ((totalDataLen shr 16) and 0xff).toByte()
        header[7] = ((totalDataLen shr 24) and 0xff).toByte()
        header[8] = 'W'.code.toByte()
        header[9] = 'A'.code.toByte()
        header[10] = 'V'.code.toByte()
        header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte()
        header[13] = 'm'.code.toByte()
        header[14] = 't'.code.toByte()
        header[15] = ' '.code.toByte()
        header[16] = 16
        header[17] = 0
        header[18] = 0
        header[19] = 0
        header[20] = 1 // PCM
        header[21] = 0
        header[22] = (channels.toInt() and 0xff).toByte()
        header[23] = ((channels.toInt() shr 8) and 0xff).toByte()
        header[24] = (sampleRate and 0xff).toByte()
        header[25] = ((sampleRate shr 8) and 0xff).toByte()
        header[26] = ((sampleRate shr 16) and 0xff).toByte()
        header[27] = ((sampleRate shr 24) and 0xff).toByte()
        header[28] = (byteRate and 0xff).toByte()
        header[29] = ((byteRate shr 8) and 0xff).toByte()
        header[30] = ((byteRate shr 16) and 0xff).toByte()
        header[31] = ((byteRate shr 24) and 0xff).toByte()
        header[32] = (blockAlign.toInt() and 0xff).toByte()
        header[33] = ((blockAlign.toInt() shr 8) and 0xff).toByte()
        header[34] = (bitsPerSample.toInt() and 0xff).toByte()
        header[35] = ((bitsPerSample.toInt() shr 8) and 0xff).toByte()
        header[36] = 'd'.code.toByte()
        header[37] = 'a'.code.toByte()
        header[38] = 't'.code.toByte()
        header[39] = 'a'.code.toByte()
        header[40] = (pcmDataSize and 0xff).toByte()
        header[41] = ((pcmDataSize shr 8) and 0xff).toByte()
        header[42] = ((pcmDataSize shr 16) and 0xff).toByte()
        header[43] = ((pcmDataSize shr 24) and 0xff).toByte()

        out.write(header, 0, 44)
    }

    private suspend fun buildConcatenatedWavFile(
        fileNames: List<String>,
        folder: String
    ): File? = withContext(ioDispatcher) {
        val pcmStream = ByteArrayOutputStream()
        val buffer = ByteArray(4096)

        for (name in fileNames) {
            var inputStream: InputStream? = null
            try {
                inputStream = appContext.assets.open("$folder/$name.wav")
            } catch (e: Exception) {
                try {
                    inputStream = appContext.assets.open("jarvis/$name.wav")
                } catch (e2: Exception) {
                    Log.w(TAG, "Arquivo de áudio $name.wav não encontrado na sequência")
                }
            }

            inputStream?.use { stream ->
                var bytesToSkip = 44L
                while (bytesToSkip > 0) {
                    val skipped = stream.skip(bytesToSkip)
                    if (skipped <= 0) {
                        if (stream.read() == -1) break
                        bytesToSkip--
                    } else {
                        bytesToSkip -= skipped
                    }
                }
                var bytesRead: Int
                while (stream.read(buffer).also { bytesRead = it } != -1) {
                    pcmStream.write(buffer, 0, bytesRead)
                }
            }
        }

        val pcmData = pcmStream.toByteArray()
        if (pcmData.isEmpty()) {
            Log.w(TAG, "Nenhum dado PCM concatenado para a sequência")
            return@withContext null
        }

        val cacheFile = File(appContext.cacheDir, "jarvis_sequence.wav")
        FileOutputStream(cacheFile).use { fos ->
            writeWavHeader(fos, pcmData.size)
            fos.write(pcmData)
            fos.flush()
        }
        cacheFile
    }

    /**
     * Concatena os bytes PCM de múltiplos clipes WAV e reproduz como uma sentença contínua única,
     * sem pausas nem engasgos no áudio.
     */
    fun playSequence(fileNames: List<String>, folder: String = "fish_jarvis") {
        if (isJarvisMuted) {
            Log.d(TAG, "Jarvis no modo mudo. Sequência suprimida.")
            return
        }
        if (fileNames.isEmpty()) return
        if (fileNames.size == 1) {
            playWavFile(fileNames[0], folder)
            return
        }

        sequenceJob?.cancel()
        sequenceJob = scope.launch {
            try {
                val cacheFile = buildConcatenatedWavFile(fileNames, folder)
                if (cacheFile == null) {
                    mainHandler.post { notifyFinished() }
                    return@launch
                }

                mainHandler.post {
                    try {
                        notifyStarted()
                        player?.let {
                            try {
                                if (it.isPlaying) it.stop()
                                it.release()
                            } catch (ignored: Exception) {}
                            player = null
                        }

                        val mp = MediaPlayer()
                        player = mp

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                            mp.setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build()
                            )
                        } else {
                            @Suppress("DEPRECATION")
                            mp.setAudioStreamType(AudioManager.STREAM_MUSIC)
                        }

                        mp.setDataSource(cacheFile.absolutePath)
                        mp.setOnCompletionListener {
                            try {
                                it.release()
                            } catch (ignored: Exception) {}
                            if (player === it) player = null
                            notifyFinished()
                        }

                        mp.setOnErrorListener { mpErr, what, extra ->
                            Log.e(TAG, "MediaPlayer erro na sequência: what=$what, extra=$extra")
                            try {
                                mpErr.release()
                            } catch (ignored: Exception) {}
                            if (player === mpErr) player = null
                            notifyFinished()
                            true
                        }

                        mp.prepare()
                        mp.start()
                        Log.i(TAG, "Reproduzindo sequência contínua Jarvis (${fileNames.size} clipes): ${fileNames.joinToString(", ")}")
                    } catch (e: Exception) {
                        Log.e(TAG, "Falha ao reproduzir sequência contínua de áudio", e)
                        notifyFinished()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao construir sequência contínua de áudio", e)
                mainHandler.post { notifyFinished() }
            }
        }
    }

    /**
     * Fala livre (texto dinâmico).
     * Se TTS estiver pronto, sintetiza a fala. Se não, mapeia para o clipe neural WAV equivalente.
     */
    fun speak(text: String, flush: Boolean = true, fallbackClip: JarvisClip? = null) {
        if (isJarvisMuted) {
            Log.d(TAG, "Jarvis no modo mudo. Fala '$text' suprimida.")
            return
        }

        val recorded = when (text.trim()) {
            "Pois não, senhor?", "Pois não, senhor" -> "pois_nao_senhor"
            "Confirma apagar os códigos de falha? Diga sim para confirmar ou não para cancelar." -> "confirmar_apagar_falhas"
            "Abrindo varredura de códigos DTC." -> "abrindo_scanner_dtc"
            "Códigos de falhas apagados com sucesso." -> "dtc_apagados_sucesso"
            "Iniciando Google Maps." -> "abrindo_maps"
            "Abrindo relatório de consumo de viagem." -> "abrindo_relatorio_viagem"
            "Abrindo plano de manutenção preventiva." -> "abrindo_manutencao"
            "Modo de voz do Jarvis reativado, senhor." -> "jarvis_reativado"
            "Som alternado." -> "som_alternado"
            "Jarvis no modo silencioso." -> "jarvis_silenciado"
            "A visualização 3D do veículo não está disponível nesta versão." -> "recurso_3d_indisponivel"
            "Ação cancelada." -> "acao_cancelada"
            "Sistema iniciado. Estou à disposição." -> "boot"
            "Exibindo painel de instrumentos Cluster.", "Abrindo o painel de instrumentos." -> "abrindo_painel"
            "Abrindo informações do veículo." -> "abrindo_veiculo"
            "Abrindo central de diagnóstico e injeção.", "Abrindo a central de diagnóstico." -> "abrindo_diagnostico"
            "Abrindo o Waze." -> "abrindo_waze"
            "Aplicativo não instalado na central.", "O aplicativo solicitado não está instalado." -> "app_indisponivel"
            "Reproduzindo música local." -> "musica_tocar"
            "Mídia pausada.", "Música pausada." -> "musica_pausar"
            "Avançando faixa.", "Avançando para a próxima faixa." -> "proxima_faixa"
            "Faixa anterior.", "Retornando à faixa anterior." -> "faixa_anterior"
            "Volume aumentado." -> "volume_aumentado"
            "Volume reduzido." -> "volume_reduzido"
            "Aguardando conexão com o scanner." -> "aguardando_scanner"
            "Leitura do veículo desatualizada." -> "leitura_desatualizada"
            "Não há resposta da central do veículo." -> "sem_resposta_veiculo"
            "Modo de demonstração ativado." -> "mode_sim"
            "Telemetria USB selecionada." -> "mode_usb"
            "Confirma zerar os dados da viagem? Diga sim ou não." -> "confirmar_trip_reset"
            "Dados da viagem zerados." -> "trip_reset"
            "Registro de manutenção atualizado." -> "maint_updated"
            "A temperatura do motor está elevada. Verifique o sistema de arrefecimento." -> "temp_warning"
            "Velocidade indisponível." -> "velocidade_indisponivel"
            "Rotação do motor indisponível." -> "rotacao_indisponivel"
            "Sensor de temperatura aguardando leitura da injeção." -> "temperatura_indisponivel"
            "Aguardando leitura de tensão do alternador." -> "bateria_indisponivel"
            else -> null
        }
        if (recorded != null) {
            playWavFile(recorded, "fish_jarvis")
            return
        }
        if (ttsReady && tts != null) {
            notifyStarted()
            val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val utteranceId = "jarvis_${System.currentTimeMillis()}"
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            val result = tts?.speak(text, mode, params, utteranceId)
            if (result == TextToSpeech.ERROR) {
                Log.e(TAG, "TTS recusou a fala: $text")
                if (fallbackClip != null) playWav(fallbackClip) else notifyFinished()
            }
            return
        }

        if (ttsInitFailed || tts == null) {
            if (fallbackClip != null) playWav(fallbackClip)
            else Log.w(TAG, "TTS indisponível para resposta dinâmica: $text")
            return
        }

        Log.d(TAG, "TTS aguardando inicialização; enfileirando: '$text'")
        queuedSpeech = text to flush
        queuedFallbackClip = fallbackClip
    }

    private fun mapTextToClip(text: String): JarvisClip {
        val lower = text.lowercase(Locale.ROOT)
        return when {
            lower.contains("dispor") || lower.contains("online") || lower.contains("inicial") -> JarvisClip.BOOT
            lower.contains("critico") || lower.contains("98") || lower.contains("pare") -> JarvisClip.TEMP_CRITICAL
            lower.contains("temperatura") || lower.contains("95") || lower.contains("quente") -> JarvisClip.TEMP_WARNING
            lower.contains("combustivel") || lower.contains("adulterado") -> JarvisClip.FUEL_BAD
            lower.contains("alternador") || lower.contains("bateria") || lower.contains("carga") || lower.contains("eletric") -> JarvisClip.ALTERNATOR
            lower.contains("apagar") || lower.contains("apagad") || lower.contains("falha") || lower.contains("dtc") || lower.contains("codigo") -> JarvisClip.DTC_CLEARED
            lower.contains("viagem") || lower.contains("zerad") -> JarvisClip.TRIP_RESET
            lower.contains("manutenc") -> JarvisClip.MAINT_UPDATED
            lower.contains("usb") -> JarvisClip.MODE_USB
            lower.contains("simulad") -> JarvisClip.MODE_SIM
            else -> JarvisClip.TEST
        }
    }

    fun checkScannerWaiting() {
        val now = System.currentTimeMillis()
        if (now - lastScannerWaitingAlertTime > 45000L) {
            lastScannerWaitingAlertTime = now
            play(JarvisClip.SCANNER_WAITING)
        }
    }

    fun checkTelemetryStale() {
        val now = System.currentTimeMillis()
        if (now - lastStaleTelemetryAlertTime > 60000L) {
            lastStaleTelemetryAlertTime = now
            play(JarvisClip.TELEMETRY_STALE)
        }
    }

    fun checkVehicleNoResponse() {
        val now = System.currentTimeMillis()
        if (now - lastNoResponseAlertTime > 60000L) {
            lastNoResponseAlertTime = now
            play(JarvisClip.VEHICLE_NO_RESPONSE)
        }
    }

    fun checkCoolantTempAlert(temp: Float) {
        val now = System.currentTimeMillis()
        if (temp >= 98f) {
            if (now - lastCriticalTempTime > 20000L) {
                lastCriticalTempTime = now
                play(JarvisClip.TEMP_CRITICAL)
            }
        } else if (temp >= 95f) {
            if (now - lastWarningTempTime > 45000L) {
                lastWarningTempTime = now
                play(JarvisClip.TEMP_WARNING)
            }
        }
    }

    fun checkFuelAlert(isAdulterated: Boolean, ltft: Float) {
        val now = System.currentTimeMillis()
        if (isAdulterated && now - lastFuelAlertTime > 120000L) {
            lastFuelAlertTime = now
            play(JarvisClip.FUEL_BAD)
        }
    }

    fun checkAlternatorAlert(volt: Float) {
        val now = System.currentTimeMillis()
        val abnormalVoltage = volt > 0f && (volt < 12.0f || volt > 15.0f)
        if (abnormalVoltage && now - lastAlternatorTime > 60000L) {
            lastAlternatorTime = now
            play(JarvisClip.ALTERNATOR)
        }
    }

    fun greeting() = play(JarvisClip.BOOT)
    fun testJarvis() = play(JarvisClip.TEST)

    /**
     * Responde ao chamado do Jarvis ("Pois não, senhor?") usando a voz neural selecionada.
     */
    fun promptListening() {
        if (isJarvisMuted) return
        playWavFile("pois_nao_senhor", "fish_jarvis")
    }

    /**
     * Informa a temperatura do motor concatenando os áudios neurais em sequência.
     */
    fun speakTemperature(temp: Float, isOverheatingCritical: Boolean = false, isOverheatingWarning: Boolean = false) {
        if (temp <= 0f) {
            playWavFile("temperatura_indisponivel", "fish_jarvis")
            return
        }
        val numClips = NumberToSpeechHelper.convertInt(temp.toInt())
        val sequence = when {
            isOverheatingCritical -> listOf("atencao_critica", "temperatura_inicio") + numClips + listOf("graus")
            isOverheatingWarning -> listOf("aviso_aquecendo", "temperatura_inicio") + numClips + listOf("graus")
            else -> listOf("temperatura_inicio") + numClips + listOf("graus", "operando_normal")
        }
        playSequence(sequence)
    }

    /**
     * Informa a velocidade do veículo em sequência neural contínua.
     */
    fun speakSpeed(speed: Float?) {
        if (speed == null || speed < 0f) {
            playWavFile("velocidade_indisponivel", "fish_jarvis")
            return
        }
        val numClips = NumberToSpeechHelper.convertInt(speed.toInt())
        playSequence(listOf("velocidade_inicio") + numClips + listOf("quilometros_hora"))
    }

    /**
     * Informa a rotação (RPM) do motor em sequência neural contínua.
     */
    fun speakRpm(rpm: Float?) {
        if (rpm == null || rpm <= 0f) {
            playWavFile("rotacao_indisponivel", "fish_jarvis")
            return
        }
        val numClips = NumberToSpeechHelper.convertInt(rpm.toInt())
        playSequence(listOf("rotacao_inicio") + numClips + listOf("rotacoes_minuto"))
    }

    /**
     * Informa a tensão da bateria / alternador em sequência neural contínua com casas decimais.
     */
    fun speakVoltage(volt: Float) {
        if (volt <= 0f) {
            playWavFile("bateria_indisponivel", "fish_jarvis")
            return
        }
        val decClips = NumberToSpeechHelper.convertDecimal1(volt)
        val prefix = when {
            volt < 12.0f -> "tensao_baixa"
            volt in 13.5f..14.6f -> "tensao_normal"
            volt > 15.0f -> "sobretensao"
            else -> null
        }
        val sequence = if (prefix != null) {
            listOf(prefix, "bateria_inicio") + decClips + listOf("volts")
        } else {
            listOf("bateria_inicio") + decClips + listOf("volts")
        }
        playSequence(sequence)
    }

    /**
     * Informa as horas em sequência contínua neural.
     */
    fun speakTime(calendar: Calendar = Calendar.getInstance()) {
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val min = calendar.get(Calendar.MINUTE)

        val list = mutableListOf("horario_inicio")
        when {
            hour == 0 && min == 0 -> {
                list.add("meia_noite")
                playSequence(list)
                return
            }
            hour == 12 && min == 0 -> {
                list.add("meio_dia")
                playSequence(list)
                return
            }
            hour == 0 -> list.add("meia_noite")
            hour == 12 -> list.add("meio_dia")
            hour == 1 -> list.add("uma_hora")
            else -> {
                list.addAll(NumberToSpeechHelper.convertInt(hour))
                list.add("horas")
            }
        }

        if (min > 0) {
            list.add("con_e")
            list.addAll(NumberToSpeechHelper.convertInt(min))
            list.add("minutos")
        }

        playSequence(list)
    }

    /**
     * Relatório geral dos sistemas do veículo com RPM, temperatura e bateria em áudio unificado.
     */
    fun speakFullReport(rpm: Float?, temp: Float, volt: Float) {
        val list = mutableListOf("relatorio_inicio")
        if (rpm != null && rpm > 0f) {
            list.add("relatorio_motor")
            list.addAll(NumberToSpeechHelper.convertInt(rpm.toInt()))
            list.add("rotacoes_minuto")
        }
        if (temp > 0f) {
            list.add("relatorio_temperatura")
            list.addAll(NumberToSpeechHelper.convertInt(temp.toInt()))
            list.add("graus")
        }
        if (volt > 0f) {
            list.add("relatorio_bateria")
            list.addAll(NumberToSpeechHelper.convertDecimal1(volt))
            list.add("volts")
        }
        playSequence(list)
    }

    fun release() {
        sequenceJob?.cancel()
        sequenceJob = null
        mainHandler.removeCallbacks(finishRunnable)
        isSpeaking = false
        duckAudio(false)
        player?.release(); player = null
        tts?.stop(); tts?.shutdown(); tts = null
    }
}

enum class JarvisClip(val file: String, val fallbackText: String) {
    BOOT("boot", "Sistema iniciado. Estou à disposição."),
    PANEL("abrindo_painel", "Abrindo o painel de instrumentos."),
    DIAGNOSTICS("abrindo_diagnostico", "Abrindo a central de diagnóstico."),
    WAZE("abrindo_waze", "Abrindo o Waze."),
    APP_UNAVAILABLE("app_indisponivel", "O aplicativo solicitado não está instalado."),
    MUSIC_PLAY("musica_tocar", "Reproduzindo música local."),
    MUSIC_PAUSE("musica_pausar", "Música pausada."),
    NEXT_TRACK("proxima_faixa", "Avançando para a próxima faixa."),
    PREV_TRACK("faixa_anterior", "Retornando à faixa anterior."),
    VOLUME_UP("volume_aumentado", "Volume aumentado."),
    VOLUME_DOWN("volume_reduzido", "Volume reduzido."),
    SCANNER_WAITING("aguardando_scanner", "Aguardando conexão com o scanner."),
    TELEMETRY_STALE("leitura_desatualizada", "Leitura do veículo desatualizada."),
    VEHICLE_NO_RESPONSE("sem_resposta_veiculo", "Não há resposta da central do veículo."),
    MODE_SIM("mode_sim", "Modo de demonstração ativado."),
    MODE_USB("mode_usb", "Telemetria USB selecionada."),
    CONFIRM_TRIP_RESET("confirmar_trip_reset", "Confirma zerar os dados da viagem? Diga sim ou não."),
    TRIP_RESET("trip_reset", "Dados da viagem zerados."),
    MAINT_UPDATED("maint_updated", "Registro de manutenção atualizado."),
    TEMP_WARNING("temp_warning", "A temperatura do motor está elevada. Verifique o sistema de arrefecimento."),
    
    // Alertas críticos e compatibilidade
    TEST("test", "Protocolo Jarvis ativo, senhor."),
    TEMP_CRITICAL("temp_critical", "Alerta crítico, senhor. Motor a noventa e oito graus. Pare o veículo."),
    FUEL_BAD("fuel_bad", "Senhor, possível combustível adulterado."),
    ALTERNATOR("alternator", "Senhor, falha na carga do alternador."),
    DTC_CLEARED("dtc_cleared", "Códigos de falha apagados, senhor."),
    ACTION_CANCELLED("acao_cancelada", "Ação cancelada."),

    // Áudios neurais adicionais
    POIS_NAO_SENHOR("pois_nao_senhor", "Pois não, senhor?"),
    CONFIRMAR_APAGAR_FALHAS("confirmar_apagar_falhas", "Confirma apagar os códigos de falha? Diga sim para confirmar ou não para cancelar."),
    ABRINDO_SCANNER_DTC("abrindo_scanner_dtc", "Abrindo varredura de códigos DTC."),
    DTC_APAGADOS_SUCESSO("dtc_apagados_sucesso", "Códigos de falhas apagados com sucesso."),
    ABRINDO_MAPS("abrindo_maps", "Iniciando Google Maps."),
    ABRINDO_RELATORIO_VIAGEM("abrindo_relatorio_viagem", "Abrindo relatório de consumo de viagem."),
    ABRINDO_MANUTENCAO("abrindo_manutencao", "Abrindo plano de manutenção preventiva."),
    JARVIS_REATIVADO("jarvis_reativado", "Modo de voz do Jarvis reativado, senhor."),
    SOM_ALTERNADO("som_alternado", "Som alternado."),
    JARVIS_SILENCIADO("jarvis_silenciado", "Jarvis no modo silencioso."),
    RECURSO_3D_INDISPONIVEL("recurso_3d_indisponivel", "A visualização 3D do veículo não está disponível nesta versão.")
}

/**
 * Conversor numérico para sequências de áudio em Português do Brasil.
 */
object NumberToSpeechHelper {
    /**
     * Converte um número inteiro (0 a 9999) na sequência correspondente de nomes de clipes de áudio em pt-BR.
     */
    fun convertInt(n: Int): List<String> {
        if (n <= 0) return listOf("num_0")
        val result = mutableListOf<String>()

        val thousands = n / 1000
        var rem = n % 1000

        if (thousands > 0) {
            if (thousands == 1) {
                result.add("num_mil")
            } else if (thousands in 2..7) {
                result.add("num_${thousands}000")
            }
            if (rem > 0) {
                if (rem < 100 || rem % 100 == 0) {
                    result.add("con_e")
                }
            }
        }

        val hundreds = rem / 100
        rem %= 100

        if (hundreds > 0) {
            if (hundreds == 1) {
                if (rem == 0) {
                    result.add("num_100")
                } else {
                    result.add("num_cento")
                }
            } else {
                result.add("num_${hundreds}00")
            }
            if (rem > 0) {
                result.add("con_e")
            }
        }

        if (rem > 0) {
            if (rem in 1..19) {
                result.add("num_$rem")
            } else {
                val tens = (rem / 10) * 10
                val units = rem % 10
                result.add("num_$tens")
                if (units > 0) {
                    result.add("con_e")
                    result.add("num_$units")
                }
            }
        }

        return result
    }

    /**
     * Converte um float com 1 casa decimal (ex: 12.6, 14.2) em sequência de clipes.
     */
    fun convertDecimal1(value: Float): List<String> {
        val intPart = value.toInt()
        val decPart = kotlin.math.round((value - intPart) * 10).toInt().coerceIn(0, 9)
        val list = convertInt(intPart).toMutableList()
        if (decPart > 0) {
            list.add("virgula")
            list.add("num_$decPart")
        }
        return list
    }
}

