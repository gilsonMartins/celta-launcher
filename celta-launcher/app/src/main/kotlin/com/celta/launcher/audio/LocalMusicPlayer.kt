package com.celta.launcher.audio

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Bluetooth-only player. Local MediaStore files are intentionally never scanned or opened. */
@Immutable
data class LocalTrack(val id: Long, val title: String, val artist: String, val uri: android.net.Uri)

@Stable
class LocalMusicPlayer(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val gateway = NwdBluetoothGateway(context)
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val _tracks = MutableStateFlow<List<LocalTrack>>(emptyList())
    val tracks: StateFlow<List<LocalTrack>> = _tracks.asStateFlow()
    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()
    private val _bluetoothOutput = MutableStateFlow(false)
    val bluetoothOutput: StateFlow<Boolean> = _bluetoothOutput.asStateFlow()
    private val _connected = MutableStateFlow(false)
    val bluetoothConnected: StateFlow<Boolean> = _connected.asStateFlow()
    private var autoplayPending = false
    private var autoplayAttempts = 0
    private var nextAttemptAt = 0L
    private var released = false

    init {
        gateway.start()
        scope.launch {
            while (isActive) {
                refreshBluetooth()
                delay(1_000)
            }
        }
    }

    suspend fun refreshAsync() = refreshBluetooth()
    fun refresh() { if (!released) scope.launch { refreshBluetooth() } }

    private suspend fun refreshBluetooth() {
        if (released) return
        val state = runCatching { gateway.snapshot() }
            .getOrDefault(BluetoothMusicState(BluetoothMusicConnection.UNAVAILABLE))
        val wasConnected = _connected.value
        _connected.value = state.connected
        _bluetoothOutput.value = state.connected
        _isPlaying.value = state.isPlaying
        if (state.connected && !wasConnected) {
            autoplayPending = true
            autoplayAttempts = 0
            nextAttemptAt = System.currentTimeMillis() + 1_000
        }
        if (!state.connected) autoplayPending = false
        if (autoplayPending && state.canControl && !state.isPlaying &&
            System.currentTimeMillis() >= nextAttemptAt) {
            if (autoplayAttempts++ < 3) {
                nextAttemptAt = System.currentTimeMillis() + 2_500
                if (gateway.send(BluetoothMusicCommand.PLAY)) _isPlaying.value = true
            } else autoplayPending = false
        }
    }

    fun toggle() {
        if (!_connected.value) return
        scope.launch {
            refreshBluetooth()
            val command = if (_isPlaying.value) BluetoothMusicCommand.PAUSE
                else BluetoothMusicCommand.PLAY
            if (gateway.send(command)) {
                _isPlaying.value = command == BluetoothMusicCommand.PLAY
                autoplayPending = false
            }
        }
    }

    fun playCurrentOrFirst() = play()
    fun play() {
        if (_connected.value) scope.launch {
            if (gateway.send(BluetoothMusicCommand.PLAY)) {
                _isPlaying.value = true
                autoplayPending = false
            }
        }
    }
    fun pause() {
        autoplayPending = false
        if (_connected.value) scope.launch {
            if (gateway.send(BluetoothMusicCommand.PAUSE)) _isPlaying.value = false
        }
    }
    fun next() { if (_connected.value) scope.launch { gateway.send(BluetoothMusicCommand.NEXT) } }
    fun previous() { if (_connected.value) scope.launch { gateway.send(BluetoothMusicCommand.PREVIOUS) } }
    fun openBluetoothSettings() { gateway.openSettings() }

    fun release() {
        if (released) return
        released = true
        scope.cancel()
        gateway.release()
    }
}
