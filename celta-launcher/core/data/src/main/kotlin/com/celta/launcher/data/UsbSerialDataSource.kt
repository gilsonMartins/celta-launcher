package com.celta.launcher.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.util.Log
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import com.hoho.android.usbserial.util.SerialInputOutputManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.io.IOException

/** Eventos da ponte ESP32 → USB-Serial. */
sealed interface SerialEvent {
    data object WaitingDevice : SerialEvent
    data object Connected : SerialEvent
    data class Error(val message: String) : SerialEvent
    data class Line(val text: String) : SerialEvent
}

/** Fonte de linhas da serial (abstração para testes e DIP). */
interface SerialLineSource {
    /** Flow frio: conecta ao coletar e libera porta/receiver ao cancelar. */
    fun events(): Flow<SerialEvent>
}

/**
 * Ponte USB-Serial (CH340/CP2102/FTDI) envelopada em `callbackFlow` (Regra 02, Art. II).
 * Todo recurso (receiver, ioManager, porta) é liberado em `awaitClose`.
 */
class UsbSerialDataSource(private val context: Context) : SerialLineSource {

    override fun events(): Flow<SerialEvent> = callbackFlow {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        var serialPort: UsbSerialPort? = null
        var ioManager: SerialInputOutputManager? = null
        val lineBuffer = StringBuilder()

        val serialListener = object : SerialInputOutputManager.Listener {
            override fun onNewData(data: ByteArray?) {
                if (data == null || data.isEmpty()) return
                synchronized(lineBuffer) {
                    lineBuffer.append(String(data, Charsets.UTF_8))
                    var idx = lineBuffer.indexOf("\n")
                    while (idx >= 0) {
                        val line = lineBuffer.substring(0, idx).trim()
                        lineBuffer.delete(0, idx + 1)
                        // Envio bloqueante na thread da serial preserva a ordem das leituras.
                        if (line.isNotEmpty()) trySendBlocking(SerialEvent.Line(line))
                        idx = lineBuffer.indexOf("\n")
                    }
                    if (lineBuffer.length > MAX_BUFFER) lineBuffer.setLength(0)
                }
            }

            override fun onRunError(e: Exception?) {
                trySend(SerialEvent.Error(e?.message ?: "Erro de E/S na serial"))
                disconnect(ioManager, serialPort).also { ioManager = null; serialPort = null }
                trySend(SerialEvent.WaitingDevice)
            }
        }

        fun connect(device: UsbDevice) {
            if (serialPort != null) return
            val driver = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)
                .firstOrNull { it.device == device } ?: return
            val connection = usbManager.openDevice(driver.device) ?: return
            try {
                val port = driver.ports[0]
                port.open(connection)
                port.setParameters(BAUD_RATE, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
                runCatching { port.dtr = true; port.rts = true }
                serialPort = port
                ioManager = SerialInputOutputManager(port, serialListener).also { it.start() }
                trySend(SerialEvent.Connected)
            } catch (e: IOException) {
                Log.e(TAG, "Erro ao abrir porta USB Serial: ${e.message}")
                connection.close()
                disconnect(ioManager, serialPort).also { ioManager = null; serialPort = null }
                trySend(SerialEvent.Error(e.message ?: "Falha ao abrir porta"))
            }
        }

        fun scanAndConnect() {
            val driver = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager).firstOrNull()
            if (driver == null) {
                trySend(SerialEvent.WaitingDevice)
                return
            }
            if (!usbManager.hasPermission(driver.device)) {
                val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                } else PendingIntent.FLAG_UPDATE_CURRENT
                val intent = Intent(ACTION_USB_PERMISSION).setPackage(context.packageName)
                usbManager.requestPermission(driver.device, PendingIntent.getBroadcast(context, 0, intent, flags))
                return
            }
            connect(driver.device)
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                when (intent?.action) {
                    ACTION_USB_PERMISSION -> {
                        val device: UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION") intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                        }
                        if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                            device?.let { connect(it) }
                        } else {
                            trySend(SerialEvent.Error("Permissão USB negada"))
                        }
                    }
                    UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                        disconnect(ioManager, serialPort).also { ioManager = null; serialPort = null }
                        synchronized(lineBuffer) { lineBuffer.setLength(0) }
                        trySend(SerialEvent.WaitingDevice)
                    }
                    UsbManager.ACTION_USB_DEVICE_ATTACHED -> scanAndConnect()
                }
            }
        }

        val filter = IntentFilter(ACTION_USB_PERMISSION).apply {
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        scanAndConnect()

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
            disconnect(ioManager, serialPort)
            ioManager = null
            serialPort = null
        }
    }

    private fun disconnect(io: SerialInputOutputManager?, port: UsbSerialPort?) {
        io?.let { it.listener = null; it.stop() }
        try { port?.close() } catch (_: IOException) {}
    }

    private companion object {
        const val TAG = "UsbSerialDataSource"
        const val ACTION_USB_PERMISSION = "com.celta.launcher.USB_PERMISSION"
        const val BAUD_RATE = 115200
        const val MAX_BUFFER = 8192
    }
}
