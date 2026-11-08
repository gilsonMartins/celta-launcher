package com.celta.launcher.audio

import android.content.Context
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService

/**
 * Eventos reativos emitidos pela ponte de reconhecimento de voz offline Vosk.
 */
sealed interface VoskSpeechEvent {
    data object ListeningStarted : VoskSpeechEvent
    data class AudioMetrics(val rms: Double, val peak: Int, val routedDeviceType: Int?, val elapsedRealtimeMs: Long) : VoskSpeechEvent
    data class Partial(val hypothesisJson: String) : VoskSpeechEvent
    data class Result(val hypothesisJson: String) : VoskSpeechEvent
    data class FinalResult(val hypothesisJson: String) : VoskSpeechEvent
    data class Error(val exception: Exception?) : VoskSpeechEvent
    data object Timeout : VoskSpeechEvent
}

/**
 * Abstração reativa da fonte de reconhecimento de voz para desacoplamento de hardware e testes.
 */
interface SpeechRecognitionSource {
    fun recognitionEvents(
        model: Model,
        sampleRate: Float = 16000.0f,
        microphonePreference: Int = 0,
        grammar: String? = null
    ): Flow<VoskSpeechEvent>
    fun setPaused(paused: Boolean)
}

/**
 * Ponte reativa para o reconhecedor offline Vosk envelopando [Recognizer] e [SpeechService]
 * (ou [SelectableSpeechService] quando uma entrada de microfone específica é solicitada)
 * em um [callbackFlow] com ciclo de vida determinístico via [awaitClose].
 */
class VoskSpeechDataSource(
    private val context: Context? = null
) : SpeechRecognitionSource {

    @Volatile
    private var activeService: SpeechService? = null

    @Volatile
    private var activeSelectableService: SelectableSpeechService? = null

    override fun recognitionEvents(
        model: Model,
        sampleRate: Float,
        microphonePreference: Int,
        grammar: String?
    ): Flow<VoskSpeechEvent> = callbackFlow {
        val listener = object : RecognitionListener {
            override fun onPartialResult(hypothesis: String?) {
                if (hypothesis != null) {
                    trySend(VoskSpeechEvent.Partial(hypothesis))
                }
            }

            override fun onResult(hypothesis: String?) {
                if (hypothesis != null) {
                    trySend(VoskSpeechEvent.Result(hypothesis))
                }
            }

            override fun onFinalResult(hypothesis: String?) {
                if (hypothesis != null) {
                    trySend(VoskSpeechEvent.FinalResult(hypothesis))
                }
            }

            override fun onError(exception: Exception?) {
                trySend(VoskSpeechEvent.Error(exception))
            }

            override fun onTimeout() {
                trySend(VoskSpeechEvent.Timeout)
            }
        }

        val recognizer = if (grammar.isNullOrBlank()) {
            Recognizer(model, sampleRate)
        } else {
            Recognizer(model, sampleRate, grammar)
        }
        val appContext = context

        if (appContext != null) {
            val selectable = try {
                SelectableSpeechService(appContext, recognizer, microphonePreference) { rms, peak, routedType, elapsedMs ->
                    trySend(VoskSpeechEvent.AudioMetrics(rms, peak, routedType, elapsedMs))
                }
            } catch (e: Exception) {
                runCatching { recognizer.close() }
                throw e
            }
            activeSelectableService = selectable
            try {
                selectable.startListening(listener)
                trySend(VoskSpeechEvent.ListeningStarted)
            } catch (e: Exception) {
                activeSelectableService = null
                runCatching {
                    selectable.stop()
                    selectable.shutdown()
                }
                throw e
            }

            awaitClose {
                activeSelectableService = null
                runCatching {
                    selectable.stop()
                    selectable.shutdown()
                }
            }
        } else {
            val service = try {
                SpeechService(recognizer, sampleRate)
            } catch (e: Exception) {
                runCatching { recognizer.close() }
                throw e
            }

            activeService = service
            try {
                service.startListening(listener)
                trySend(VoskSpeechEvent.ListeningStarted)
            } catch (e: Exception) {
                activeService = null
                runCatching {
                    service.stop()
                    service.shutdown()
                }
                runCatching { recognizer.close() }
                throw e
            }

            awaitClose {
                activeService = null
                runCatching {
                    service.stop()
                    service.shutdown()
                }
                runCatching {
                    recognizer.close()
                }
            }
        }
    }

    override fun setPaused(paused: Boolean) {
        runCatching { activeService?.setPause(paused) }
        runCatching { activeSelectableService?.setPause(paused) }
    }
}
