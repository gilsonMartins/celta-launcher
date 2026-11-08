package com.celta.launcher.domain

import com.celta.launcher.domain.usecase.SimulateTelemetryFaultUseCase
import com.celta.launcher.domain.usecase.SimulatedFault
import org.junit.Assert.assertEquals
import org.junit.Test

class TelemetrySimulationUseCaseTest {
    @Test
    fun `encaminha todos os cenarios de bancada ao simulador`() {
        val simulator = RecordingSimulator()
        val useCase = SimulateTelemetryFaultUseCase(simulator)

        SimulatedFault.values().forEach(useCase::invoke)

        assertEquals(
            listOf("overheat", "bad_fuel", "reverse", "stale", "no_response"),
            simulator.events
        )
    }

    private class RecordingSimulator : TelemetrySimulator {
        val events = mutableListOf<String>()

        override fun toggleTestReverse() { events += "reverse" }
        override fun triggerTestOverheat() { events += "overheat" }
        override fun triggerTestBadFuel() { events += "bad_fuel" }
        override fun triggerTestStaleReading() { events += "stale" }
        override fun triggerTestNoResponse() { events += "no_response" }
    }
}
