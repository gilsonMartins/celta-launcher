package com.celta.launcher.audio

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class BluetoothMusicConnection { CHECKING, PERMISSION_REQUIRED, UNAVAILABLE, DISCONNECTED, CONNECTED }
enum class BluetoothMusicCommand { PLAY, PAUSE, NEXT, PREVIOUS }

data class BluetoothMusicState(
    val connection: BluetoothMusicConnection = BluetoothMusicConnection.CHECKING,
    val controlsConnected: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = ""
) {
    val connected: Boolean get() = connection == BluetoothMusicConnection.CONNECTED
    val canControl: Boolean get() = connected && controlsConnected

    fun withoutDisconnectedMedia(): BluetoothMusicState =
        if (connected) this else copy(controlsConnected = false, isPlaying = false, title = "", artist = "")
}

interface BluetoothMusicGateway {
    fun start()
    suspend fun snapshot(): BluetoothMusicState
    suspend fun send(command: BluetoothMusicCommand): Boolean
    fun openSettings(): Boolean
    fun release()
}

/** Controls the phone through the head unit; it never opens a local audio file. */
class BluetoothMusicPlayer(
    private val gateway: BluetoothMusicGateway,
    parentScope: CoroutineScope,
    private val nowMs: () -> Long = { System.nanoTime() / 1_000_000 }
) {
    private val scope = CoroutineScope(parentScope.coroutineContext + SupervisorJob(parentScope.coroutineContext[Job]))
    private val mutex = Mutex()
    private val _state = MutableStateFlow(BluetoothMusicState())
    val state = _state.asStateFlow()
    private val _feedback = MutableStateFlow("")
    val feedback = _feedback.asStateFlow()
    private var autoplayPending = false
    private var autoplayAttempts = 0
    private var nextAutoplayAt = 0L
    private var autoplayDeadline = 0L
    private var released = false
    private var pendingPlayback: Boolean? = null
    private var pendingDeadline = 0L

    init {
        gateway.start()
        scope.launch {
            while (isActive) {
                mutex.withLock { update(); autoplayIfReady() }
                delay(1_000)
            }
        }
    }

    fun refresh() {
        if (!released) scope.launch { mutex.withLock { update() } }
    }

    fun toggle(): String = request(null)
    fun play(): String = request(BluetoothMusicCommand.PLAY)
    fun pause(): String = request(BluetoothMusicCommand.PAUSE)
    fun next(): String = request(BluetoothMusicCommand.NEXT)
    fun previous(): String = request(BluetoothMusicCommand.PREVIOUS)

    fun openSettings() {
        if (!gateway.openSettings()) _feedback.value = "Não foi possível abrir as configurações Bluetooth."
    }

    private fun request(command: BluetoothMusicCommand?): String {
        if (pendingPlayback != null && (command == null || command == BluetoothMusicCommand.PLAY || command == BluetoothMusicCommand.PAUSE)) return _feedback.value
        // An explicit user action, especially Pause, cancels all automatic retries.
        autoplayPending = false
        val response = when {
            !state.value.connected -> "Conecte o celular ao áudio Bluetooth da central."
            !state.value.canControl -> "Aguarde a conexão dos controles de música do celular."
            command == BluetoothMusicCommand.PAUSE -> "Solicitando pausa no celular."
            command == BluetoothMusicCommand.NEXT -> "Solicitando a próxima faixa no celular."
            command == BluetoothMusicCommand.PREVIOUS -> "Solicitando a faixa anterior no celular."
            else -> "Solicitando reprodução no celular."
        }
        _feedback.value = response
        if (!released) scope.launch {
            mutex.withLock {
                update()
                autoplayPending = false
                if (!state.value.canControl) {
                    _feedback.value = if (state.value.connected) "Aguarde os controles Bluetooth."
                        else "Conecte o celular ao áudio Bluetooth da central."
                    return@withLock
                }
                val action = command ?: if (state.value.isPlaying) BluetoothMusicCommand.PAUSE else BluetoothMusicCommand.PLAY
                if (action == BluetoothMusicCommand.PAUSE || action == BluetoothMusicCommand.PLAY) {
                    pendingPlayback = action == BluetoothMusicCommand.PLAY
                    pendingDeadline = nowMs() + 4_000
                    _feedback.value = if (pendingPlayback == true) "Iniciando música…" else "Pausando música…"
                }
                if (!send(action)) {
                    pendingPlayback = null
                    _feedback.value = "Não foi possível enviar o comando ao celular."
                }
                update()
            }
        }
        return response
    }

    private suspend fun update() {
        val latest = try {
            gateway.snapshot().withoutDisconnectedMedia()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            BluetoothMusicState(BluetoothMusicConnection.UNAVAILABLE)
        }
        if (latest.connected && !state.value.connected) {
            autoplayPending = true
            autoplayAttempts = 0
            nextAutoplayAt = nowMs() + 1_000
            autoplayDeadline = nowMs() + 15_000
            _feedback.value = "Preparando a música do celular…"
        }
        if (!latest.connected) {
            autoplayPending = false
            pendingPlayback = null
            _feedback.value = ""
        } else if (latest.isPlaying && autoplayPending) {
            autoplayPending = false
            _feedback.value = ""
        }
        pendingPlayback?.let { target ->
            if (latest.isPlaying == target) {
                pendingPlayback = null
                _feedback.value = if (target) "Reproduzindo" else "Pausado"
            } else if (nowMs() >= pendingDeadline) {
                pendingPlayback = null
                _feedback.value = "O celular não confirmou o comando. Tente novamente."
            }
        }
        _state.value = latest
    }

    private suspend fun autoplayIfReady() {
        if (!autoplayPending) return
        if (nowMs() >= autoplayDeadline || (autoplayAttempts >= 3 && nowMs() >= nextAutoplayAt)) {
            autoplayPending = false
            _feedback.value = "Abra o app de música no celular e toque Play."
            return
        }
        if (!state.value.canControl || nowMs() < nextAutoplayAt || autoplayAttempts >= 3) return
        autoplayAttempts++
        nextAutoplayAt = nowMs() + 2_500
        _feedback.value = if (send(BluetoothMusicCommand.PLAY)) "Iniciando música do celular…"
            else "Aguardando o player do celular…"
        // Sending a command is not confirmation that the phone started playing.
        update()
    }

    private suspend fun send(command: BluetoothMusicCommand): Boolean = try {
        gateway.send(command)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        false
    }

    fun release() {
        if (released) return
        released = true
        scope.cancel()
        gateway.release()
    }
}
