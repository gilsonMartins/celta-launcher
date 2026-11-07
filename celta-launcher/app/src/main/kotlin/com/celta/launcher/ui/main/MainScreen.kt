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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
            if (event == Lifecycle.Event.ON_RESUME &&
                viewModel.voiceState.value == VoiceAssistantState.PERMISSION_REQUIRED) {
                viewModel.voiceManager.start()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val sourceMode by viewModel.sourceMode.collectAsStateWithLifecycle()
    val tripData by viewModel.tripData.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val car3DConfig by viewModel.car3DConfig.collectAsStateWithLifecycle()

    val showDtc by viewModel.showDtcDialog.collectAsStateWithLifecycle()
    val showTrip by viewModel.showTripDialog.collectAsStateWithLifecycle()
    val showMaintenance by viewModel.showMaintenanceDialog.collectAsStateWithLifecycle()
    val showVoice by viewModel.showVoiceDialog.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val lastVoiceText by viewModel.lastVoiceText.collectAsStateWithLifecycle()
    val lastAssistantResponse by viewModel.lastAssistantResponse.collectAsStateWithLifecycle()
    val showVoiceVisualFeedback by viewModel.showVoiceVisualFeedback.collectAsStateWithLifecycle()
    val headlightsOn by viewModel.headlightsOn.collectAsStateWithLifecycle()
    val hazardOn by viewModel.hazardOn.collectAsStateWithLifecycle()
    val turntableOn by viewModel.turntableOn.collectAsStateWithLifecycle()
    val activeFaults by viewModel.activeFaults.collectAsStateWithLifecycle()
    val maintenanceItems by viewModel.maintenanceItems.collectAsStateWithLifecycle()

    // 1. Diálogos Interativos (Modais)
    if (showDtc) {
        DtcScannerDialog(
            faults = activeFaults,
            onClearFaults = { viewModel.clearFaults() },
            onDismiss = { viewModel.closeDtcDialog() }
        )
    }

    if (showTrip) {
        TripEconomyDialog(
            tripData = tripData,
            fuelPrice = viewModel.maintenanceManager.fuelPricePerLiter,
            onResetTrip = { viewModel.resetTrip() },
            onDismiss = { viewModel.closeTripDialog() }
        )
    }

    if (showMaintenance) {
        MaintenanceDialog(
            odometerKm = viewModel.maintenanceManager.currentOdometerKm,
            items = maintenanceItems,
            parkedLocation = viewModel.maintenanceManager.lastParkedLocation,
            onResetItem = { viewModel.resetMaintenanceItem(it) },
            onDismiss = { viewModel.closeMaintenanceDialog() }
        )
    }

    if (showVoice) {
        JarvisVoiceDialog(
            voiceState = voiceState,
            lastHeardText = lastVoiceText,
            onSendCommand = { viewModel.testVoiceCommand(it) },
            onDismiss = { viewModel.closeVoiceDialog() }
        )
    }

    SmartLauncherShell(
        telemetry = telemetry,
        sourceMode = sourceMode,
        activeTab = activeTab,
        onSelectTab = { viewModel.selectTab(it) },
        onToggleMode = { viewModel.toggleSourceMode() },
        onOpenVoice = { viewModel.openVoiceAssistant() },
        onOpenTrip = { viewModel.openTripDialog() },
        onOpenMaintenance = { viewModel.openMaintenanceDialog() },
        musicPlayer = viewModel.musicPlayer,
        modifier = modifier,
        overlay = {
            JarvisVoiceActiveHud(
                visible = showVoiceVisualFeedback,
                voiceState = voiceState,
                lastHeardText = lastVoiceText,
                lastAssistantResponse = lastAssistantResponse,
                onSendCommand = { viewModel.testVoiceCommand(it) },
                onDismiss = { viewModel.dismissVoiceVisualFeedback() },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 110.dp)
            )
        }
    ) {
        when (activeTab) {
            AppScreenTab.GARAGE_3D -> VehicleInfoScreen(telemetry)
            AppScreenTab.DIAGNOSTICS -> DiagnosticsFuelScreen(
                telemetry = telemetry, tripData = tripData,
                activeFaultCount = activeFaults.size,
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
    if (telemetry.isReverse) {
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

