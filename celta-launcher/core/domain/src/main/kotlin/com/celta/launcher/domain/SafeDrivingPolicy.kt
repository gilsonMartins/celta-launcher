package com.celta.launcher.domain

import com.celta.launcher.model.VehicleTelemetry

/**
 * Política de acesso do launcher.
 *
 * A navegação não é limitada pela velocidade do veículo. A telemetria segue
 * disponível para os recursos que a utilizam, mas não fecha nem impede o
 * acesso às telas e aos comandos do launcher.
 */
object SafeDrivingPolicy {
    const val ACTIVATION_SPEED_KMH = 10f
    const val FRESH_READING_MAX_AGE_MS = 2_000L

    fun isActive(telemetry: VehicleTelemetry, nowMs: Long = System.currentTimeMillis()): Boolean = false
}
