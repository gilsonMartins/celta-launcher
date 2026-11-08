package com.celta.launcher.domain

import com.celta.launcher.model.VehicleTelemetry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeDrivingPolicyTest {
    private val now = 100_000L

    @Test
    fun `ativa no limite com leitura recente`() {
        val telemetry = VehicleTelemetry(speed = 10f, ts = now)

        assertTrue(SafeDrivingPolicy.isActive(telemetry, nowMs = now))
    }

    @Test
    fun `permanece desligado abaixo do limite`() {
        val telemetry = VehicleTelemetry(speed = 9.9f, ts = now)

        assertFalse(SafeDrivingPolicy.isActive(telemetry, nowMs = now))
    }

    @Test
    fun `nao ativa com leitura ausente ou antiga`() {
        assertFalse(SafeDrivingPolicy.isActive(VehicleTelemetry(speed = 80f), nowMs = now))
        assertFalse(SafeDrivingPolicy.isActive(VehicleTelemetry(speed = 80f, ts = now - 2_001L), nowMs = now))
    }

    @Test
    fun `aceita velocidade nula como parada`() {
        val telemetry = VehicleTelemetry(speed = null, ts = now)

        assertFalse(SafeDrivingPolicy.isActive(telemetry, nowMs = now))
    }
}
