package com.celta.launcher.data

import com.celta.launcher.domain.TelemetryConnectionState
import com.celta.launcher.domain.TelemetryRepository
import com.celta.launcher.domain.TelemetrySimulator
import com.celta.launcher.domain.TelemetrySourceMode
import com.celta.launcher.model.VehicleTelemetry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * Repositório de telemetria. Escopo e dispatcher são injetados (Regra 02, Art. I.3).
 * A troca de modo usa `collectLatest`: cancelar o modo USB fecha o `callbackFlow` da serial.
 */
class DefaultTelemetryRepository(
    private val serialSource: SerialLineSource,
    private val parser: TelemetryJsonParser,
    scope: CoroutineScope,
    private val defaultDispatcher: CoroutineDispatcher,
    initialMode: TelemetrySourceMode = TelemetrySourceMode.USB_SERIAL,
    private val clock: () -> Long = System::currentTimeMillis,
    private val saveReading: suspend (VehicleTelemetry) -> Unit = {}
) : TelemetryRepository, TelemetrySimulator {

    private val _telemetry = MutableStateFlow(VehicleTelemetry(status = "demo"))
    override val telemetry: StateFlow<VehicleTelemetry> = _telemetry.asStateFlow()

    private val _sourceMode = MutableStateFlow(initialMode)
    override val sourceMode: StateFlow<TelemetrySourceMode> = _sourceMode.asStateFlow()

    private val _connectionState = MutableStateFlow(TelemetryConnectionState.DEMO)
    override val connectionState: StateFlow<TelemetryConnectionState> = _connectionState.asStateFlow()

    @Volatile private var simulatedReverse = false
    @Volatile private var simulatedTestMode: String? = null // "overheat" | "bad_fuel"
    @Volatile private var simulatedStaleReading = false
    @Volatile private var simulatedNoResponse = false

    init {
        scope.launch {
            _sourceMode.collectLatest { mode ->
                when (mode) {
                    TelemetrySourceMode.MOCK_DEMO -> {
                        _connectionState.value = TelemetryConnectionState.DEMO
                        mockTelemetry().flowOn(defaultDispatcher).collect { _telemetry.value = it }
                    }
                    TelemetrySourceMode.USB_SERIAL -> {
                        _telemetry.value = VehicleTelemetry(status = "waiting_usb")
                        _connectionState.value = TelemetryConnectionState.WAITING_SCANNER
                        var lastSaved = 0L
                        serialTelemetry().collect {
                            _telemetry.value = it
                            if (it.status == "ok" && it.hasAnyReading && clock() - lastSaved >= 10_000L) {
                                try { saveReading(it) } catch (e: android.database.SQLException) {
                                    android.util.Log.e("TelemetryRepository", "Falha ao salvar leitura", e)
                                }
                                lastSaved = clock()
                            }
                        }
                    }
                }
            }
        }
    }

    override fun setSourceMode(mode: TelemetrySourceMode) {
        _sourceMode.value = mode
    }

    /** Eventos da serial: estados atualizam a conexão; linhas são parseadas em Default, em ordem. */
    private fun serialTelemetry(): Flow<VehicleTelemetry> =
        serialSource.events()
            .mapNotNull { event ->
                when (event) {
                    SerialEvent.Connected -> { _connectionState.value = TelemetryConnectionState.USB_CONNECTED; null }
                    SerialEvent.WaitingDevice -> { _connectionState.value = TelemetryConnectionState.WAITING_SCANNER; null }
                    is SerialEvent.Error -> { _connectionState.value = TelemetryConnectionState.ERROR; null }
                    is SerialEvent.Line -> parser.parse(event.text)
                }
            }
            .flowOn(defaultDispatcher)

    override fun toggleTestReverse() { simulatedReverse = !simulatedReverse }
    override fun triggerTestOverheat() {
        simulatedTestMode = if (simulatedTestMode == "overheat") null else "overheat"
    }
    override fun triggerTestBadFuel() {
        simulatedTestMode = if (simulatedTestMode == "bad_fuel") null else "bad_fuel"
    }
    override fun triggerTestStaleReading() { simulatedStaleReading = !simulatedStaleReading }
    override fun triggerTestNoResponse() { simulatedNoResponse = !simulatedNoResponse }

    private fun mockTelemetry(): Flow<VehicleTelemetry> = flow {
        var step = 0f
        while (true) {
            step += 0.05f
            val cycle = (sin(step.toDouble()).toFloat() + 1f) / 2f // 0.0 .. 1.0
            val mode = simulatedTestMode
            emit(
                VehicleTelemetry(
                    status = if (simulatedNoResponse) "no_response" else "demo",
                    rpm = 900f + (cycle * 4200f),
                    speed = cycle * 95f,
                    // Normal: 88-91°C | Teste de superaquecimento: 96.5-99°C (dispara alerta falado)
                    coolant = if (mode == "overheat") 96.5f + (cycle * 2.5f) else 88f + (cycle * 3f),
                    tps = cycle * 65f,
                    timing = 15f + (cycle * 12f),
                    iat = 32f,
                    volt = 14.2f + (sin((step * 2).toDouble()).toFloat() * 0.15f),
                    stft = 1.1f + (cycle * 1.2f),
                    // Teste de gasolina adulterada: LTFT +21%
                    ltft = if (mode == "bad_fuel") 21.4f else 2.4f + (cycle * 1.5f),
                    afr = if (mode == "bad_fuel") 10.4f else 13.1f,
                    ts = if (simulatedStaleReading) clock() - 15_000L else clock(),
                    gear = if (simulatedReverse) "R" else null
                )
            )
            delay(MOCK_PERIOD_MS)
        }
    }

    private companion object {
        const val MOCK_PERIOD_MS = 80L
    }
}
