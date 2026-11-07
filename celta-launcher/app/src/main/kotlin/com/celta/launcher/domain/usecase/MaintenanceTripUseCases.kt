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
