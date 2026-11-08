package com.celta.launcher.data

/**
 * Modelos imutáveis (Kotlin puro) compartilhados entre `:core:domain`, `:core:data` e `:app`.
 * Estabilidade para o compilador Compose configurada via `compose_stability.conf`.
 */
data class MaintenanceItem(
    val id: String,
    val name: String,
    val intervalKm: Int,
    val lastKm: Int,
    val currentKm: Int,
    val iconEmoji: String,
    val warningDistanceKm: Int = 1000
) {
    val nextKm: Int get() = lastKm + intervalKm
    val remainingKm: Int get() = nextKm - currentKm
    val progress: Float get() = ((currentKm - lastKm).toFloat() / intervalKm).coerceIn(0f, 1f)
    val isDueSoon: Boolean get() = remainingKm <= warningDistanceKm && remainingKm > 0
    val isOverdue: Boolean get() = remainingKm <= 0
}

data class ParkedLocation(
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long,
    val addressHint: String = "Último local de ignição desligada"
)

data class TripData(
    val distanceKm: Float = 0f,
    val fuelConsumedLiters: Float = 0f,
    val costReais: Float = 0f,
    val averageConsumptionKmPerL: Float = 0f,
    val averageSpeedKmH: Float = 0f,
    val ecoScore: Int = 92,
    val tripDurationSeconds: Long = 0L
)
