package com.celta.launcher.ui.main

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import com.celta.launcher.domain.TelemetrySourceMode
import com.celta.launcher.model.VehicleTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private val Mint = Color(0xFF78EDBD)
private val Graphite = Color(0xFF171C21)
private val Panel = Color(0xFF252D34)
private val Muted = Color(0xFFB9C1C8)
private const val SafeDrivingSpeedKmh = 10f

@Composable
private fun LocalMusicPanel(
    musicState: MusicUiState,
    onToggleMusic: () -> Unit,
    onPreviousTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onRefreshMusic: () -> Unit,
    compact: Boolean = false
) {
    val tracks = musicState.tracks
    val current = tracks.getOrNull(musicState.currentIndex)
    LaunchedEffect(Unit) { onRefreshMusic() }
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)) {
        Text(current?.title ?: "Música Bluetooth", color = Color.White,
            fontSize = if (compact) 17.sp else 22.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(current?.artist ?: if (musicState.bluetoothConnected) "Celular conectado" else "Conecte o celular por Bluetooth",
            color = Muted, fontSize = if (compact) 13.sp else 16.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(if (musicState.bluetoothConnected) "Áudio Bluetooth conectado" else "Aguardando conexão Bluetooth",
            color = if (musicState.bluetoothOutput) Mint else Muted, fontSize = if (compact) 12.sp else 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPreviousTrack) { Icon(Icons.Rounded.SkipPrevious, "Anterior", tint = Color.White) }
            Button(onClick = onToggleMusic, enabled = musicState.bluetoothConnected,
                colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Graphite)) {
                Icon(if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Reproduzir")
            }
            IconButton(onClick = onNextTrack) { Icon(Icons.Rounded.SkipNext, "Próxima", tint = Color.White) }
            IconButton(onClick = onRefreshMusic) { Icon(Icons.Rounded.Refresh, "Atualizar", tint = Mint) }
        }
    }
}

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
    val safeDriving = telemetry.hasFreshReading() && (telemetry.speed ?: 0f) >= SafeDrivingSpeedKmh
    BackHandler(enabled = activeTab != AppScreenTab.CLUSTER && !showApps) {
        onSelectTab(AppScreenTab.CLUSTER)
    }
    if (showApps && !safeDriving) AppLibrary(
        onDismiss = { showApps = false },
        onSelectTab = { showApps = false; onSelectTab(it) },
        onOpenTrip = { showApps = false; onOpenTrip() },
        onOpenMaintenance = { showApps = false; onOpenMaintenance() },
        onToggleMode = onToggleMode,
        demo = demo
    )
    BoxWithConstraints(modifier.fillMaxSize().background(Graphite).safeDrawingPadding()) {
        val phone = maxWidth < 600.dp
        val narrow = maxWidth < 800.dp
        val compact = maxHeight < 480.dp || phone
        val gap = when {
            phone -> 8.dp
            compact -> 12.dp
            narrow -> 16.dp
            else -> 20.dp
        }
        Column(Modifier.fillMaxSize().padding(if (phone) 8.dp else gap), verticalArrangement = Arrangement.spacedBy(gap)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(painterResource(R.drawable.smart_brand), "Início", Modifier
                    .size(if (phone) 40.dp else if (compact) 48.dp else 64.dp).clip(RoundedCornerShape(if (phone) 12.dp else 16.dp))
                    .clickable { onSelectTab(AppScreenTab.CLUSTER) })
                Text("CarLauncher", color = Color.White, fontSize = if (phone) 20.sp else if (compact) 24.sp else 32.sp,
                    fontWeight = FontWeight.Bold, maxLines = 1)
                Text(when {
                    demo -> "Demonstração"
                    telemetry.status == "no_ecu" -> "Sem resposta da ECU"
                    !telemetry.hasAnyReading -> "Aguardando dados do scanner"
                    !telemetry.hasFreshReading() -> "Leitura desatualizada"
                    telemetry.status == "ok" -> "Dados do scanner recebidos"
                    else -> "Aguardando scanner"
                },
                    color = if (demo || (telemetry.status == "ok" && telemetry.hasAnyReading && telemetry.hasFreshReading())) Mint else Muted,
                    fontSize = if (phone) 11.sp else if (compact) 14.sp else 18.sp, maxLines = 1,
                    modifier = Modifier.weight(1f), overflow = TextOverflow.Ellipsis)
                if (!narrow) {
                    SensorChip(Icons.Rounded.DeviceThermostat,
                        telemetry.coolant?.let { "${it.toInt()} °C" } ?: "— °C",
                        if (telemetry.isOverheating) Color(0xFFFFAE80) else Mint, compact || phone)
                    SensorChip(Icons.Rounded.BatteryStd,
                        telemetry.volt?.let { String.format(Locale.forLanguageTag("pt-BR"), "%.1f V", it) } ?: "— V",
                        if (telemetry.volt != null && telemetry.isBatteryLow) Color(0xFFFFAE80) else Mint, compact || phone)
                }
            }
            if (safeDriving) {
                Row(
                    Modifier.fillMaxWidth().background(Color(0xFF4A3820), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFFFFD58F), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("MODO SEGURO · ações detalhadas bloqueadas acima de ${SafeDrivingSpeedKmh.toInt()} km/h", color = Color(0xFFFFE5B5), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (narrow) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SensorChip(Icons.Rounded.DeviceThermostat,
                        telemetry.coolant?.let { "${it.toInt()} °C" } ?: "— °C",
                        if (telemetry.isOverheating) Color(0xFFFFAE80) else Mint, compact)
                    SensorChip(Icons.Rounded.BatteryStd,
                        telemetry.volt?.let { String.format(Locale.forLanguageTag("pt-BR"), "%.1f V", it) } ?: "— V",
                        if (telemetry.volt != null && telemetry.isBatteryLow) Color(0xFFFFAE80) else Mint, compact)
                }
            }
            if (telemetry.isOverheating) {
                Text(if (telemetry.isOverheatingCritical) "Temperatura alta · Pare em local seguro" else "Atenção à temperatura do motor",
                    color = Color(0xFFFFC7AF), fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().background(Color(0xFF5B2827), RoundedCornerShape(12.dp)).padding(10.dp))
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (activeTab == AppScreenTab.CLUSTER) {
                    if (narrow) {
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
                            Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp))
                                .background(Panel).clickable(onClick = onOpenTrip).padding(16.dp),
                                verticalArrangement = Arrangement.Center) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(telemetry.speed?.toInt()?.toString() ?: "—", color = Color.White,
                                    fontSize = if (phone) 54.sp else 72.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text("km/h", color = Muted, fontSize = if (phone) 14.sp else 18.sp, modifier = Modifier.padding(start = 6.dp, bottom = if (phone) 6.dp else 10.dp))
                                }
                                Text(telemetry.rpm?.let { "${it.toInt()} rpm" } ?: "— rpm", color = Muted, fontSize = if (phone) 16.sp else 20.sp)
                            }
                            Box(Modifier.weight(1.15f).fillMaxWidth().clip(RoundedCornerShape(20.dp))
                                .clickable(enabled = !safeDriving) { if (safeDriving) onBlockedAction() else onSelectTab(AppScreenTab.GARAGE_3D) }, contentAlignment = Alignment.Center) {
                                Image(painterResource(R.drawable.celta_hero), "Celta prata. Abrir informações do veículo",
                                    Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                            }
                            Column(Modifier.weight(0.9f).fillMaxWidth().clip(RoundedCornerShape(24.dp))
                                .background(Panel).padding(if (phone) 10.dp else 16.dp), verticalArrangement = Arrangement.Center) {
                                Text("Sua música", color = Color.White, fontSize = if (phone) 18.sp else 24.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(if (phone) 4.dp else 10.dp))
                                LocalMusicPanel(
                                    musicState = musicState,
                                    onToggleMusic = onToggleMusic,
                                    onPreviousTrack = onPreviousTrack,
                                    onNextTrack = onNextTrack,
                                    onRefreshMusic = onRefreshMusic,
                                    compact = true
                                )
                            }
                        }
                    } else Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(gap),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(0.9f).fillMaxHeight().clip(RoundedCornerShape(32.dp))
                            .background(Panel).clickable(onClick = onOpenTrip).padding(20.dp),
                            verticalArrangement = Arrangement.Center) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(telemetry.speed?.toInt()?.toString() ?: "—", color = Color.White,
                                    fontSize = if (compact) 72.sp else 104.sp, fontWeight = FontWeight.Bold,
                                    maxLines = 1, modifier = Modifier.weight(1f, false))
                                Text("km/h", color = Muted, fontSize = 20.sp, modifier = Modifier.padding(bottom = 16.dp))
                            }
                            Text(telemetry.rpm?.let { "${it.toInt()} rpm" } ?: "— rpm",
                                color = Muted, fontSize = if (compact) 22.sp else 28.sp)
                        }
                        Box(Modifier.weight(1.38f).fillMaxHeight().clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = !safeDriving) { if (safeDriving) onBlockedAction() else onSelectTab(AppScreenTab.GARAGE_3D) }, contentAlignment = Alignment.Center) {
                            Image(painterResource(R.drawable.celta_hero), "Celta prata. Abrir informações do veículo",
                                Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        }
                        Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(32.dp))
                            .background(Panel).padding(if (compact) 16.dp else 24.dp),
                            verticalArrangement = Arrangement.Center) {
                            Text("Sua música", color = Color.White, fontSize = if (compact) 26.sp else 34.sp,
                                fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(20.dp))
                            LocalMusicPanel(
                                musicState = musicState,
                                onToggleMusic = onToggleMusic,
                                onPreviousTrack = onPreviousTrack,
                                onNextTrack = onNextTrack,
                                onRefreshMusic = onRefreshMusic,
                                compact = compact
                            )
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        TextButton(onClick = { onSelectTab(AppScreenTab.CLUSTER) }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Início · ${activeTab.label}", color = Mint)
                        }
                        Box(Modifier.weight(1f)) { secondaryScreen() }
                    }
                }
            }
            if (narrow) Column(Modifier.fillMaxWidth().height(if (phone) 112.dp else 156.dp), verticalArrangement = Arrangement.spacedBy(if (phone) 6.dp else 10.dp)) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmartTile("Waze", Icons.Rounded.Navigation, Color(0xFF00A8CE), Modifier.weight(1f), small = phone) { openPackage(context, "com.waze") }
                    SmartTile("Música", Icons.Rounded.MusicNote, Color(0xFFA535C1), Modifier.weight(1f), small = phone, onClick = onToggleMusic)
                    SmartTile("Rádio", Icons.Rounded.Radio, Color(0xFFE87B17), Modifier.weight(1f), small = phone) { openPackage(context, "com.nwd.radio") }
                }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmartTile("Telefone", Icons.Rounded.Phone, Color(0xFF16AB59), Modifier.weight(1f), small = phone) { openPackage(context, "com.nwd.android.phone") }
                    SmartTile("Apps", Icons.Rounded.GridView, Color(0xFF246BE0), Modifier.weight(1f), small = phone, onClick = { if (safeDriving) onBlockedAction() else showApps = true }, enabled = !safeDriving)
                    SmartTile("Jarvis", Icons.Rounded.GraphicEq, Color(0xFF7047D4), Modifier.weight(1f), small = phone, onClick = onOpenVoice, enabled = !safeDriving)
                }
            } else Row(Modifier.fillMaxWidth().height(if (compact) 100.dp else 148.dp),
                horizontalArrangement = Arrangement.spacedBy(gap)) {
                SmartTile("Waze", Icons.Rounded.Navigation, Color(0xFF00A8CE), Modifier.weight(1f)) { openPackage(context, "com.waze") }
                SmartTile("Música", Icons.Rounded.MusicNote, Color(0xFFA535C1), Modifier.weight(1f), onClick = onToggleMusic)
                SmartTile("Rádio", Icons.Rounded.Radio, Color(0xFFE87B17), Modifier.weight(1f)) { openPackage(context, "com.nwd.radio") }
                SmartTile("Telefone", Icons.Rounded.Phone, Color(0xFF16AB59), Modifier.weight(1f)) { openPackage(context, "com.nwd.android.phone") }
                SmartTile("Apps", Icons.Rounded.GridView, Color(0xFF246BE0), Modifier.weight(1f), onClick = { if (safeDriving) onBlockedAction() else showApps = true }, enabled = !safeDriving)
                SmartTile("Jarvis", Icons.Rounded.GraphicEq, Color(0xFF7047D4), Modifier.weight(1f), onClick = onOpenVoice, enabled = !safeDriving)
            }
        }
        overlay()
    }
}

