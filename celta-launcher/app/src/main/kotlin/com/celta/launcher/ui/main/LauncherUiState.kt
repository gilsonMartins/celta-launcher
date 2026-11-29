package com.celta.launcher.ui.main

import androidx.compose.runtime.Immutable
import com.celta.launcher.audio.LocalTrack
import com.celta.launcher.audio.VoiceAssistantState
import com.celta.launcher.data.MaintenanceItem
import com.celta.launcher.data.ParkedLocation
import com.celta.launcher.data.TripData
import com.celta.launcher.domain.TelemetryConnectionState
import com.celta.launcher.domain.TelemetrySourceMode
import com.celta.launcher.model.Car3DConfiguration
import com.celta.launcher.model.DtcDatabase
import com.celta.launcher.model.DtcFault
import com.celta.launcher.model.VehicleTelemetry

@Immutable
data class MusicUiState(
    val tracks: List<LocalTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val bluetoothOutput: Boolean = false,
    val bluetoothConnected: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val canControl: Boolean = false,
    val feedback: String = ""
)

@Immutable
data class LauncherUiState(
    val telemetry: VehicleTelemetry = VehicleTelemetry(),
    val sourceMode: TelemetrySourceMode = TelemetrySourceMode.USB_SERIAL,
    val connectionState: TelemetryConnectionState = TelemetryConnectionState.WAITING_SCANNER,
    val tripData: TripData = TripData(),
    val activeTab: AppScreenTab = AppScreenTab.CLUSTER,
    val car3DConfig: Car3DConfiguration = Car3DConfiguration(),
    val activeFaults: List<DtcFault> = emptyList(),
    val maintenanceItems: List<MaintenanceItem> = emptyList(),
    val odometerKm: Int = 142500,
    val fuelPricePerLiter: Float = 5.89f,
    val parkedLocation: ParkedLocation? = null,
    val showDtcDialog: Boolean = false,
    val showTripDialog: Boolean = false,
    val showMaintenanceDialog: Boolean = false,
    val showVoiceDialog: Boolean = false,
    val voiceState: VoiceAssistantState = VoiceAssistantState.UNINITIALIZED,
    val lastVoiceText: String = "",
    val lastVoiceHypothesis: String = "",
    val voiceDiagnostic: String = "idle",
    val voiceCommandHistory: List<String> = emptyList(),
    val lastAssistantResponse: String = "",
    val showVoiceVisualFeedback: Boolean = false,
    val headlightsOn: Boolean = true,
    val hazardOn: Boolean = false,
    val turntableOn: Boolean = true,
    val microphonePreference: Int = 0,
    val grammarEnabled: Boolean = true
)
