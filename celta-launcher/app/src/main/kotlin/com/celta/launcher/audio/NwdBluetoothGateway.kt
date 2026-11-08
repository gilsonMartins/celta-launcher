package com.celta.launcher.audio

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.os.Parcel
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** ADAK K2401/NWD protocol verified against the head unit's extracted factory APKs.
 * See docs/bluetooth-music.md. Android's A2DP output route is not a phone input.
 */
class NwdBluetoothGateway(context: Context) : BluetoothMusicGateway {
    private val appContext = context.applicationContext
    @Volatile private var binder: IBinder? = null
    @Volatile private var title = ""
    @Volatile private var artist = ""
    private var bound = false
    private var registered = false
    @Volatile private var released = false
    @Volatile private var activated = false
    @Volatile private var metadataRequested = false
    private var bindingFailed = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            binder = service
            bindingFailed = false
        }
        override fun onServiceDisconnected(name: ComponentName) { clearConnection() }
        override fun onBindingDied(name: ComponentName) {
            clearConnection()
            unbind()
        }
        override fun onNullBinding(name: ComponentName) {
            clearConnection()
            unbind()
            bindingFailed = true
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // Broadcast metadata is cosmetic. Connection/playback always come from the service.
            when (intent.action) {
                ACTION_ID3 -> {
                    title = intent.getStringExtra("extra_avrcp_id3_title").orEmpty()
                    artist = intent.getStringExtra("extra_avrcp_id3_artist").orEmpty()
                }
                ACTION_RELEASE -> { title = ""; artist = ""; activated = false; metadataRequested = false }
            }
        }
    }

    override fun start() {
        if (released || registered) return
        ContextCompat.registerReceiver(appContext, receiver, IntentFilter().apply {
            addAction(ACTION_ID3)
            addAction(ACTION_RELEASE)
        }, ContextCompat.RECEIVER_EXPORTED)
        registered = true
        bindIfPossible()
    }

    private fun hasPermission(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    private fun hasNativeService(): Boolean = runCatching {
        appContext.packageManager.getServiceInfo(ComponentName(SERVICE_PACKAGE, SERVICE_CLASS), 0)
    }.isSuccess

    private fun bindIfPossible() {
        if (released || bound || !hasPermission() || !hasNativeService()) return
        bindingFailed = false
        bound = runCatching {
            appContext.bindService(Intent("com.bt.ACTION_START_SERVICE")
                .setComponent(ComponentName(SERVICE_PACKAGE, SERVICE_CLASS)), connection, Context.BIND_AUTO_CREATE)
        }.getOrElse {
            Log.w(TAG, "Bluetooth NWD indisponível", it)
            false
        }
        bindingFailed = !bound
    }

    override suspend fun snapshot(): BluetoothMusicState {
        if (released || !hasNativeService()) return BluetoothMusicState(BluetoothMusicConnection.UNAVAILABLE)
        if (!hasPermission()) return BluetoothMusicState(BluetoothMusicConnection.PERMISSION_REQUIRED)
        withContext(Dispatchers.Main.immediate) { bindIfPossible() }
        val service = binder ?: return BluetoothMusicState(
            if (bindingFailed) BluetoothMusicConnection.UNAVAILABLE else BluetoothMusicConnection.CHECKING)
        return withContext(Dispatchers.IO) {
            try {
                val audioConnected = booleanCall(service, IS_A2DP_CONNECTED)
                if (!audioConnected) {
                    title = ""; artist = ""; activated = false; metadataRequested = false
                    BluetoothMusicState(BluetoothMusicConnection.DISCONNECTED)
                } else {
                    val controlsConnected = booleanCall(service, IS_AVRCP_CONNECTED)
                    if (controlsConnected && !metadataRequested) {
                        metadataRequested = runCatching { transact(service, QUERY_ID3) { Unit } }.isSuccess
                    }
                    BluetoothMusicState(
                        connection = BluetoothMusicConnection.CONNECTED,
                        controlsConnected = controlsConnected,
                        isPlaying = booleanCall(service, IS_PLAYING) && !booleanCall(service, IS_MUSIC_MUTED),
                        title = title,
                        artist = artist
                    )
                }
            } catch (error: Exception) {
                Log.w(TAG, "Falha ao consultar áudio Bluetooth", error)
                BluetoothMusicState(BluetoothMusicConnection.UNAVAILABLE)
            }
        }
    }

    override suspend fun send(command: BluetoothMusicCommand): Boolean {
        val service = binder ?: return false
        if (released || !hasPermission()) return false
        return withContext(Dispatchers.IO) {
            // Recheck at the point of use, including a disconnect after a UI update.
            if (!booleanCall(service, IS_A2DP_CONNECTED) || !booleanCall(service, IS_AVRCP_CONNECTED)) return@withContext false
            if (command == BluetoothMusicCommand.PLAY && (!activated || booleanCall(service, IS_MUSIC_MUTED))) {
                val opened = withContext(Dispatchers.Main.immediate) openPlayer@ {
                    val launch = appContext.packageManager.getLaunchIntentForPackage(MUSIC_PACKAGE)
                        ?: return@openPlayer false
                    runCatching {
                        // The factory player selects the MCU/DSP Bluetooth audio source.
                        appContext.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.isSuccess
                }
                if (!opened) return@withContext false
                activated = true
            }
            if (!booleanCall(service, IS_A2DP_CONNECTED) || !booleanCall(service, IS_AVRCP_CONNECTED)) return@withContext false
            if (command == BluetoothMusicCommand.PLAY) transact(service, SET_MUSIC_MUTE, 0) { Unit }
            val nativeCommand = when (command) {
                BluetoothMusicCommand.PLAY -> 4 // FORCE_PLAY: never the native play/pause toggle (0).
                BluetoothMusicCommand.PAUSE -> 1
                BluetoothMusicCommand.NEXT -> 2
                BluetoothMusicCommand.PREVIOUS -> 3
            }
            val accepted = booleanCall(service, PLAY_CONTROL, nativeCommand)
            if (accepted) runCatching { transact(service, QUERY_ID3) { Unit } }
            accepted
        }
    }

    override fun openSettings(): Boolean {
        val launch = appContext.packageManager.getLaunchIntentForPackage("com.nwd.android.phone")
            ?: Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
        return runCatching { appContext.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    }

    private fun booleanCall(service: IBinder, code: Int, argument: Int? = null): Boolean =
        transact(service, code, argument) { it.readInt() != 0 }

    private fun <T> transact(service: IBinder, code: Int, argument: Int? = null, read: (Parcel) -> T): T {
        check(service.interfaceDescriptor == "com.bt.BTFeature") { "Interface Bluetooth incompatível" }
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken("com.bt.BTFeature")
            argument?.let(data::writeInt)
            check(service.transact(code, data, reply, 0)) { "Comando Bluetooth indisponível: $code" }
            reply.readException()
            return read(reply)
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    private fun clearConnection() {
        binder = null
        title = ""; artist = ""; activated = false; metadataRequested = false
    }

    private fun unbind() {
        if (bound) runCatching { appContext.unbindService(connection) }
        bound = false
    }

    override fun release() {
        released = true
        if (registered) appContext.unregisterReceiver(receiver)
        registered = false
        unbind()
        clearConnection()
    }

    private companion object {
        const val TAG = "NwdBluetoothMusic"
        const val SERVICE_PACKAGE = "com.bt.bc03"
        const val SERVICE_CLASS = "com.bt.bc03.BTService"
        const val MUSIC_PACKAGE = "com.nwd.bt.music"
        const val ACTION_ID3 = "com.bt.ACTION_AVRCP_MUSIC_ID3"
        const val ACTION_RELEASE = "com.bt.ACTION_A2DP_RELEASE"
        const val PLAY_CONTROL = 23
        const val IS_PLAYING = 24
        const val IS_A2DP_CONNECTED = 36
        const val IS_AVRCP_CONNECTED = 37
        const val SET_MUSIC_MUTE = 39
        const val IS_MUSIC_MUTED = 59
        const val QUERY_ID3 = 60
    }
}
