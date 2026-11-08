package com.celta.launcher.domain.usecase

import com.celta.launcher.domain.TelemetryRepository
import com.celta.launcher.domain.TelemetrySimulator
import com.celta.launcher.domain.TelemetrySourceMode
import com.celta.launcher.model.FuelQualityStatus
import com.celta.launcher.model.VehicleTelemetry
import kotlinx.coroutines.flow.StateFlow

class ObserveTelemetryUseCase(private val repository: TelemetryRepository) {
    operator fun invoke(): StateFlow<VehicleTelemetry> = repository.telemetry
}

/** Alterna entre simulação e USB-Serial e devolve o novo modo. */
class ToggleTelemetrySourceUseCase(private val repository: TelemetryRepository) {
    operator fun invoke(): TelemetrySourceMode {
        val next = if (repository.sourceMode.value == TelemetrySourceMode.MOCK_DEMO) {
            TelemetrySourceMode.USB_SERIAL
        } else {
            TelemetrySourceMode.MOCK_DEMO
        }
        repository.setSourceMode(next)
        return next
    }
}

enum class SimulatedFault { OVERHEAT, BAD_FUEL, REVERSE, STALE_READING, NO_RESPONSE }

class SimulateTelemetryFaultUseCase(private val simulator: TelemetrySimulator) {
    operator fun invoke(fault: SimulatedFault) = when (fault) {
        SimulatedFault.OVERHEAT -> simulator.triggerTestOverheat()
        SimulatedFault.BAD_FUEL -> simulator.triggerTestBadFuel()
        SimulatedFault.REVERSE -> simulator.toggleTestReverse()
        SimulatedFault.STALE_READING -> simulator.triggerTestStaleReading()
        SimulatedFault.NO_RESPONSE -> simulator.triggerTestNoResponse()
    }
}

/** Alertas de saúde do veículo derivados de uma leitura (regra de negócio pura). */
sealed interface TelemetryAlert {
    data object VehicleNoResponse : TelemetryAlert
    data object TelemetryStale : TelemetryAlert
    data class Coolant(val temperature: Float) : TelemetryAlert
    data class AdulteratedFuel(val ltft: Float) : TelemetryAlert
    data class AlternatorFailure(val voltage: Float) : TelemetryAlert
}

class EvaluateTelemetryAlertsUseCase(
    private val clock: () -> Long = System::currentTimeMillis
) {
    operator fun invoke(tel: VehicleTelemetry, mode: TelemetrySourceMode): List<TelemetryAlert> = buildList {
        if (mode == TelemetrySourceMode.USB_SERIAL) {
            if (tel.status in NO_RESPONSE_STATUS) {
                add(TelemetryAlert.VehicleNoResponse)
            } else if (tel.hasAnyReading && !tel.hasFreshReading(nowMs = clock(), maxAgeMs = STALE_MS)) {
                add(TelemetryAlert.TelemetryStale)
            }
        }
        tel.coolant?.let { add(TelemetryAlert.Coolant(it)) }
        if (tel.fuelQuality == FuelQualityStatus.ADULTERATED) add(TelemetryAlert.AdulteratedFuel(tel.displayLtft))
        val volt = tel.volt ?: 12f
        if (tel.isEngineRunning && volt < ALTERNATOR_MIN_V) add(TelemetryAlert.AlternatorFailure(volt))
    }

    private companion object {
        val NO_RESPONSE_STATUS = setOf("no_data", "no_response", "timeout")
        const val STALE_MS = 10_000L
        const val ALTERNATOR_MIN_V = 11.8f
    }
}
