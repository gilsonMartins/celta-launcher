package com.celta.launcher.ui.main

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import com.celta.launcher.R
import com.celta.launcher.domain.SafeDrivingPolicy
import com.celta.launcher.domain.TelemetrySourceMode
import com.celta.launcher.model.VehicleTelemetry
import com.celta.launcher.ui.designsystem.organisms.AutomotiveTopBar
import com.celta.launcher.ui.dialogs.AppDrawerDialog
import com.celta.launcher.ui.designsystem.organisms.LauncherDock
import com.celta.launcher.ui.designsystem.organisms.MediaPlaybackCard
import com.celta.launcher.ui.designsystem.organisms.SpeedometerCard
import com.celta.launcher.ui.designsystem.templates.AutomotiveCompactLandscapeTemplate
import com.celta.launcher.ui.designsystem.templates.AutomotivePortraitTemplate
import com.celta.launcher.ui.designsystem.templates.AutomotiveWidescreenTemplate
import com.celta.launcher.ui.designsystem.tokens.AutomotiveBreakpoints
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.WindowProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun SmartLauncherShell(
    telemetry: VehicleTelemetry,
    sourceMode: TelemetrySourceMode,
    activeTab: AppScreenTab,
    onSelectTab: (AppScreenTab) -> Unit,
    onToggleMode: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenTrip: () -> Unit,
    onOpenMaintenance: () -> Unit,
    musicState: MusicUiState,
    onToggleMusic: () -> Unit,
    onPreviousTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onRefreshMusic: () -> Unit,
    onBlockedAction: () -> Unit = {},
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
    secondaryScreen: @Composable () -> Unit
) {
    val context = LocalContext.current
    var showApps by remember { mutableStateOf(false) }
    val demo = sourceMode == TelemetrySourceMode.MOCK_DEMO
    val safeDriving = SafeDrivingPolicy.isActive(telemetry)

    BackHandler(enabled = activeTab != AppScreenTab.CLUSTER && !showApps) {
        onSelectTab(AppScreenTab.CLUSTER)
    }

    if (showApps && !safeDriving) {
        AppDrawerDialog(
            onDismiss = { showApps = false },
            onSelectTab = { showApps = false; onSelectTab(it) },
            onOpenTrip = { showApps = false; onOpenTrip() },
            onOpenMaintenance = { showApps = false; onOpenMaintenance() },
            onToggleMode = onToggleMode,
            demo = demo
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AutomotiveColors.Background)
            .safeDrawingPadding()
    ) {
        val windowProfile = AutomotiveBreakpoints.resolveProfile(maxWidth, maxHeight)
        val isCompact = windowProfile != WindowProfile.WIDESCREEN

        val statusText = when {
            demo -> "Demonstração"
            telemetry.status == "no_ecu" -> "Sem resposta da ECU"
            !telemetry.hasAnyReading -> "Aguardando dados"
            !telemetry.hasFreshReading() -> "Leitura desatualizada"
            telemetry.status == "ok" -> "Scanner Conectado"
            else -> "Aguardando scanner"
        }
        val statusColor = if (demo || (telemetry.status == "ok" && telemetry.hasAnyReading && telemetry.hasFreshReading())) {
            AutomotiveColors.Mint
        } else {
            AutomotiveColors.TextSecondary
        }

        // Slots Comuns
        val headerSlot: @Composable () -> Unit = {
            AutomotiveTopBar(
                statusText = statusText,
                statusColor = statusColor,
                coolantTempC = telemetry.coolant,
                isOverheating = telemetry.isOverheating,
                voltageV = telemetry.volt,
                isBatteryLow = telemetry.isBatteryLow,
                onLogoClick = { onSelectTab(AppScreenTab.CLUSTER) },
                compact = isCompact
            )
        }

        val safetyAlertSlot: @Composable () -> Unit = {
            if (safeDriving) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF4A3820), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color(0xFFFFD58F),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "MODO SEGURO · ações bloqueadas acima de ${SafeDrivingPolicy.ACTIVATION_SPEED_KMH.toInt()} km/h",
                        color = Color(0xFFFFE5B5),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        val clusterSlot: @Composable () -> Unit = {
            SpeedometerCard(
                currentSpeedKmh = telemetry.speed?.toInt() ?: 0,
                currentRpm = telemetry.rpm?.toInt() ?: 0,
                compact = isCompact,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onOpenTrip)
            )
        }

        val centerVisualSlot: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(enabled = !safeDriving) {
                        if (safeDriving) onBlockedAction() else onSelectTab(AppScreenTab.GARAGE_3D)
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.celta_hero),
                    contentDescription = "Celta Prata. Toque para informações do veículo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }

        val musicSlot: @Composable () -> Unit = {
            val tracks = musicState.tracks
            val currentTrack = tracks.getOrNull(musicState.currentIndex)
            MediaPlaybackCard(
                title = currentTrack?.title ?: "Música Bluetooth",
                artist = currentTrack?.artist ?: if (musicState.bluetoothConnected) "Celular Conectado" else "Toque para Conectar",
                isPlaying = musicState.isPlaying,
                bluetoothConnected = musicState.bluetoothConnected,
                onTogglePlay = onToggleMusic,
                onPrevious = onPreviousTrack,
                onNext = onNextTrack,
                onRefresh = onRefreshMusic,
                compact = isCompact,
                modifier = Modifier.fillMaxSize()
            )
        }

        val dockSlot: @Composable () -> Unit = {
            LauncherDock(
                onOpenWaze = { openPackage(context, "com.waze") },
                onOpenMusic = onToggleMusic,
                onOpenRadio = { openPackage(context, "com.nwd.radio") },
                onOpenPhone = { openPackage(context, "com.nwd.android.phone") },
                onOpenApps = { if (safeDriving) onBlockedAction() else showApps = true },
                onOpenJarvis = onOpenVoice,
                compact = isCompact,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Renderização Condicional de Telas Secundárias vs Cluster
        if (activeTab != AppScreenTab.CLUSTER) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(AutomotiveSpacing.md)
            ) {
                TextButton(onClick = { onSelectTab(AppScreenTab.CLUSTER) }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = AutomotiveColors.Mint)
                    Spacer(Modifier.width(8.dp))
                    Text("Início · ${activeTab.label}", color = AutomotiveColors.Mint)
                }
                Box(modifier = Modifier.weight(1f)) {
                    secondaryScreen()
                }
            }
        } else {
            // Renderização via Templates Adaptativos do Atomic Design
            when (windowProfile) {
                WindowProfile.WIDESCREEN -> {
                    AutomotiveWidescreenTemplate(
                        headerSlot = {
                            Column(verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)) {
                                headerSlot()
                                safetyAlertSlot()
                            }
                        },
                        clusterSlot = clusterSlot,
                        centerVisualSlot = centerVisualSlot,
                        rightPanelSlot = musicSlot,
                        dockSlot = {
                            Box(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                                dockSlot()
                            }
                        }
                    )
                }
                WindowProfile.COMPACT_LANDSCAPE -> {
                    AutomotiveCompactLandscapeTemplate(
                        headerSlot = {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                headerSlot()
                                safetyAlertSlot()
                            }
                        },
                        sideDockSlot = {
                            LauncherDock(
                                onOpenWaze = { openPackage(context, "com.waze") },
                                onOpenMusic = onToggleMusic,
                                onOpenRadio = { openPackage(context, "com.nwd.radio") },
                                onOpenPhone = { openPackage(context, "com.nwd.android.phone") },
                                onOpenApps = { if (safeDriving) onBlockedAction() else showApps = true },
                                onOpenJarvis = onOpenVoice,
                                compact = true,
                                vertical = true
                            )
                        },
                        clusterSlot = clusterSlot,
                        centerVisualSlot = centerVisualSlot,
                        musicSlot = musicSlot
                    )
                }
                WindowProfile.COMPACT_PORTRAIT -> {
                    AutomotivePortraitTemplate(
                        headerSlot = headerSlot,
                        safetyAlertSlot = safetyAlertSlot,
                        clusterSlot = clusterSlot,
                        centerVisualSlot = centerVisualSlot,
                        musicSlot = musicSlot,
                        dockSlot = dockSlot
                    )
                }
            }
        }

        overlay()
    }
}

private fun openPackage(context: Context, packageName: String) = openFirstPackage(context, listOf(packageName))

private fun openFirstPackage(context: Context, packages: List<String>) {
    val opened = packages.any { name ->
        runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(name) ?: return@runCatching false
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }
    if (!opened) Toast.makeText(context, "Aplicativo indisponível nesta central", Toast.LENGTH_SHORT).show()
}
