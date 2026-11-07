package com.celta.launcher.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import com.celta.launcher.domain.MaintenanceRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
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

@Immutable
data class ParkedLocation(
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long,
    val addressHint: String = "Último local de ignição desligada"
)

class MaintenanceManager(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : MaintenanceRepository {

    private val prefs: SharedPreferences = context.getSharedPreferences("celta_maintenance_prefs", Context.MODE_PRIVATE)

    override var currentOdometerKm: Int
        get() = prefs.getInt("pref_odometer_km", 142500)
        set(value) = prefs.edit().putInt("pref_odometer_km", value).apply()

    override var fuelPricePerLiter: Float
        get() = prefs.getFloat("pref_fuel_price", 5.89f)
        set(value) = prefs.edit().putFloat("pref_fuel_price", value).apply()

    override var lastParkedLocation: ParkedLocation?
        get() {
            val lat = prefs.getFloat("pref_park_lat", 0f).toDouble()
            val lng = prefs.getFloat("pref_park_lng", 0f).toDouble()
            val time = prefs.getLong("pref_park_time", 0L)
            return if (time > 0L) ParkedLocation(lat, lng, time) else null
        }
        set(value) {
            val edit = prefs.edit()
            if (value != null) {
                edit.putFloat("pref_park_lat", value.latitude.toFloat())
                edit.putFloat("pref_park_lng", value.longitude.toFloat())
                edit.putLong("pref_park_time", value.timestamp)
            } else {
                edit.remove("pref_park_lat").remove("pref_park_lng").remove("pref_park_time")
            }
            edit.apply()
        }

    override fun getMaintenanceItems(): List<MaintenanceItem> {
        val odo = currentOdometerKm
        val lastOleo = prefs.getInt("maint_oleo_last", 140000)
        val lastCorreia = prefs.getInt("maint_correia_last", 120000)
        val lastVelas = prefs.getInt("maint_velas_last", 135000)
        val lastFiltro = prefs.getInt("maint_filtro_last", 138000)

        return listOf(
            MaintenanceItem("oleo", "Óleo 5W30 + Filtro", 5000, lastOleo, odo, "🛢️", 500),
            MaintenanceItem("correia", "Correia Dentada + Tensor", 40000, lastCorreia, odo, "⚙️", 3000),
            MaintenanceItem("velas", "Velas + Cabos Ignição", 20000, lastVelas, odo, "⚡", 2000),
            MaintenanceItem("filtro", "Filtro de Combustível", 10000, lastFiltro, odo, "⛽", 1000)
        )
    }

    override fun resetMaintenance(id: String) {
        val odo = currentOdometerKm
        prefs.edit().putInt("maint_${id}_last", odo).apply()
    }

    override suspend fun resetMaintenanceAsync(id: String) = withContext(ioDispatcher) {
        resetMaintenance(id)
    }

    override suspend fun saveParkedLocationAsync(location: ParkedLocation?) = withContext(ioDispatcher) {
        lastParkedLocation = location
    }
}
