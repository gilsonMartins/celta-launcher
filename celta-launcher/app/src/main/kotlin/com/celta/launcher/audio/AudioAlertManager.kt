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
import java.util.Locale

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
class AudioAlertManager(context: Context) : TextToSpeech.OnInitListener {

    companion object {
        const val JARVIS_PITCH = 1.0f
        const val JARVIS_SPEECH_RATE = 0.97f

        @Volatile
        var activeInstance: AudioAlertManager? = null
            internal set
    }

    private val TAG = "JarvisVoice"
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null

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
        activeInstance = this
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
    fun setJarvisMuted(muted: Boolean) {
        isJarvisMuted = muted
        if (muted) {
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

    fun release() {
        if (activeInstance === this) activeInstance = null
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
    ACTION_CANCELLED("acao_cancelada", "Ação cancelada.")
}

