package com.celta.launcher.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.celta.launcher.model.FuelQualityStatus
import com.celta.launcher.ui.components.CeltaFront2DView
import com.celta.launcher.ui.components.DynamicVehicle3DView
import com.celta.launcher.ui.components.JarvisVoiceActiveHud
import com.celta.launcher.ui.components.LauncherDock
import com.celta.launcher.ui.components.SpeedometerCard
import com.celta.launcher.ui.components.TachometerGauge
import com.celta.launcher.ui.components.TelemetryMetricsCard
import com.celta.launcher.ui.dialogs.DtcScannerDialog
import com.celta.launcher.ui.dialogs.JarvisVoiceDialog
import com.celta.launcher.ui.dialogs.MaintenanceDialog
import com.celta.launcher.ui.dialogs.TripEconomyDialog
import com.celta.launcher.audio.VoiceAssistantState
import org.koin.androidx.compose.koinViewModel
import android.widget.Toast

/** Estado de UI imutável do diálogo de manutenção (Regra 03, Art. I.1). */
@Immutable
data class MaintenanceSummaryUiState(
    val odometerKm: Int,
    val fuelPricePerLiter: Float,
    val parkedLocation: com.celta.launcher.data.ParkedLocation?
)

@Composable
fun MainScreen(
    onItemClick: ((NavKey) -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: MainScreenViewModel = koinViewModel()
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.startVoiceAfterFirstFrame()
                viewModel.retryVoiceIfPermissionRequired()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val musicUiState by viewModel.musicUiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val safeDriving = uiState.telemetry.hasFreshReading() && (uiState.telemetry.speed ?: 0f) >= 10f
    LaunchedEffect(safeDriving) {
        if (safeDriving && uiState.activeTab != AppScreenTab.CLUSTER) viewModel.selectTab(AppScreenTab.CLUSTER)
    }

    // 1. Diálogos Interativos (Modais)
    if (uiState.showDtcDialog) {
        DtcScannerDialog(
            faults = uiState.activeFaults,
            onClearFaults = { viewModel.clearFaults() },
            onDismiss = { viewModel.closeDtcDialog() }
        )
    }

    if (uiState.showTripDialog) {
        TripEconomyDialog(
            tripData = uiState.tripData,
            fuelPrice = uiState.fuelPricePerLiter,
            onResetTrip = { viewModel.resetTrip() },
            onDismiss = { viewModel.closeTripDialog() }
        )
    }

    if (uiState.showMaintenanceDialog) {
        MaintenanceDialog(
            odometerKm = uiState.odometerKm,
            items = uiState.maintenanceItems,
            parkedLocation = uiState.parkedLocation,
            onResetItem = { viewModel.resetMaintenanceItem(it) },
            onDismiss = { viewModel.closeMaintenanceDialog() }
        )
    }

    if (uiState.showVoiceDialog) {
        JarvisVoiceDialog(
            voiceState = uiState.voiceState,
            lastHeardText = uiState.lastVoiceText,
            onSendCommand = { viewModel.testVoiceCommand(it) },
            onDismiss = { viewModel.closeVoiceDialog() }
        )
    }

    SmartLauncherShell(
        telemetry = uiState.telemetry,
        sourceMode = uiState.sourceMode,
        activeTab = uiState.activeTab,
        onSelectTab = { tab ->
            if (safeDriving && tab != AppScreenTab.CLUSTER) {
                Toast.makeText(context, "Modo seguro: tela detalhada indisponível em movimento", Toast.LENGTH_SHORT).show()
            } else viewModel.selectTab(tab)
        },
        onToggleMode = { viewModel.toggleSourceMode() },
        onOpenVoice = {
            if (safeDriving) Toast.makeText(context, "Modo seguro: Jarvis visual indisponível em movimento", Toast.LENGTH_SHORT).show()
            else viewModel.openVoiceAssistant()
        },
        onOpenTrip = { viewModel.openTripDialog() },
        onOpenMaintenance = { viewModel.openMaintenanceDialog() },
        musicState = musicUiState,
        onToggleMusic = { viewModel.toggleMusic() },
        onPreviousTrack = { viewModel.previousTrack() },
        onNextTrack = { viewModel.nextTrack() },
        onRefreshMusic = { viewModel.refreshMusic() },
        onBlockedAction = { Toast.makeText(context, "Modo seguro: ação bloqueada em movimento", Toast.LENGTH_SHORT).show() },
        modifier = modifier,
        overlay = {
            JarvisVoiceActiveHud(
                visible = uiState.showVoiceVisualFeedback,
                voiceState = uiState.voiceState,
                lastHeardText = uiState.lastVoiceText,
                lastAssistantResponse = uiState.lastAssistantResponse,
                onSendCommand = { viewModel.testVoiceCommand(it) },
                onDismiss = { viewModel.dismissVoiceVisualFeedback() },
                microphonePreference = uiState.microphonePreference,
                onSelectMicrophone = { viewModel.selectMicrophone(it) },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 176.dp)
            )
        }
    ) {
        when (uiState.activeTab) {
            AppScreenTab.GARAGE_3D -> VehicleInfoScreen(uiState.telemetry)
            AppScreenTab.DIAGNOSTICS -> DiagnosticsFuelScreen(
                telemetry = uiState.telemetry, tripData = uiState.tripData,
                activeFaultCount = uiState.activeFaults.size,
                onOpenDtc = { viewModel.openDtcDialog() },
                onOpenTrip = { viewModel.openTripDialog() },
                onOpenMaintenance = { viewModel.openMaintenanceDialog() },
                onTriggerOverheat = { viewModel.triggerTestOverheat() },
                onTriggerBadFuel = { viewModel.triggerTestBadFuel() },
                onTestVoice = { viewModel.testVoiceAlert() }
            )
            AppScreenTab.CLUSTER -> Unit
        }
    }
    // 3. Câmera de ré em tela cheia (sobrepõe tudo enquanto a ré estiver engatada)
    if (uiState.telemetry.isReverse) {
        RearCameraScreen(modifier = Modifier.fillMaxSize())
    }
}

private fun calculateGear(speed: Float, rpm: Float): String {
    if (speed < 5f || rpm < 600f) return "N"
    val ratio = speed / (rpm / 1000f)
    return when {
        ratio in 5.0f..10.0f -> "1ª"
        ratio in 10.1f..17.0f -> "2ª"
        ratio in 17.1f..25.0f -> "3ª"
        ratio in 25.1f..35.0f -> "4ª"
        ratio > 35.0f -> "5ª"
        else -> "D"
    }
}

