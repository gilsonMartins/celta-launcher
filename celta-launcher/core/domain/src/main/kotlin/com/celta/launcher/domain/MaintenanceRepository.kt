package com.celta.launcher.domain

import com.celta.launcher.data.MaintenanceItem
import com.celta.launcher.data.ParkedLocation
import com.celta.launcher.data.TripData
import com.celta.launcher.model.VehicleTelemetry
import kotlinx.coroutines.flow.StateFlow

/**
 * Contratos de domínio (Kotlin puro) para manutenção preventiva e computador de bordo.
 */
interface MaintenanceRepository {
    var currentOdometerKm: Int
    var fuelPricePerLiter: Float
    val lastParkedLocation: ParkedLocation?

    fun getMaintenanceItems(): List<MaintenanceItem>
    suspend fun resetMaintenanceAsync(id: String)
    suspend fun saveParkedLocationAsync(location: ParkedLocation?)
    fun resetMaintenance(id: String)

    suspend fun updateFuelPriceAsync(pricePerLiter: Float) {
        fuelPricePerLiter = pricePerLiter
    }

    suspend fun updateOdometerAsync(odometerKm: Int) {
        currentOdometerKm = odometerKm
    }

    fun loadSavedTripData(): TripData? = null

    suspend fun saveTripDataAsync(tripData: TripData) {}
}

interface TripCalculator {
    val tripData: StateFlow<TripData>
    fun updateTelemetry(telemetry: VehicleTelemetry)
    fun resetTrip()
    fun recalculateCost() {}
}
