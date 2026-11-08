package com.celta.launcher.domain

import com.celta.launcher.model.VehicleTelemetry

/** Regras puras para limitar distrações enquanto o veículo está em movimento. */
object SafeDrivingPolicy {
    const val ACTIVATION_SPEED_KMH = 10f
    const val FRESH_READING_MAX_AGE_MS = 2_000L

    fun isActive(telemetry: VehicleTelemetry, nowMs: Long = System.currentTimeMillis()): Boolean =
        telemetry.hasFreshReading(nowMs = nowMs, maxAgeMs = FRESH_READING_MAX_AGE_MS) &&
            (telemetry.speed ?: 0f) >= ACTIVATION_SPEED_KMH
}
