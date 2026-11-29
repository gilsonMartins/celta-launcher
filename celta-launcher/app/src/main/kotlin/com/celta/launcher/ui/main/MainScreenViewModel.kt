package com.celta.launcher.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.celta.launcher.audio.AudioAlertManager
import com.celta.launcher.audio.JarvisActionListener
import com.celta.launcher.audio.JarvisClip
import com.celta.launcher.audio.JarvisCommandRouter
import com.celta.launcher.audio.JarvisVoiceManager
import com.celta.launcher.audio.LocalMusicPlayer
import com.celta.launcher.audio.BluetoothMusicGateway
import com.celta.launcher.audio.BluetoothMusicPlayer
import com.celta.launcher.audio.VoiceAssistantState
import com.celta.launcher.data.MaintenanceItem
import com.celta.launcher.data.ParkedLocation
import com.celta.launcher.data.TripData
import com.celta.launcher.domain.MaintenanceRepository
import com.celta.launcher.domain.SafeDrivingPolicy
import com.celta.launcher.domain.SettingsRepository
import com.celta.launcher.domain.TelemetryConnectionState
import com.celta.launcher.domain.TelemetryRepository
import com.celta.launcher.domain.TelemetrySourceMode
import com.celta.launcher.domain.TripCalculator
import com.celta.launcher.domain.usecase.EvaluateTelemetryAlertsUseCase
import com.celta.launcher.domain.usecase.GetMaintenanceItemsUseCase
import com.celta.launcher.domain.usecase.ObserveTelemetryUseCase
import com.celta.launcher.domain.usecase.ResetMaintenanceItemUseCase
import com.celta.launcher.domain.usecase.ResetTripUseCase
import com.celta.launcher.domain.usecase.SimulateTelemetryFaultUseCase
import com.celta.launcher.domain.usecase.SimulatedFault
import com.celta.launcher.domain.usecase.TelemetryAlert
import com.celta.launcher.domain.usecase.ToggleTelemetrySourceUseCase
import com.celta.launcher.domain.usecase.UpdateFuelPriceUseCase
import com.celta.launcher.domain.usecase.UpdateOdometerUseCase
import com.celta.launcher.model.Car3DConfiguration
import com.celta.launcher.model.CarBodyPreset
import com.celta.launcher.model.DtcDatabase
import com.celta.launcher.model.DtcFault
import com.celta.launcher.model.VehicleTelemetry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreenTab(val label: String, val icon: String) {
    CLUSTER("CLUSTER", "🏁"),
    GARAGE_3D("VEÍCULO", "🚗"),
    DIAGNOSTICS("DIAGNÓSTICO", "⛽")
}

/**
 * ViewModel da tela principal. Todas as dependências chegam via Koin (Regra 04, Art. I)
 * e dependem de abstrações de domínio ou serviços singleton (Regra 01, DIP).
 */
