package com.celta.launcher.domain

import com.celta.launcher.model.Car3DConfiguration
import com.celta.launcher.model.VehicleTelemetry
import kotlinx.coroutines.flow.StateFlow

/** Camada Domain (Kotlin puro): contratos consumidos por Use Cases e Presentation. */

enum class TelemetrySourceMode { MOCK_DEMO, USB_SERIAL }

enum class TelemetryConnectionState { DEMO, USB_CONNECTED, WAITING_SCANNER, ERROR }

interface TelemetryRepository {
    val telemetry: StateFlow<VehicleTelemetry>
    val sourceMode: StateFlow<TelemetrySourceMode>
    val connectionState: StateFlow<TelemetryConnectionState>
    fun setSourceMode(mode: TelemetrySourceMode)
}

/** Cenários de teste do modo demonstração (ISP: separado do repositório principal). */
interface TelemetrySimulator {
    fun toggleTestReverse()
    fun triggerTestOverheat()
    fun triggerTestBadFuel()
    fun triggerTestStaleReading()
    fun triggerTestNoResponse()
}

/** Persistência das preferências do launcher. Escritas são `suspend` (executadas em IO). */
interface SettingsRepository {
    fun loadActiveTabName(): String?
    fun loadSourceModeName(): String?
    fun loadCar3DConfig(): Car3DConfiguration
    suspend fun saveActiveTabName(name: String)
    suspend fun saveSourceModeName(name: String)
    suspend fun saveCar3DConfig(config: Car3DConfiguration)
}
