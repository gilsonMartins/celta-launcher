package com.celta.launcher.ui.main

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.celta.launcher.ui.components.JarvisVoiceActiveHud
import com.celta.launcher.domain.SafeDrivingPolicy
import com.celta.launcher.ui.dialogs.DtcScannerDialog
import com.celta.launcher.ui.dialogs.JarvisVoiceDialog
import com.celta.launcher.ui.dialogs.MaintenanceDialog
import com.celta.launcher.ui.dialogs.TripEconomyDialog
import org.koin.androidx.compose.koinViewModel
import android.widget.Toast
import android.content.ClipData
import android.content.ClipboardManager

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
    val safeDriving = SafeDrivingPolicy.isActive(uiState.telemetry)
    LaunchedEffect(safeDriving) {
        if (safeDriving) {
            viewModel.closeVoiceDialog()
            viewModel.dismissVoiceVisualFeedback()
        }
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
            rawHypothesis = uiState.lastVoiceHypothesis,
            diagnostic = uiState.voiceDiagnostic,
            commandHistory = uiState.voiceCommandHistory,
            onSendCommand = { viewModel.testVoiceCommand(it) },
            onDismiss = { viewModel.closeVoiceDialog() }
        )
    }

    SmartLauncherShell(
        telemetry = uiState.telemetry,
        sourceMode = uiState.sourceMode,
        activeTab = uiState.activeTab,
        onSelectTab = { tab -> viewModel.selectTab(tab) },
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
                grammarEnabled = uiState.grammarEnabled,
                onSetGrammarEnabled = { viewModel.setVoiceGrammarEnabled(it) },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 176.dp)
            )
        }
    ) {
        when (uiState.activeTab) {
            AppScreenTab.GARAGE_3D -> VehicleHubScreen(
                telemetry = uiState.telemetry,
                config = uiState.car3DConfig,
                onUpdateConfig = { viewModel.updateCar3DConfig(it) },
                onSelectPreset = { viewModel.selectCarPreset(it) },
                onUpdateProfileNode = { index, x, y -> viewModel.updateProfileNode(index, x, y) }
            )
            AppScreenTab.DIAGNOSTICS -> DiagnosticsFuelScreen(
                telemetry = uiState.telemetry, tripData = uiState.tripData,
                activeFaultCount = uiState.activeFaults.size,
                onOpenDtc = { viewModel.openDtcDialog() },
                onOpenTrip = { viewModel.openTripDialog() },
                onOpenMaintenance = { viewModel.openMaintenanceDialog() },
                onTriggerOverheat = { viewModel.triggerTestOverheat() },
                onTriggerBadFuel = { viewModel.triggerTestBadFuel() },
                onTriggerStaleReading = { viewModel.triggerTestStaleReading() },
                onTriggerNoResponse = { viewModel.triggerTestNoResponse() },
                onExportDiagnostics = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Celta diagnostics", viewModel.createDiagnosticsSnapshot()))
                    Toast.makeText(context, "Snapshot copiado para a área de transferência", Toast.LENGTH_SHORT).show()
                },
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
