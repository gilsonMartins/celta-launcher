package com.celta.launcher.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celta.launcher.data.TelemetrySourceMode
import com.celta.launcher.ui.main.AppScreenTab

@Composable
fun LauncherDock(
    activeTab: AppScreenTab,
    onSelectTab: (AppScreenTab) -> Unit,
    currentMode: TelemetrySourceMode,
    onToggleMode: () -> Unit,
    onOpenVoice: () -> Unit = {},
    accentColor: Color = Color(0xFF00E5FF),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF121620))
            .border(1.dp, Color(0xFF232B3A), RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Esquerda: Botão Jarvis por Toque + Atalhos Rápidos (Waze e música local)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppLauncherButton(
                    label = "Jarvis",
                    iconEmoji = "🎙️",
                    onClick = onOpenVoice
                )
                AppLauncherButton(
                    label = "Waze",
                    iconEmoji = "📍",
                    onClick = { launchApp(context, "com.waze", "geo:0,0?q=") }
                )
                AppLauncherButton(
                    label = "Música",
                    iconEmoji = "🎵",
                    onClick = { }
                )
            }

            // 2. Centro: Seletor Principal de Abas (Cluster | Garagem 3D | Diagnóstico)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0B0E16))
                    .border(1.dp, Color(0xFF1F2737), RoundedCornerShape(12.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppScreenTab.entries.forEach { tab ->
                    val isSelected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (isSelected) accentColor.copy(alpha = 0.22f)
                                else Color.Transparent
                            )
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) accentColor else Color.Transparent,
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = tab.icon, fontSize = 11.sp)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = tab.label,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                                color = if (isSelected) Color.White else Color(0xFF8E99A8)
                            )
                        }
                    }
                }
            }

            // 3. Direita: Alternador de Fonte (Simulador vs USB Real)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (currentMode == TelemetrySourceMode.MOCK_DEMO)
                            Color(0xFF00E5FF).copy(alpha = 0.15f)
                        else
                            Color(0xFF00E676).copy(alpha = 0.15f)
                    )
                    .border(
                        1.dp,
                        if (currentMode == TelemetrySourceMode.MOCK_DEMO)
                            Color(0xFF00E5FF)
                        else
                            Color(0xFF00E676),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onToggleMode() }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (currentMode == TelemetrySourceMode.MOCK_DEMO) "SIMULADOR" else "USB REAL",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (currentMode == TelemetrySourceMode.MOCK_DEMO) Color(0xFF00E5FF) else Color(0xFF00E676)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "🔄", fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun AppLauncherButton(
    label: String,
    iconEmoji: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1A202E))
            .border(1.dp, Color(0xFF2B3548), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = iconEmoji, fontSize = 11.sp)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

private fun launchApp(context: Context, packageName: String, fallbackUri: String?) {
    val pm = context.packageManager
    val launchIntent = pm.getLaunchIntentForPackage(packageName)
    if (launchIntent != null) {
        context.startActivity(launchIntent)
    } else if (fallbackUri != null) {
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUri))
        if (geoIntent.resolveActivity(pm) != null) {
            context.startActivity(geoIntent)
        } else {
            com.celta.launcher.audio.AudioAlertManager.activeInstance?.play(com.celta.launcher.audio.JarvisClip.APP_UNAVAILABLE)
        }
    } else {
        com.celta.launcher.audio.AudioAlertManager.activeInstance?.play(com.celta.launcher.audio.JarvisClip.APP_UNAVAILABLE)
    }
}
