package com.celta.launcher.data

import com.celta.launcher.model.VehicleTelemetry
import org.json.JSONObject

/**
 * Converte uma linha JSON do ESP32 em [VehicleTelemetry].
 * Operação de CPU: deve ser executada em Dispatchers.Default (Regra 02, Art. I.1).
 */
class TelemetryJsonParser(private val clock: () -> Long = System::currentTimeMillis) {

    /** @return a leitura ou `null` se a linha estiver truncada/inválida. */
    fun parse(line: String): VehicleTelemetry? {
        val trimmed = line.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return null
        return try {
            val obj = JSONObject(trimmed)
            fun reading(key: String): Float? {
                if (!obj.has(key) || obj.isNull(key)) return null
                return obj.optDouble(key, Double.NaN).takeIf { it.isFinite() }?.toFloat()
            }
            VehicleTelemetry(
                status = obj.optString("status", "ok").trim().ifEmpty { "ok" },
                rpm = reading("rpm"), speed = reading("speed"), coolant = reading("coolant"),
                tps = reading("tps"), timing = reading("timing"), iat = reading("iat"),
                volt = reading("volt"), stft = reading("stft"), ltft = reading("ltft"), afr = reading("afr"),
                ts = clock(),
                gear = if (obj.has("gear") && !obj.isNull("gear")) obj.get("gear").toString() else null
            )
        } catch (e: Exception) {
            null
        }
    }
}
