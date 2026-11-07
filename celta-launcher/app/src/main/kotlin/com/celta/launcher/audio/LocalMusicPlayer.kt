package com.celta.launcher.audio

import android.content.ContentUris
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.provider.MediaStore
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

@Immutable
data class LocalTrack(val id: Long, val title: String, val artist: String, val uri: android.net.Uri)

@Stable
class LocalMusicPlayer(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val appContext = context.applicationContext
    private val _tracks = MutableStateFlow<List<LocalTrack>>(emptyList())
    val tracks: StateFlow<List<LocalTrack>> = _tracks.asStateFlow()
    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()
    private val _bluetoothOutput = MutableStateFlow(false)
    val bluetoothOutput: StateFlow<Boolean> = _bluetoothOutput.asStateFlow()

    private var player: MediaPlayer? = null
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    suspend fun refreshAsync() = withContext(ioDispatcher) {
        refresh()
    }

    fun refresh() {
        refreshBluetoothRoute()
        val result = runCatching {
            val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST
            )
            appContext.contentResolver.query(
                collection, projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0", null,
                "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                buildList {
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idColumn)
                        add(LocalTrack(
                            id = id,
                            title = cursor.getString(titleColumn).orEmpty().ifBlank { "Faixa sem título" },
                            artist = cursor.getString(artistColumn).orEmpty().ifBlank { "Artista desconhecido" },
                            uri = ContentUris.withAppendedId(collection, id)
                        ))
                    }
                }
            }.orEmpty()
        }.getOrElse {
            Log.w(TAG, "Não foi possível ler músicas locais", it)
            emptyList()
        }
        _tracks.value = result
        if (_currentIndex.value >= result.size) _currentIndex.value = -1
    }

    fun toggle() {
        if (player?.isPlaying == true) pause() else playCurrentOrFirst()
    }

    fun playCurrentOrFirst() {
        if (_tracks.value.isEmpty()) return
        val index = _currentIndex.value.takeIf { it in _tracks.value.indices } ?: 0
        play(index)
    }

    fun play(index: Int) {
        val track = _tracks.value.getOrNull(index) ?: return
        runCatching {
            refreshBluetoothRoute()
            player?.release()
            player = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build())
                setDataSource(appContext, track.uri)
                setOnCompletionListener { next() }
                setOnErrorListener { _, _, _ -> _isPlaying.value = false; true }
                prepare()
                start()
            }
            _currentIndex.value = index
            _isPlaying.value = true
        }.onFailure {
            Log.e(TAG, "Falha ao reproduzir ${track.title}", it)
            _isPlaying.value = false
        }
    }

    fun pause() {
        player?.pause()
        _isPlaying.value = false
    }

    fun next() {
        val size = _tracks.value.size
        if (size == 0) return
        play((_currentIndex.value + 1).mod(size))
    }

    fun previous() {
        val size = _tracks.value.size
        if (size == 0) return
        play((_currentIndex.value - 1 + size).mod(size))
    }

    fun release() {
        player?.release()
        player = null
        _isPlaying.value = false
    }

    private companion object { const val TAG = "LocalMusicPlayer" }

    @Suppress("DEPRECATION")
    private fun refreshBluetoothRoute() {
        _bluetoothOutput.value = runCatching { audioManager.isBluetoothA2dpOn }.getOrDefault(false)
    }
}
