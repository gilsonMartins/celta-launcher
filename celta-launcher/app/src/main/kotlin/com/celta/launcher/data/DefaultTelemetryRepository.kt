package com.celta.launcher.data

import com.celta.launcher.model.VehicleTelemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import android.util.Log
import kotlin.math.sin

class DefaultTelemetryRepository(
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default)
) : TelemetryRepository {

    private val _telemetry = MutableStateFlow(VehicleTelemetry(status = "demo"))
    override val telemetry: StateFlow<VehicleTelemetry> = _telemetry.asStateFlow()

    private val _sourceMode = MutableStateFlow(TelemetrySourceMode.MOCK_DEMO)
    override val sourceMode: StateFlow<TelemetrySourceMode> = _sourceMode.asStateFlow()
    private val _connectionState = MutableStateFlow(TelemetryConnectionState.DEMO)
    override val connectionState: StateFlow<TelemetryConnectionState> = _connectionState.asStateFlow()
    override fun setConnectionState(state: TelemetryConnectionState) { _connectionState.value = state }

    private var mockJob: Job? = null
    private var simulatedTestMode: String? = null // "overheat" ou "bad_fuel"

    init {
        startMockSimulation()
    }

    override fun setSourceMode(mode: TelemetrySourceMode) {
        _sourceMode.value = mode
        if (mode == TelemetrySourceMode.MOCK_DEMO) {
            _connectionState.value = TelemetryConnectionState.DEMO
            startMockSimulation()
        } else {
            mockJob?.cancel()
            mockJob = null
            _telemetry.value = VehicleTelemetry(status = "waiting_usb")
            _connectionState.value = TelemetryConnectionState.WAITING_SCANNER
        }
    }

    @Volatile
    private var simulatedReverse = false

    fun toggleTestReverse() {
        simulatedReverse = !simulatedReverse
    }

    fun triggerTestOverheat() {
        simulatedTestMode = if (simulatedTestMode == "overheat") null else "overheat"
    }

    fun triggerTestBadFuel() {
        simulatedTestMode = if (simulatedTestMode == "bad_fuel") null else "bad_fuel"
    }

    override fun processJsonLine(json: String) {
        val trimmed = json.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return

        try {
            val obj = JSONObject(trimmed)
            val parsedStatus = obj.optString("status", "ok").trim().ifEmpty { "ok" }
            val parsedTimestamp = System.currentTimeMillis()
            fun reading(key: String): Float? {
                if (!obj.has(key) || obj.isNull(key)) return null
                return obj.optDouble(key, Double.NaN).takeIf { it.isFinite() }?.toFloat()
            }
            val parsed = VehicleTelemetry(
                status = parsedStatus,
                rpm = reading("rpm"), speed = reading("speed"), coolant = reading("coolant"),
                tps = reading("tps"), timing = reading("timing"), iat = reading("iat"),
                volt = reading("volt"), stft = reading("stft"), ltft = reading("ltft"), afr = reading("afr"),
                ts = parsedTimestamp,
                gear = if (obj.has("gear") && !obj.isNull("gear")) obj.get("gear").toString() else null
            )
            _telemetry.value = parsed
        } catch (e: Exception) {
            Log.w("TelemetryRepository", "Leitura JSON inválida", e)
        }
    }

    private fun startMockSimulation() {
        mockJob?.cancel()
        mockJob = scope.launch {
            var step = 0f
            while (isActive) {
                step += 0.05f
                val cycle = (sin(step.toDouble()).toFloat() + 1f) / 2f // 0.0 .. 1.0

                val simulatedRpm = 900f + (cycle * 4200f)
                val simulatedSpeed = cycle * 95f
                val simulatedTps = cycle * 65f
                val simulatedVolt = 14.2f + (sin((step * 2).toDouble()).toFloat() * 0.15f)

                // Simulação normal vs Teste de Superaquecimento vs Teste de Gasolina Adulterada
                val simulatedCoolant = when (simulatedTestMode) {
                    "overheat" -> 96.5f + (cycle * 2.5f) // Sobe para 96.5°C a 99°C (Dispara alerta falado!)
                    else -> 88f + (cycle * 3f)          // Normal: 88°C a 91°C
                }

                val simulatedLtft = when (simulatedTestMode) {
                    "bad_fuel" -> 21.4f                  // Alerta: Gasolina adulterada (+21%)
                    else -> 2.4f + (cycle * 1.5f)       // Normal: +2.4% a +3.9%
                }

                _telemetry.value = VehicleTelemetry(
                    status = "demo",
                    rpm = simulatedRpm,
                    speed = simulatedSpeed,
                    coolant = simulatedCoolant,
                    tps = simulatedTps,
                    timing = 15f + (cycle * 12f),
                    iat = 32f,
                    volt = simulatedVolt,
                    stft = 1.1f + (cycle * 1.2f),
                    ltft = simulatedLtft,
                    afr = if (simulatedTestMode == "bad_fuel") 10.4f else 13.1f,
                    ts = System.currentTimeMillis(),
                    gear = if (simulatedReverse) "R" else null
                )

                delay(80)
            }
        }
    }
}
