package com.celta.launcher

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.celta.launcher.audio.AudioAlertManager
import com.celta.launcher.audio.JarvisClip
import com.celta.launcher.ui.theme.CeltaLauncherTheme

class MainActivity : ComponentActivity() {

    private val audioTestReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val seq = intent?.getStringArrayListExtra("seq")
            if (seq != null && seq.isNotEmpty()) {
                AudioAlertManager.activeInstance?.playSequence(seq)
                return
            }
            if (intent?.hasExtra("temp") == true) {
                val temp = intent.getFloatExtra("temp", 90f)
                AudioAlertManager.activeInstance?.speakTemperature(temp)
                return
            }
            if (intent?.hasExtra("speed") == true) {
                val speed = intent.getFloatExtra("speed", 60f)
                AudioAlertManager.activeInstance?.speakSpeed(speed)
                return
            }
            if (intent?.hasExtra("rpm") == true) {
                val rpm = intent.getFloatExtra("rpm", 2500f)
                AudioAlertManager.activeInstance?.speakRpm(rpm)
                return
            }
            if (intent?.hasExtra("voltage") == true) {
                val volt = intent.getFloatExtra("voltage", 14.2f)
                AudioAlertManager.activeInstance?.speakVoltage(volt)
                return
            }
            if (intent?.hasExtra("time") == true) {
                AudioAlertManager.activeInstance?.speakTime()
                return
            }
            if (intent?.hasExtra("report") == true) {
                AudioAlertManager.activeInstance?.speakFullReport(1100f, 90f, 14.1f)
                return
            }
            val cmd = intent?.getStringExtra("cmd")
            if (cmd != null) {
                AudioAlertManager.activeInstance?.speak(cmd)
                return
            }
            val clipName = intent?.getStringExtra("clip") ?: "test"
            val clip = JarvisClip.entries.firstOrNull { it.file.equals(clipName, ignoreCase = true) } ?: JarvisClip.TEST
            AudioAlertManager.activeInstance?.play(clip)
        }
    }

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        // Permissões de microfone, música e Bluetooth tratadas
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val filter = IntentFilter("com.celta.launcher.TEST_AUDIO")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(audioTestReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(audioTestReceiver, filter)
        }

        // Solicita permissão de gravação de áudio caso ainda não concedida
        val permissions = buildList {
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.RECORD_AUDIO)
            val musicPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
            if (ContextCompat.checkSelfPermission(this@MainActivity, musicPermission)
                != PackageManager.PERMISSION_GRANTED) add(musicPermission)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.BLUETOOTH_CONNECT)
                    != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.BLUETOOTH_CONNECT)
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.BLUETOOTH_SCAN)
                    != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.BLUETOOTH_SCAN)
            }
        }
        if (permissions.isNotEmpty()) {
            requestPermissionsLauncher.launch(permissions.toTypedArray())
        }

        // Modo Imersivo para Painel Automotivo (esconde barras do Android)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            CeltaLauncherTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainNavigation()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(audioTestReceiver)
        } catch (ignored: Exception) {}
    }
}
