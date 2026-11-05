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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.IOException

class UsbSerialManager(
    private val context: Context,
    private val telemetryRepository: TelemetryRepository,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : SerialInputOutputManager.Listener {

    private val TAG = "UsbSerialManager"
    private val ACTION_USB_PERMISSION = "com.celta.launcher.USB_PERMISSION"

    private val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    private var serialPort: UsbSerialPort? = null
    private var ioManager: SerialInputOutputManager? = null
    private val lineBuffer = StringBuilder()

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) {
            val action = intent?.action
            if (ACTION_USB_PERMISSION == action) {
                synchronized(this) {
                    val device: UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    }
                    if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                        device?.let { connectToDevice(it) }
                    } else {
                        Log.d(TAG, "Permissao USB negada para o dispositivo")
                    }
                }
            } else if (UsbManager.ACTION_USB_DEVICE_DETACHED == action) {
                disconnect()
            }
        }
    }

    fun start() {
        val filter = IntentFilter(ACTION_USB_PERMISSION).apply {
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(usbReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(usbReceiver, filter)
        }
        scanAndConnect()
    }

    fun stop() {
        try {
            context.unregisterReceiver(usbReceiver)
        } catch (e: Exception) {
            // Ignora se nao estava registrado
        }
        disconnect()
    }

    fun scanAndConnect() {
        val availableDrivers = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)
        if (availableDrivers.isEmpty()) {
            Log.d(TAG, "Nenhum dispositivo USB Serial compativel encontrado")
            return
        }

        val driver = availableDrivers[0]
        val connection = usbManager.openDevice(driver.device)

        if (connection == null) {
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val permissionIntent = PendingIntent.getBroadcast(
                context, 0, Intent(ACTION_USB_PERMISSION), flags
            )
            usbManager.requestPermission(driver.device, permissionIntent)
            return
        }

        connectToDevice(driver.device)
    }

    private fun connectToDevice(device: UsbDevice) {
        val availableDrivers = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)
        val driver = availableDrivers.firstOrNull { it.device == device } ?: return
        val connection = usbManager.openDevice(driver.device) ?: return

        try {
            val port = driver.ports[0]
            port.open(connection)
            port.setParameters(115200, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
            try {
                port.dtr = true
                port.rts = true
            } catch (ignored: Exception) {}

            serialPort = port
            ioManager = SerialInputOutputManager(port, this)
            ioManager?.start()

            telemetryRepository.setSourceMode(TelemetrySourceMode.USB_SERIAL)
            Log.d(TAG, "Conexao USB Serial estabelecida a 115200 baud!")
        } catch (e: IOException) {
            Log.e(TAG, "Erro ao abrir porta USB Serial: ${e.message}")
            disconnect()
        }
    }

    private fun disconnect() {
        ioManager?.let {
            it.listener = null
            it.stop()
        }
        ioManager = null
        try {
            serialPort?.close()
        } catch (ignored: IOException) {}
        serialPort = null
    }

    override fun onNewData(data: ByteArray?) {
        if (data == null || data.isEmpty()) return
        val text = String(data, Charsets.UTF_8)
        Log.d(TAG, "RAW USB: $text")

        synchronized(lineBuffer) {
            lineBuffer.append(text)
            var newlineIdx: Int
            while (lineBuffer.indexOf("\n").also { newlineIdx = it } >= 0) {
                val line = lineBuffer.substring(0, newlineIdx).trim()
                lineBuffer.delete(0, newlineIdx + 1)
                if (line.isNotEmpty()) {
                    Log.d(TAG, "LINHA RECEBIDA: $line")
                    scope.launch {
                        telemetryRepository.processJsonLine(line)
                    }
                }
            }
        }
    }

    override fun onRunError(e: Exception?) {
        Log.e(TAG, "Erro de E/S na serial USB: ${e?.message}")
        disconnect()
    }
}
