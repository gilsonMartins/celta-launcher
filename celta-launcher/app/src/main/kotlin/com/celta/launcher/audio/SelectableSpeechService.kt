package com.celta.launcher.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.util.Log
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import java.io.IOException

/** Captura com seleção de entrada; Android pode recusar ou alterar o roteamento. */
class SelectableSpeechService @SuppressLint("MissingPermission") constructor(
    context: Context,
    private val recognizer: Recognizer,
    private val preference: Int,
    private val onAudioMetrics: (rms: Double, peak: Int, routedDeviceType: Int?, elapsedRealtimeMs: Long) -> Unit = { _, _, _, _ -> }
) {
    private val handler = Handler(Looper.getMainLooper())
    private val recorder: AudioRecord
    private var worker: Thread? = null
    @Volatile private var paused = false
    @Volatile private var running = false

    init {
        val min = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) throw IOException("Formato de microfone indisponível")
        recorder = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, 6400))
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release(); throw IOException("Não foi possível inicializar o microfone")
        }
        if (preference != 0) {
            val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val wanted = if (preference == 1) AudioDeviceInfo.TYPE_BUILTIN_MIC else AudioDeviceInfo.TYPE_WIRED_HEADSET
            val device = manager.getDevices(AudioManager.GET_DEVICES_INPUTS).firstOrNull { it.type == wanted }
            if (device == null || !recorder.setPreferredDevice(device)) {
                recorder.release(); throw IOException("Entrada selecionada não está disponível")
            }
        }
    }
    fun startListening(listener: RecognitionListener): Boolean {
        if (worker != null) return false
        recorder.startRecording()
        if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) throw IOException("Microfone não iniciou")
        running = true
        worker = Thread {
            val buffer = ShortArray(3200)
            var wasPaused = false
            var metricsCounter = 0
            while (running) {
                val count = recorder.read(buffer, 0, buffer.size)
                if (!running) break
                if (count < 0) { handler.post { listener.onError(IOException("Erro ao ler microfone: $count")) }; break }
                if (paused) { wasPaused = true; continue }
                if (wasPaused) { recognizer.reset(); wasPaused = false }
                if (++metricsCounter >= 5) {
                    metricsCounter = 0
                    var sumSquares = 0.0
                    var peak = 0
                    for (index in 0 until count) {
                        val sample = buffer[index].toInt()
                        val absolute = kotlin.math.abs(sample)
                        if (absolute > peak) peak = absolute
                        sumSquares += sample.toDouble() * sample.toDouble()
                    }
                    val rms = if (count > 0) kotlin.math.sqrt(sumSquares / count) else 0.0
                    val routedType = recorder.routedDevice?.type
                    val elapsed = android.os.SystemClock.elapsedRealtime()
                    handler.post { if (running) onAudioMetrics(rms, peak, routedType, elapsed) }
                }
                try {
                    val isFinal = recognizer.acceptWaveForm(buffer, count)
                    val result = if (isFinal) recognizer.result else recognizer.partialResult
                    handler.post { if (running) { if (isFinal) listener.onResult(result) else listener.onPartialResult(result) } }
                } catch (e: Exception) { handler.post { listener.onError(e) }; break }
            }
        }.apply { name = "JarvisAudioCapture"; start() }
        Log.i("JarvisCapture", "Entrada solicitada=$preference; rota=${recorder.routedDevice?.type}; sampleRate=16000; buffer=${recorder.bufferSizeInFrames}")
        return true
    }
    fun setPause(value: Boolean) { paused = value }
    fun stop() {
        running = false
        try { recorder.stop() } catch (_: IllegalStateException) { }
        worker?.join(2000)
        worker = null
    }
    fun shutdown() { recorder.release(); recognizer.close() }
}
