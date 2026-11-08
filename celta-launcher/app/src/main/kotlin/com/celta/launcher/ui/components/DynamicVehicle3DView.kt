package com.celta.launcher.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.celta.launcher.model.Car3DConfiguration
import com.celta.launcher.model.VehicleTelemetry

/** Mantido por compatibilidade: o enum vive no domínio (model). */
typealias NeonViewTheme = com.celta.launcher.model.NeonViewTheme

class CarWebGLBridge(
    private val onUpdateConfig: ((Car3DConfiguration) -> Unit)?,
    private val currentConfigProvider: () -> Car3DConfiguration
) {
    @JavascriptInterface
    fun onCarStateChanged(
        paintHex: String,
        rimScale: Float,
        suspY: Float,
        hoodOpen: Boolean,
        doorsOpen: Boolean,
        studioThemeIdx: Int
    ) {
        val current = currentConfigProvider()
        onUpdateConfig?.invoke(
            current.copy(
                paintHex = paintHex,
                rimScale = rimScale,
                suspY = suspY,
                hoodOpen = hoodOpen,
                doorsOpen = doorsOpen,
                studioThemeIdx = studioThemeIdx
            )
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DynamicVehicle3DView(
    telemetry: VehicleTelemetry,
    config: Car3DConfiguration = Car3DConfiguration(),
    onUpdateConfig: ((Car3DConfiguration) -> Unit)? = null,
    onOpenGarage: (() -> Unit)? = null,
    isGaragePreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val modeParam = if (isGaragePreview) "garage" else "cluster"

    var lastSentSpeed by remember { mutableStateOf(-1) }
    var lastSentRpm by remember { mutableStateOf(-1) }
    var lastSentTemp by remember { mutableStateOf(-1) }

    // Sincroniza telemetria OBD2 ao vivo com o motor WebGL 3D com deadband inteligente
    // Reduz drasticamente chamadas IPC de evaluateJavascript e libera a UI thread
    LaunchedEffect(telemetry.displaySpeed, telemetry.displayRpm, telemetry.displayCoolant) {
        val speed = telemetry.displaySpeed
        val rpm = telemetry.displayRpm
        val temp = if (telemetry.displayCoolant > 0) telemetry.displayCoolant else 88

        if (kotlin.math.abs(speed - lastSentSpeed) >= 2f ||
            kotlin.math.abs(rpm - lastSentRpm) >= 70f ||
            temp != lastSentTemp
        ) {
            lastSentSpeed = speed
            lastSentRpm = rpm
            lastSentTemp = temp
            webViewRef?.evaluateJavascript(
                "if(window.updateObdTelemetry) window.updateObdTelemetry($speed, $rpm, $temp);",
                null
            )
        }
    }

    // Sincroniza a customização feita na Garagem 3D com a visualização do Cluster
    LaunchedEffect(
        config.paintHex,
        config.rimScale,
        config.suspY,
        config.hoodOpen,
        config.doorsOpen,
        config.studioThemeIdx
    ) {
        val js = "if(window.applySharedCarState) window.applySharedCarState('${config.paintHex}', ${config.rimScale}f, ${config.suspY}f, ${config.hoodOpen}, ${config.doorsOpen}, ${config.studioThemeIdx});"
            .replace("f,", ",")
        webViewRef?.evaluateJavascript(js, null)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0B0E14))
            .border(
                1.dp,
                if (telemetry.isOverheating) Color(0xFFFF1744) else Color(0xFF1F2937),
                RoundedCornerShape(18.dp)
            )
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                    setBackgroundColor(AndroidColor.parseColor("#0B0E14"))
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    overScrollMode = android.view.View.OVER_SCROLL_NEVER
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        allowFileAccess = true
                        allowContentAccess = true
                        @Suppress("DEPRECATION")
                        allowFileAccessFromFileURLs = false
                        @Suppress("DEPRECATION")
                        allowUniversalAccessFromFileURLs = false
                        cacheMode = WebSettings.LOAD_DEFAULT
                        mediaPlaybackRequiresUserGesture = false
                    }
                    addJavascriptInterface(
                        CarWebGLBridge(onUpdateConfig) { config },
                        "AndroidBridge"
                    )
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            val initJs = "if(window.applySharedCarState) window.applySharedCarState('${config.paintHex}', ${config.rimScale}, ${config.suspY}, ${config.hoodOpen}, ${config.doorsOpen}, ${config.studioThemeIdx});"
                            view?.evaluateJavascript(initJs, null)
                        }
                    }
                    webChromeClient = WebChromeClient()
                    loadUrl("file:///android_asset/tesla_byd_garage.html?mode=$modeParam")
                    webViewRef = this
                }
            },
            update = { view ->
                webViewRef = view
            }
        )

        // Botão rápido no canto inferior direito do Cluster para abrir a Garagem 3D completa
        if (!isGaragePreview && onOpenGarage != null) {
            Text(
                text = "🎨 GARAGEM",
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF00E5FF),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xCC0F172A))
                    .border(1.dp, Color(0x6600E5FF), RoundedCornerShape(8.dp))
                    .clickable { onOpenGarage() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
