package com.celta.launcher.ui.main

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.celta.launcher.ui.components.JarvisVoiceActiveHud
import com.celta.launcher.ui.dialogs.DtcScannerDialog
import com.celta.launcher.ui.dialogs.JarvisVoiceDialog
import com.celta.launcher.ui.dialogs.MaintenanceDialog
import com.celta.launcher.ui.dialogs.TripEconomyDialog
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
            onDismiss = { viewModel.closeTripDialog() },
            onAdjustFuelPrice = { viewModel.adjustFuelPrice(it) }
        )
    }

    if (uiState.showMaintenanceDialog) {
        MaintenanceDialog(
            odometerKm = uiState.odometerKm,
            items = uiState.maintenanceItems,
            parkedLocation = uiState.parkedLocation,
            onResetItem = { viewModel.resetMaintenanceItem(it) },
            onDismiss = { viewModel.closeMaintenanceDialog() },
            onAdjustOdometer = { viewModel.adjustOdometer(it) }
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
        onSelectTab = { viewModel.selectTab(it) },
        onToggleMode = { viewModel.toggleSourceMode() },
        onOpenVoice = { viewModel.openVoiceAssistant() },
        onOpenTrip = { viewModel.openTripDialog() },
        onOpenMaintenance = { viewModel.openMaintenanceDialog() },
        musicState = musicUiState,
        onToggleMusic = { viewModel.toggleMusic() },
        onPreviousTrack = { viewModel.previousTrack() },
        onNextTrack = { viewModel.nextTrack() },
        onRefreshMusic = { viewModel.refreshMusic() },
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
