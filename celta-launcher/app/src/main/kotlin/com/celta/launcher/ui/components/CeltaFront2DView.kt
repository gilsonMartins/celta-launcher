package com.celta.launcher.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CeltaFront2DView(
    telemetry: VehicleTelemetry,
    config: Car3DConfiguration = Car3DConfiguration(),
    headlightsOn: Boolean = true,
    hazardOn: Boolean = false,
    turntableOn: Boolean = true,
    onOpenGarage: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Sincroniza telemetria OBD2 ao vivo (temperatura, velocidade, rotação) com a cena 3D frontal
    LaunchedEffect(telemetry.displaySpeed, telemetry.displayRpm, telemetry.displayCoolant) {
        val speed = telemetry.displaySpeed
        val rpm = telemetry.displayRpm
        val temp = if (telemetry.displayCoolant > 0) telemetry.displayCoolant else 88
        webViewRef?.evaluateJavascript(
            "if(window.updateObdTelemetry) window.updateObdTelemetry($speed, $rpm, $temp);",
            null
        )
    }

    // Sincroniza a cor da pintura metálica selecionada na Garagem
    LaunchedEffect(config.paintHex) {
        webViewRef?.evaluateJavascript(
            "if(window.applySharedCarState) window.applySharedCarState('${config.paintHex}');",
            null
        )
    }

    // Sincroniza faróis acionados por voz ou toque
    LaunchedEffect(headlightsOn) {
        webViewRef?.evaluateJavascript(
            "if(window.setHeadlights) window.setHeadlights($headlightsOn);",
            null
        )
    }

    // Sincroniza pisca-alerta acionado por voz ou toque
    LaunchedEffect(hazardOn) {
        webViewRef?.evaluateJavascript(
            "if(window.setHazard) window.setHazard($hazardOn);",
            null
        )
    }

    // Sincroniza giro 360 ativado por voz ou toque
    LaunchedEffect(turntableOn) {
        webViewRef?.evaluateJavascript(
            "if(window.setTurntable) window.setTurntable($turntableOn);",
            null
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF090D14))
            .border(
                1.dp,
                if (telemetry.isOverheating) Color(0xFFFF1744) else Color(0xFF1E293B),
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
                    setBackgroundColor(AndroidColor.parseColor("#090D14"))
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        allowFileAccess = true
                        allowContentAccess = true
                        @Suppress("DEPRECATION")
                        allowFileAccessFromFileURLs = false
                        @Suppress("DEPRECATION")
                        allowUniversalAccessFromFileURLs = false
                        cacheMode = WebSettings.LOAD_NO_CACHE
                        mediaPlaybackRequiresUserGesture = false
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            view?.evaluateJavascript(
                                "if(window.applySharedCarState) window.applySharedCarState('${config.paintHex}');",
                                null
                            )
                        }
                    }
                    webChromeClient = WebChromeClient()
                    loadUrl("file:///android_asset/celta_front_3d.html")
                    webViewRef = this
                }
            },
            update = { view ->
                webViewRef = view
            }
        )

        // Botão de atalho rápido para a Garagem 3D completa no canto inferior
        if (onOpenGarage != null) {
            Text(
                text = "🎨 3D GARAGEM",
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF00E676),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xCC0F172A))
                    .border(0.8.dp, Color(0xFF00E676), RoundedCornerShape(8.dp))
                    .clickable { onOpenGarage() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
