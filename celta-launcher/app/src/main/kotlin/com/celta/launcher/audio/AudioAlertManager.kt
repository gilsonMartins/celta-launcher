package com.celta.launcher.audio

import android.content.Context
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
 * - Fallback: Google TTS nativo com voz masculina "pt-br-x-ptd" em pitch 1.0.
 * - Supressão de eco / Anti-auto-chamada através de [AudioPlaybackListener].
 * - Audio Ducking: abaixa automaticamente a música de fundo (Spotify, rádio, etc.) enquanto fala
 *   ou quando o motorista aciona a escuta.
 * - Suporte a modo mudo e interrupção imediata (stop/silêncio).
 */
class AudioAlertManager(context: Context) : TextToSpeech.OnInitListener {

    private val TAG = "JarvisVoice"
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null

    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var ttsReady = false
    private var queuedSpeech: Pair<String, Boolean>? = null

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

    /**
     * Audio Ducking: reduz o volume da música de fundo (Spotify / rádio) para o motorista
     * escutar o Jarvis ou para o microfone captar a voz do motorista sem interferência.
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
                                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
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
                    Log.d(TAG, "Audio Ducking ativado: volume da música reduzido.")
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
                    Log.d(TAG, "Audio Ducking desativado: volume da música restaurado.")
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

    init {
        play(JarvisClip.BOOT)
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val ptBr = Locale.forLanguageTag("pt-BR")
        tts?.language = ptBr
        tts?.setPitch(1.0f)
        tts?.setSpeechRate(0.95f)
        // Voz masculina real do Google (ptd). Evita vozes agudas femininas.
        tts?.voices
            ?.filter { it.locale.language == "pt" && it.locale.country == "BR" }
            ?.let { list ->
                list.firstOrNull { it.name.contains("-ptd-local") }
                    ?: list.firstOrNull { it.name.contains("-ptd-") }
            }
            ?.let { tts?.voice = it; Log.i(TAG, "Fallback TTS: ${it.name}") }

        // Listener de ciclo de vida do TTS para silenciar o microfone enquanto fala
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

        ttsReady = true
        queuedSpeech?.let { (text, flush) ->
            queuedSpeech = null
            speak(text, flush)
        }
    }

    /** Toca um clipe pré-gravado do Jarvis; se faltar, usa TTS masculino. */
    fun play(clip: JarvisClip) {
        if (isJarvisMuted) {
            Log.d(TAG, "Jarvis no modo mudo. Clipe ${clip.file} suprimido.")
            return
        }
        try {
            notifyStarted()
            player?.release()
            val afd = appContext.assets.openFd("jarvis/${clip.file}.wav")
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnCompletionListener {
                    it.release()
                    if (player === it) player = null
                    notifyFinished()
                }
                setOnErrorListener { _, _, _ ->
                    notifyFinished()
                    false
                }
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Clipe ${clip.file} indisponível, usando TTS", e)
            speak(clip.fallbackText)
        }
    }

    /** Fala livre (texto dinâmico) via TTS. Se o TTS não estiver disponível, toca o feedback audível do Jarvis. */
    fun speak(text: String, flush: Boolean = true) {
        if (isJarvisMuted) {
            Log.d(TAG, "Jarvis no modo mudo. Fala '$text' suprimida.")
            return
        }
        if (!ttsReady || tts == null) {
            Log.d(TAG, "TTS ainda não está pronto; fala enfileirada: '$text'.")
            queuedSpeech = text to flush
            return
        }
        notifyStarted()
        val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val utteranceId = "jarvis_${System.currentTimeMillis()}"
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        tts?.speak(text, mode, params, utteranceId)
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
        // Só alerta fora da faixa elétrica esperada; antes o método ignorava
        // o parâmetro e avisava periodicamente mesmo com a bateria normal.
        val abnormalVoltage = volt > 0f && (volt < 12.0f || volt > 15.0f)
        if (abnormalVoltage && now - lastAlternatorTime > 60000L) {
            lastAlternatorTime = now
            play(JarvisClip.ALTERNATOR)
        }
    }

    fun greeting() = play(JarvisClip.BOOT)
    fun testJarvis() = play(JarvisClip.TEST)

    fun release() {
        mainHandler.removeCallbacks(finishRunnable)
        isSpeaking = false
        duckAudio(false)
        player?.release(); player = null
        tts?.stop(); tts?.shutdown(); tts = null
    }
}

enum class JarvisClip(val file: String, val fallbackText: String) {
    BOOT("boot", "Ao seu dispor, senhor. Telemetria do Celta online."),
    TEST("test", "Protocolo Jarvis ativo, senhor."),
    TEMP_WARNING("temp_warning", "Senhor, motor a noventa e cinco graus."),
    TEMP_CRITICAL("temp_critical", "Alerta crítico, senhor. Motor a noventa e oito graus. Pare o veículo."),
    FUEL_BAD("fuel_bad", "Senhor, possível combustível adulterado."),
    ALTERNATOR("alternator", "Senhor, falha na carga do alternador."),
    DTC_CLEARED("dtc_cleared", "Códigos de falha apagados, senhor."),
    TRIP_RESET("trip_reset", "Dados da viagem zerados, senhor."),
    MAINT_UPDATED("maint_updated", "Manutenção atualizada, senhor."),
    MODE_USB("mode_usb", "Telemetria USB ativa, senhor."),
    MODE_SIM("mode_sim", "Modo simulador ativo, senhor.")
}