@OptIn(FlowPreview::class)
class MainScreenViewModel(
    private val repository: TelemetryRepository,
    observeTelemetry: ObserveTelemetryUseCase,
    private val toggleTelemetrySource: ToggleTelemetrySourceUseCase,
    private val simulateFault: SimulateTelemetryFaultUseCase,
    private val evaluateAlerts: EvaluateTelemetryAlertsUseCase,
    private val settings: SettingsRepository,
    private val audioAlertManager: AudioAlertManager,
    val musicPlayer: LocalMusicPlayer,
    private val commandRouter: JarvisCommandRouter,
    val voiceManager: JarvisVoiceManager,
    val maintenanceManager: MaintenanceRepository,
    val tripComputer: TripCalculator,
    private val defaultDispatcher: CoroutineDispatcher,
    private val getMaintenanceItems: GetMaintenanceItemsUseCase = GetMaintenanceItemsUseCase(maintenanceManager),
    private val resetMaintenanceItemUseCase: ResetMaintenanceItemUseCase = ResetMaintenanceItemUseCase(maintenanceManager),
    private val resetTripUseCase: ResetTripUseCase = ResetTripUseCase(tripComputer),
    private val updateFuelPriceUseCase: UpdateFuelPriceUseCase = UpdateFuelPriceUseCase(maintenanceManager, tripComputer),
    private val updateOdometerUseCase: UpdateOdometerUseCase = UpdateOdometerUseCase(maintenanceManager),
    bluetoothGateway: BluetoothMusicGateway? = null
) : ViewModel(), JarvisActionListener {
    private val bluetoothMusic = bluetoothGateway?.let { BluetoothMusicPlayer(it, viewModelScope) }

    private data class VoiceSnapshot(
        val state: VoiceAssistantState,
        val text: String,
        val hypothesis: String,
        val diagnostic: String
    )

    // Estado físico/3D dos atuadores do Celta (Faróis, Pisca-Alerta, Giro 360)
    private val _headlightsOn = MutableStateFlow(true)
    val headlightsOn: StateFlow<Boolean> = _headlightsOn.asStateFlow()

    private val _hazardOn = MutableStateFlow(false)
    val hazardOn: StateFlow<Boolean> = _hazardOn.asStateFlow()

    private val _turntableOn = MutableStateFlow(true)
    val turntableOn: StateFlow<Boolean> = _turntableOn.asStateFlow()

    val telemetry: StateFlow<VehicleTelemetry> = observeTelemetry()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VehicleTelemetry())

    val sourceMode: StateFlow<TelemetrySourceMode> = repository.sourceMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.sourceMode.value)

    val connectionState: StateFlow<TelemetryConnectionState> = repository.connectionState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.connectionState.value)

    val tripData: StateFlow<TripData> = tripComputer.tripData
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), tripComputer.tripData.value)

    // Aba ativa do aplicativo reformulado (Cluster | Garagem 3D | Diagnóstico)
    private val _activeTab = MutableStateFlow(
        runCatching { AppScreenTab.valueOf(settings.loadActiveTabName() ?: "") }
            .getOrDefault(AppScreenTab.CLUSTER)
    )
    val activeTab: StateFlow<AppScreenTab> = _activeTab.asStateFlow()

    // Configuração 3D do Celta sincronizada entre a Garagem 3D e o Cluster
    private val _car3DConfig = MutableStateFlow(settings.loadCar3DConfig())
    val car3DConfig: StateFlow<Car3DConfiguration> = _car3DConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), _car3DConfig.value)

    // Diálogos interativos
    private val _activeFaults = MutableStateFlow<List<DtcFault>>(emptyList())
    val activeFaults: StateFlow<List<DtcFault>> = _activeFaults.asStateFlow()

    private val _showDtcDialog = MutableStateFlow(false)
    val showDtcDialog: StateFlow<Boolean> = _showDtcDialog.asStateFlow()

    private val _showTripDialog = MutableStateFlow(false)
    val showTripDialog: StateFlow<Boolean> = _showTripDialog.asStateFlow()

    private val _showMaintenanceDialog = MutableStateFlow(false)
    val showMaintenanceDialog: StateFlow<Boolean> = _showMaintenanceDialog.asStateFlow()

    private val _showVoiceDialog = MutableStateFlow(false)
    val showVoiceDialog: StateFlow<Boolean> = _showVoiceDialog.asStateFlow()

    val voiceState: StateFlow<VoiceAssistantState> = voiceManager.assistantState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), voiceManager.assistantState.value)

    val lastVoiceText: StateFlow<String> = voiceManager.lastRecognizedText
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), voiceManager.lastRecognizedText.value)

    val lastVoiceHypothesis: StateFlow<String> = voiceManager.lastRawHypothesis
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val voiceDiagnostic: StateFlow<String> = voiceManager.lastRecognitionDiagnostic
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "idle")

    val voiceCommandHistory: StateFlow<List<String>> = voiceManager.commandHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _maintenanceItems = MutableStateFlow(getMaintenanceItems())
    val maintenanceItems: StateFlow<List<MaintenanceItem>> = _maintenanceItems.asStateFlow()

    private val _odometerKm = MutableStateFlow(maintenanceManager.currentOdometerKm)
    private val _fuelPricePerLiter = MutableStateFlow(maintenanceManager.fuelPricePerLiter)

    val lastAssistantResponse: StateFlow<String> = commandRouter.lastAssistantResponse
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), commandRouter.lastAssistantResponse.value)

    val showVoiceVisualFeedback: StateFlow<Boolean> = voiceManager.showVisualFeedback
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), voiceManager.showVisualFeedback.value)

    private val _microphonePreference = MutableStateFlow(voiceManager.microphonePreference.value)
    private val _grammarEnabled = MutableStateFlow(voiceManager.grammarEnabled.value)
    private var voiceStartInFlight = false

    init {
        commandRouter.actionListener = this

        if (maintenanceManager.lastParkedLocation == null) {
            viewModelScope.launch { maintenanceManager.saveParkedLocationAsync(ParkedLocation(-3.1190, -60.0217, System.currentTimeMillis() - 7200000L)) }
        }

        // Restaura o modo de telemetria salvo (ex.: USB Serial após religar o carro)
        settings.loadSourceModeName()
            ?.let { runCatching { TelemetrySourceMode.valueOf(it) }.getOrNull() }
            ?.takeIf { it != repository.sourceMode.value }
            ?.let { repository.setSourceMode(it) }

        voiceManager.microphonePreference
            .onEach { _microphonePreference.value = it }
            .launchIn(viewModelScope)
        voiceManager.grammarEnabled
            .onEach { _grammarEnabled.value = it }
            .launchIn(viewModelScope)

        // Persistência com debounce: sliders da garagem 3D e trip data emitem muitas vezes/s (Regra 04, Art. II)
        _car3DConfig.drop(1).debounce(PERSIST_DEBOUNCE_MS)
            .onEach { settings.saveCar3DConfig(it) }.launchIn(viewModelScope)
        _activeTab.drop(1)
            .onEach { settings.saveActiveTabName(it.name) }.launchIn(viewModelScope)
        repository.sourceMode.drop(1)
            .onEach { settings.saveSourceModeName(it.name) }.launchIn(viewModelScope)
        tripComputer.tripData.drop(1).conflate()
            .onEach {
                maintenanceManager.saveTripDataAsync(it)
                if (_odometerKm.value != maintenanceManager.currentOdometerKm) {
                    _odometerKm.value = maintenanceManager.currentOdometerKm
                    _maintenanceItems.value = getMaintenanceItems()
                }
                delay(TRIP_PERSIST_INTERVAL_MS)
            }.launchIn(viewModelScope)

        repository.connectionState.onEach { state ->
            if (repository.sourceMode.value != TelemetrySourceMode.USB_SERIAL) return@onEach
            when (state) {
                TelemetryConnectionState.WAITING_SCANNER -> audioAlertManager.checkScannerWaiting()
                TelemetryConnectionState.ERROR -> audioAlertManager.checkVehicleNoResponse()
                else -> Unit
            }
        }.launchIn(viewModelScope)

        // Cálculo de trip e classificação de alertas em Dispatchers.Default (Regra 02, Art. I.1)
        repository.telemetry
            .onEach { tel ->
                tripComputer.updateTelemetry(tel)
                evaluateAlerts(tel, repository.sourceMode.value).forEach(::dispatchAlert)
            }
            .flowOn(defaultDispatcher)
            .launchIn(viewModelScope)
    }

    /** Start Vosk after the first frame instead of during ViewModel construction. */
    fun startVoiceAfterFirstFrame() {
        if (voiceStartInFlight) return
        voiceStartInFlight = true
        viewModelScope.launch {
            delay(250L)
            voiceManager.start()
            voiceStartInFlight = false
        }
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        combine(telemetry, sourceMode, connectionState, tripData) { tel, mode, conn, trip ->
             { base: LauncherUiState ->
                base.copy(
                    telemetry = tel,
                    sourceMode = mode,
                    connectionState = conn,
                    tripData = trip
                )
            }
        },
        combine(_activeTab, car3DConfig, _activeFaults, _maintenanceItems, _odometerKm) { tab, cfg, faults, maint, odo ->
            { base: LauncherUiState ->
                base.copy(
                    activeTab = tab,
                    car3DConfig = cfg,
                    activeFaults = faults,
                    maintenanceItems = maint,
                    odometerKm = odo,
                    fuelPricePerLiter = _fuelPricePerLiter.value,
                    parkedLocation = maintenanceManager.lastParkedLocation
                )
            }
        },
        combine(_showDtcDialog, _showTripDialog, _showMaintenanceDialog, _showVoiceDialog, _fuelPricePerLiter) { dtc, trip, maint, voice, price ->
            { base: LauncherUiState ->
                base.copy(
                    showDtcDialog = dtc,
                    showTripDialog = trip,
                    showMaintenanceDialog = maint,
                    showVoiceDialog = voice,
                    fuelPricePerLiter = price
                )
            }
        },
        combine(
            combine(voiceState, lastVoiceText, lastVoiceHypothesis, voiceDiagnostic) { vState, vText, vHypothesis, diagnostic ->
                VoiceSnapshot(vState, vText, vHypothesis, diagnostic)
            },
            combine(voiceCommandHistory, lastAssistantResponse, showVoiceVisualFeedback) { history, vResp, vFeedback ->
                Triple(history, vResp, vFeedback)
            }
        ) { voice, extras ->
            { base: LauncherUiState ->
                base.copy(
                    voiceState = voice.state,
                    lastVoiceText = voice.text,
                    lastVoiceHypothesis = voice.hypothesis,
                    voiceDiagnostic = voice.diagnostic,
                    voiceCommandHistory = extras.first,
                    lastAssistantResponse = extras.second,
                    showVoiceVisualFeedback = extras.third
                )
            }
        },
        combine(_headlightsOn, _hazardOn, _turntableOn, _microphonePreference, _grammarEnabled) { head, haz, turn, mic, grammar ->
            { base: LauncherUiState ->
                base.copy(
                    headlightsOn = head,
                    hazardOn = haz,
                    turntableOn = turn,
                    microphonePreference = mic,
                    grammarEnabled = grammar
                )
            }
        }
    ) { g1, g2, g3, g4, g5 ->
        g5(g4(g3(g2(g1(LauncherUiState())))))
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        LauncherUiState(
            telemetry = telemetry.value,
            sourceMode = repository.sourceMode.value,
            connectionState = repository.connectionState.value,
            tripData = tripComputer.tripData.value,
            activeTab = _activeTab.value,
            car3DConfig = _car3DConfig.value,
            activeFaults = _activeFaults.value,
            maintenanceItems = _maintenanceItems.value,
            odometerKm = _odometerKm.value,
            fuelPricePerLiter = _fuelPricePerLiter.value,
            parkedLocation = maintenanceManager.lastParkedLocation,
            showDtcDialog = _showDtcDialog.value,
            showTripDialog = _showTripDialog.value,
            showMaintenanceDialog = _showMaintenanceDialog.value,
            showVoiceDialog = _showVoiceDialog.value,
            voiceState = voiceManager.assistantState.value,
            lastVoiceText = voiceManager.lastRecognizedText.value,
            lastVoiceHypothesis = lastVoiceHypothesis.value,
            voiceDiagnostic = voiceDiagnostic.value,
            voiceCommandHistory = voiceCommandHistory.value,
            lastAssistantResponse = commandRouter.lastAssistantResponse.value,
            showVoiceVisualFeedback = voiceManager.showVisualFeedback.value,
            headlightsOn = _headlightsOn.value,
            hazardOn = _hazardOn.value,
            turntableOn = _turntableOn.value,
            microphonePreference = _microphonePreference.value,
            grammarEnabled = _grammarEnabled.value
        )
    )

    val musicUiState: StateFlow<MusicUiState> = bluetoothMusic?.state?.let { state ->
        combine(state, bluetoothMusic.feedback) { music, feedback ->
            MusicUiState(isPlaying = music.isPlaying, bluetoothConnected = music.connected,
                title = music.title, artist = music.artist, canControl = music.canControl, feedback = feedback)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MusicUiState())
    } ?: combine(
        musicPlayer.tracks,
        musicPlayer.currentIndex,
        musicPlayer.isPlaying,
        musicPlayer.bluetoothOutput,
        musicPlayer.bluetoothConnected
    ) { tracks, currentIndex, isPlaying, bluetoothOutput, bluetoothConnected ->
        MusicUiState(
            tracks = tracks,
            currentIndex = currentIndex,
            isPlaying = isPlaying,
            bluetoothOutput = bluetoothOutput,
            bluetoothConnected = bluetoothConnected
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MusicUiState())

    private fun dispatchAlert(alert: TelemetryAlert) = when (alert) {
        TelemetryAlert.VehicleNoResponse -> audioAlertManager.checkVehicleNoResponse()
        TelemetryAlert.TelemetryStale -> audioAlertManager.checkTelemetryStale()
        is TelemetryAlert.Coolant -> audioAlertManager.checkCoolantTempAlert(alert.temperature)
        is TelemetryAlert.AdulteratedFuel -> audioAlertManager.checkFuelAlert(true, alert.ltft)
        is TelemetryAlert.AlternatorFailure -> audioAlertManager.checkAlternatorAlert(alert.voltage)
    }

    fun selectTab(tab: AppScreenTab) {
        _activeTab.value = tab
    }

    private fun isDriving(): Boolean = SafeDrivingPolicy.isActive(telemetry.value)

    fun updateCar3DConfig(newConfig: Car3DConfiguration) {
        _car3DConfig.value = newConfig
    }

    fun selectCarPreset(preset: CarBodyPreset) {
        val current = _car3DConfig.value
        _car3DConfig.value = current.copy(
            preset = preset,
            profileNodes = Car3DConfiguration.getPresetNodes(preset),
            suspensionMm = when (preset) {
                CarBodyPreset.STOCK_2010 -> 0f
                CarBodyPreset.TRACK_GT -> -25f
                CarBodyPreset.COUPE_LOW -> -35f
            },
            wheelRimInches = when (preset) {
                CarBodyPreset.STOCK_2010 -> 14f
                CarBodyPreset.TRACK_GT -> 16f
                CarBodyPreset.COUPE_LOW -> 17f
            }
        )
    }

    fun updateProfileNode(index: Int, newZ: Float, newY: Float) {
        val current = _car3DConfig.value
        val updatedNodes = current.profileNodes.toMutableList()
        if (index in updatedNodes.indices) {
            updatedNodes[index] = updatedNodes[index].copy(z = newZ, y = newY)
            _car3DConfig.value = current.copy(profileNodes = updatedNodes)
        }
    }

    fun openDtcDialog() { _showDtcDialog.value = true }
    fun closeDtcDialog() { _showDtcDialog.value = false }

    fun openTripDialog() { _showTripDialog.value = true }
    fun closeTripDialog() { _showTripDialog.value = false }

    fun openMaintenanceDialog() { _showMaintenanceDialog.value = true }
    fun closeMaintenanceDialog() { _showMaintenanceDialog.value = false }

    fun openVoiceDialog() { if (!isDriving()) _showVoiceDialog.value = true }
    fun closeVoiceDialog() { _showVoiceDialog.value = false }

    fun clearFaults() {
        _activeFaults.value = emptyList()
        audioAlertManager.speak("A limpeza de falhas não está disponível neste scanner.")
    }

    fun resetTrip() {
        resetTripUseCase()
        viewModelScope.launch {
            maintenanceManager.saveTripDataAsync(tripComputer.tripData.value)
        }
        audioAlertManager.play(JarvisClip.TRIP_RESET)
    }

    fun resetMaintenanceItem(id: String) {
        viewModelScope.launch {
            _maintenanceItems.value = resetMaintenanceItemUseCase(id)
            audioAlertManager.play(JarvisClip.MAINT_UPDATED)
        }
    }

    fun adjustFuelPrice(delta: Float) {
        viewModelScope.launch {
            val target = (_fuelPricePerLiter.value + delta).coerceIn(1.0f, 25.0f)
            _fuelPricePerLiter.value = updateFuelPriceUseCase(target)
        }
    }

    fun adjustOdometer(deltaKm: Int) {
        viewModelScope.launch {
            val target = (_odometerKm.value + deltaKm).coerceIn(0, 999_999)
            _maintenanceItems.value = updateOdometerUseCase(target)
            _odometerKm.value = maintenanceManager.currentOdometerKm
        }
    }

    fun toggleSourceMode() {
        val next = toggleTelemetrySource()
        audioAlertManager.play(if (next == TelemetrySourceMode.USB_SERIAL) JarvisClip.MODE_USB else JarvisClip.MODE_SIM)
    }

    fun triggerTestOverheat() = simulateFault(SimulatedFault.OVERHEAT)

    fun toggleTestReverse() = simulateFault(SimulatedFault.REVERSE)

    fun triggerTestBadFuel() = simulateFault(SimulatedFault.BAD_FUEL)
    fun triggerTestStaleReading() = simulateFault(SimulatedFault.STALE_READING)
    fun triggerTestNoResponse() = simulateFault(SimulatedFault.NO_RESPONSE)

    fun testVoiceAlert() {
        audioAlertManager.testJarvis()
    }

    fun openVoiceAssistant() {
        if (isDriving()) return
        voiceManager.openVisualAssistant()
    }

    fun dismissVoiceVisualFeedback() {
        voiceManager.dismissVisualFeedback()
    }

    fun selectMicrophone(preference: Int) {
        voiceManager.selectMicrophone(preference)
        _microphonePreference.value = voiceManager.microphonePreference.value
    }

    fun setVoiceGrammarEnabled(enabled: Boolean) {
        voiceManager.setGrammarEnabled(enabled)
        _grammarEnabled.value = voiceManager.grammarEnabled.value
    }

    fun retryVoiceIfPermissionRequired() {
        startVoiceAfterFirstFrame()
    }

    fun toggleMusic() {
        bluetoothMusic?.toggle() ?: musicPlayer.toggle()
    }

    fun nextTrack() {
        bluetoothMusic?.next() ?: musicPlayer.next()
    }

    fun previousTrack() {
        bluetoothMusic?.previous() ?: musicPlayer.previous()
    }

    fun refreshMusic() {
        viewModelScope.launch {
            if (bluetoothMusic != null) bluetoothMusic.refresh() else musicPlayer.refreshAsync()
        }
    }

    fun toggleHeadlights() { _headlightsOn.value = !_headlightsOn.value }
    fun setHeadlights(enabled: Boolean) { _headlightsOn.value = enabled }
    fun toggleHazard() { _hazardOn.value = !_hazardOn.value }
    fun setHazard(enabled: Boolean) { _hazardOn.value = enabled }
    fun toggleTurntable() { _turntableOn.value = !_turntableOn.value }
    fun setTurntable(enabled: Boolean) { _turntableOn.value = enabled }

    /** Aviso sonoro quando um app do dock não está instalado (substitui o singleton estático). */
    fun notifyAppUnavailable() {
        audioAlertManager.play(JarvisClip.APP_UNAVAILABLE)
    }

    // --- Implementação da Interface JarvisActionListener ---
    override fun onSetHeadlights(enabled: Boolean) = setHeadlights(enabled)
    override fun onToggleHeadlights() = toggleHeadlights()
    override fun onSetHazard(enabled: Boolean) = setHazard(enabled)
    override fun onToggleHazard() = toggleHazard()
    override fun onSetTurntable(enabled: Boolean) = setTurntable(enabled)
    override fun onToggleTurntable() = toggleTurntable()
    override fun onSelectTab(tab: AppScreenTab) = selectTab(tab)
    override fun onOpenDtcDialog() = openDtcDialog()
    override fun onOpenTripDialog() = openTripDialog()
    override fun onOpenMaintenanceDialog() = openMaintenanceDialog()
    override fun onClearFaults() = clearFaults()
    override fun onResetTrip() = resetTrip()

    override fun onChangeCarColor(hexColor: String, colorName: String) {
        val parsed = parseArgbHex(hexColor) ?: _car3DConfig.value.neonColorHex
        _car3DConfig.value = _car3DConfig.value.copy(paintHex = hexColor, neonColorHex = parsed)
    }

    override fun onToggleSourceMode() = toggleSourceMode()

    fun testVoiceCommand(cmd: String) {
        voiceManager.simulateVoiceCommand(cmd)
    }

    /** Snapshot portátil para suporte e validação de bancada, sem depender de hardware. */
    fun createDiagnosticsSnapshot(): String = buildString {
        appendLine("CELTA_LAUNCHER_DIAGNOSTICS")
        appendLine("timestamp=${System.currentTimeMillis()}")
        appendLine("source_mode=${sourceMode.value}")
        appendLine("connection_state=${connectionState.value}")
        appendLine("telemetry_status=${telemetry.value.status}")
        appendLine("speed_kmh=${telemetry.value.speed}")
        appendLine("rpm=${telemetry.value.rpm}")
        appendLine("coolant_c=${telemetry.value.coolant}")
        appendLine("voltage=${telemetry.value.volt}")
        appendLine("trip_distance_km=${tripData.value.distanceKm}")
        appendLine("trip_cost=${tripData.value.costReais}")
        appendLine("voice_state=${voiceState.value}")
        appendLine("voice_diagnostic=${voiceDiagnostic.value}")
        appendLine("voice_last_text=${lastVoiceText.value}")
        appendLine("voice_last_hypothesis=${lastVoiceHypothesis.value}")
        appendLine("voice_history=${voiceCommandHistory.value.joinToString(" | ")}")
        appendLine("active_tab=${_activeTab.value}")
        appendLine("car3d_preset=${_car3DConfig.value.preset}")
    }

    override fun onCleared() {
        super.onCleared()
        // Serviços são singletons Koin (ciclo de vida do processo); aqui só desacoplamos o VM.
        if (commandRouter.actionListener === this) commandRouter.actionListener = null
        voiceManager.stop()
        bluetoothMusic?.release()
        musicPlayer.release()
    }

    private companion object {
        const val PERSIST_DEBOUNCE_MS = 500L
        const val TRIP_PERSIST_INTERVAL_MS = 2000L

        /** "#RRGGBB" ou "#AARRGGBB" -> ARGB Long (Kotlin puro, sem android.graphics.Color). */
        fun parseArgbHex(hex: String): Long? {
            val raw = hex.removePrefix("#")
            val value = raw.toLongOrNull(16) ?: return null
            return when (raw.length) {
                6 -> 0xFF000000L or value
                8 -> value
                else -> null
            }
        }
    }
}
