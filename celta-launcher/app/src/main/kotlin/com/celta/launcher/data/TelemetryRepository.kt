package com.celta.launcher.data

import com.celta.launcher.model.VehicleTelemetry
import kotlinx.coroutines.flow.StateFlow

enum class TelemetrySourceMode {
    MOCK_DEMO,
    USB_SERIAL
}

enum class TelemetryConnectionState { DEMO, USB_CONNECTED, WAITING_SCANNER, ERROR }

interface TelemetryRepository {
    val telemetry: StateFlow<VehicleTelemetry>
    val sourceMode: StateFlow<TelemetrySourceMode>
    val connectionState: StateFlow<TelemetryConnectionState>
    fun setConnectionState(state: TelemetryConnectionState)
    fun setSourceMode(mode: TelemetrySourceMode)
    fun processJsonLine(json: String)
}
