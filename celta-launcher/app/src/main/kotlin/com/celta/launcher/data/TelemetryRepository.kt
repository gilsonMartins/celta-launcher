package com.celta.launcher.data

import com.celta.launcher.model.VehicleTelemetry
import kotlinx.coroutines.flow.StateFlow

enum class TelemetrySourceMode {
    MOCK_DEMO,
    USB_SERIAL
}

interface TelemetryRepository {
    val telemetry: StateFlow<VehicleTelemetry>
    val sourceMode: StateFlow<TelemetrySourceMode>
    fun setSourceMode(mode: TelemetrySourceMode)
    fun processJsonLine(json: String)
}