@Composable
private fun SensorChip(icon: ImageVector, value: String, color: Color, compact: Boolean) {
    Row(Modifier.background(Panel, RoundedCornerShape(32.dp)).padding(horizontal = if (compact) 12.dp else 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, Modifier.size(if (compact) 24.dp else 32.dp), tint = color)
        Text(value, color = Color.White, fontSize = if (compact) 19.sp else 26.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SmartTile(label: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier, enabled: Boolean = true, small: Boolean = false, onClick: () -> Unit) {
    Surface(onClick = onClick, enabled = enabled, modifier = modifier.fillMaxHeight(), color = if (enabled) color else color.copy(alpha = 0.28f),
        shape = RoundedCornerShape(if (small) 16.dp else 28.dp), contentColor = Color.White) {
        Column(Modifier.padding(if (small) 4.dp else 8.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            Icon(icon, null, Modifier.size(if (small) 28.dp else 42.dp))
            Spacer(Modifier.height(if (small) 3.dp else 8.dp))
            Text(label, fontSize = if (small) 13.sp else 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Immutable
private data class InstalledApp(val packageName: String, val label: String, val icon: androidx.compose.ui.graphics.ImageBitmap)

@Composable
private fun AppLibrary(onDismiss: () -> Unit, onSelectTab: (AppScreenTab) -> Unit,
    onOpenTrip: () -> Unit, onOpenMaintenance: () -> Unit, onToggleMode: () -> Unit, demo: Boolean) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val pm = context.packageManager
                pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                    .distinctBy { it.activityInfo.packageName }
                    .filter { it.activityInfo.packageName != context.packageName }
                    .mapNotNull { info -> runCatching {
                        InstalledApp(info.activityInfo.packageName, info.loadLabel(pm).toString(),
                            info.loadIcon(pm).toBitmap(64, 64).asImageBitmap())
                    }.getOrNull() }.sortedBy { it.label.lowercase(Locale.getDefault()) }
            }
        }
        apps = result.getOrDefault(emptyList())
        failed = result.isFailure
        loading = false
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.94f), color = Graphite, shape = RoundedCornerShape(28.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Seus apps e seu Celta", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Fechar", color = Mint, fontSize = 18.sp) }
                }
                LazyVerticalGrid(columns = GridCells.Adaptive(140.dp), modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { LibraryAction("Início", Icons.Rounded.Home) { onSelectTab(AppScreenTab.CLUSTER) } }
                    item { LibraryAction("Veículo", Icons.Rounded.DirectionsCar) { onSelectTab(AppScreenTab.GARAGE_3D) } }
                    item { LibraryAction("Diagnóstico", Icons.Rounded.Build) { onSelectTab(AppScreenTab.DIAGNOSTICS) } }
                    item { LibraryAction("Viagem", Icons.Rounded.Route, onOpenTrip) }
                    item { LibraryAction("Manutenção", Icons.Rounded.Handyman, onOpenMaintenance) }
                    item { LibraryAction(if (demo) "Usar USB real" else "Usar demonstração", Icons.Rounded.Usb, onToggleMode) }
                    items(apps, key = { it.packageName }) { app ->
                        Surface(onClick = { openPackage(context, app.packageName) }, color = Panel, shape = RoundedCornerShape(20.dp)) {
                            Column(Modifier.height(114.dp).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center) {
                                Image(app.icon, null, Modifier.size(44.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(app.label, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 16.sp)
                            }
                        }
                    }
                }
                if (loading || failed || apps.isEmpty()) Text(
                    if (loading) "Buscando aplicativos…" else if (failed) "Não foi possível consultar os aplicativos." else "Nenhum outro aplicativo disponível.",
                    color = Muted)
            }
        }
    }
}

@Composable
private fun LibraryAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Panel, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.height(114.dp).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            Icon(icon, null, Modifier.size(34.dp), tint = Mint)
            Spacer(Modifier.height(8.dp))
            Text(label, color = Color.White, fontSize = 16.sp, maxLines = 2)
        }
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
