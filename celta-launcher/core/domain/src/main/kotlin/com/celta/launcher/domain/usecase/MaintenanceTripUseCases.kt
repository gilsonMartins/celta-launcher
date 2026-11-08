package com.celta.launcher.domain.usecase

import com.celta.launcher.data.MaintenanceItem
import com.celta.launcher.domain.MaintenanceRepository
import com.celta.launcher.domain.TripCalculator

class GetMaintenanceItemsUseCase(private val repository: MaintenanceRepository) {
    operator fun invoke(): List<MaintenanceItem> = repository.getMaintenanceItems()
}

class ResetMaintenanceItemUseCase(private val repository: MaintenanceRepository) {
    suspend operator fun invoke(id: String): List<MaintenanceItem> {
        repository.resetMaintenanceAsync(id)
        return repository.getMaintenanceItems()
    }
}

class ResetTripUseCase(private val tripCalculator: TripCalculator) {
    operator fun invoke() = tripCalculator.resetTrip()
}

class UpdateFuelPriceUseCase(
    private val repository: MaintenanceRepository,
    private val tripCalculator: TripCalculator
) {
    suspend operator fun invoke(newPricePerLiter: Float): Float {
        val clamped = newPricePerLiter.coerceIn(1.0f, 25.0f)
        repository.updateFuelPriceAsync(clamped)
        tripCalculator.recalculateCost()
        return repository.fuelPricePerLiter
    }
}

class UpdateOdometerUseCase(private val repository: MaintenanceRepository) {
    suspend operator fun invoke(newOdometerKm: Int): List<MaintenanceItem> {
        val clamped = newOdometerKm.coerceIn(0, 999_999)
        repository.updateOdometerAsync(clamped)
        return repository.getMaintenanceItems()
    }
}
