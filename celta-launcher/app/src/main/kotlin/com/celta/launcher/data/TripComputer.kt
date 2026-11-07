package com.celta.launcher.data

import androidx.compose.runtime.Immutable
import com.celta.launcher.domain.MaintenanceRepository
import com.celta.launcher.domain.TripCalculator
import com.celta.launcher.model.VehicleTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class TripData(
    val distanceKm: Float = 0f,
    val fuelConsumedLiters: Float = 0f,
    val costReais: Float = 0f,
    val averageConsumptionKmPerL: Float = 0f,
    val averageSpeedKmH: Float = 0f,
    val ecoScore: Int = 92,
    val tripDurationSeconds: Long = 0L
)

class TripComputer(
    private val maintenanceManager: MaintenanceRepository,
    private val clock: () -> Long = System::currentTimeMillis
) : TripCalculator {
    private var lastUpdateTs = 0L
    private var totalSpeedSamples = 0
    private var accumulatedSpeed = 0f

    private val _tripData = MutableStateFlow(
        TripData(
            distanceKm = 14.8f,
            fuelConsumedLiters = 1.15f,
            costReais = 1.15f * maintenanceManager.fuelPricePerLiter,
            averageConsumptionKmPerL = 12.8f,
            averageSpeedKmH = 42.0f,
            ecoScore = 94,
            tripDurationSeconds = 1260L
        )
    )
    override val tripData: StateFlow<TripData> = _tripData.asStateFlow()

    override fun updateTelemetry(telemetry: VehicleTelemetry) {
        val now = clock()
        if (lastUpdateTs == 0L) {
            lastUpdateTs = now
            return
        }

        val deltaSec = (now - lastUpdateTs) / 1000f
        lastUpdateTs = now
        if (deltaSec <= 0f || deltaSec > 5f) return

        val speed = telemetry.speed ?: 0f
        val rpm = telemetry.rpm ?: 0f
        val tps = telemetry.tps ?: 0f

        if (speed > 1f) {
            val deltaKm = (speed * (deltaSec / 3600f))
            val current = _tripData.value

            val newDistance = current.distanceKm + deltaKm
            val instKmPerL = telemetry.estimatedConsumptionKmPerL
            val deltaLiters = if (instKmPerL > 0f) deltaKm / instKmPerL else 0f
            val newFuel = current.fuelConsumedLiters + deltaLiters
            val newCost = newFuel * maintenanceManager.fuelPricePerLiter
            val newAvgCons = if (newFuel > 0.05f) newDistance / newFuel else 12.5f

            accumulatedSpeed += speed
            totalSpeedSamples++
            val newAvgSpeed = accumulatedSpeed / totalSpeedSamples

            // Eco-Score: penaliza acelerações bruscas (TPS > 60%) e alto giro (> 4000 RPM)
            var scorePenalty = 0
            if (tps > 60f) scorePenalty += 2
            if (rpm > 4200f) scorePenalty += 2
            val newEcoScore = (current.ecoScore - (scorePenalty * 0.05f).toInt()).coerceIn(40, 100)

            _tripData.value = current.copy(
                distanceKm = newDistance,
                fuelConsumedLiters = newFuel,
                costReais = newCost,
                averageConsumptionKmPerL = newAvgCons,
                averageSpeedKmH = newAvgSpeed,
                ecoScore = newEcoScore,
                tripDurationSeconds = current.tripDurationSeconds + deltaSec.toLong()
            )
        }
    }

    override fun resetTrip() {
        accumulatedSpeed = 0f
        totalSpeedSamples = 0
        lastUpdateTs = clock()
        _tripData.value = TripData()
    }
}
