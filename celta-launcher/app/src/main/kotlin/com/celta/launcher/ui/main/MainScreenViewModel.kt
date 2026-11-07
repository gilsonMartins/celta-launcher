package com.celta.launcher.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.celta.launcher.audio.AudioAlertManager
import com.celta.launcher.audio.LocalMusicPlayer
import com.celta.launcher.data.DefaultTelemetryRepository
import com.celta.launcher.data.MaintenanceItem
import com.celta.launcher.data.MaintenanceManager
import com.celta.launcher.data.ParkedLocation
import com.celta.launcher.data.SettingsStore
import com.celta.launcher.data.TelemetryRepository
import com.celta.launcher.data.TelemetryConnectionState
import com.celta.launcher.data.TelemetrySourceMode
import com.celta.launcher.data.TripComputer
import com.celta.launcher.data.TripData
import com.celta.launcher.model.Car3DConfiguration
import com.celta.launcher.model.CarBodyPreset
import com.celta.launcher.model.DtcDatabase
import com.celta.launcher.model.DtcFault
import com.celta.launcher.model.FuelQualityStatus
import com.celta.launcher.model.VehicleTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreenTab(val label: String, val icon: String) {
    CLUSTER("CLUSTER", "🏁"),
    GARAGE_3D("VEÍCULO", "🚗"),
    DIAGNOSTICS("DIAGNÓSTICO", "⛽")
}

class MainScreenViewModel(
    application: Application
) : AndroidViewModel(application), com.celta.launcher.audio.JarvisActionListener {

    private val defaultRepo = DefaultTelemetryRepository()
    val repository: TelemetryRepository = defaultRepo
    private val usbSerialManager = com.celta.launcher.data.UsbSerialManager(application, defaultRepo)
    private val audioAlertManager = AudioAlertManager(application)
    val musicPlayer = LocalMusicPlayer(application)
    private val commandRouter = com.celta.launcher.audio.JarvisCommandRouter(application, audioAlertManager, defaultRepo, musicPlayer)
    val voiceManager = com.celta.launcher.audio.JarvisVoiceManager(application, commandRouter, audioAlertManager)
    private val settingsStore = SettingsStore(application)
    val maintenanceManager = MaintenanceManager(application)
    val tripComputer = TripComputer(maintenanceManager)

    // Estado físico/3D dos atuadores do Celta (Faróis, Pisca-Alerta, Giro 360)
    private val _headlightsOn = MutableStateFlow(true)
    val headlightsOn: StateFlow<Boolean> = _headlightsOn.asStateFlow()

    private val _hazardOn = MutableStateFlow(false)
    val hazardOn: StateFlow<Boolean> = _hazardOn.asStateFlow()

    private val _turntableOn = MutableStateFlow(true)
    val turntableOn: StateFlow<Boolean> = _turntableOn.asStateFlow()

    init {
        commandRouter.actionListener = this
        usbSerialManager.start()
        voiceManager.start()
    }

    val telemetry: StateFlow<VehicleTelemetry> = repository.telemetry
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VehicleTelemetry())

    val sourceMode: StateFlow<TelemetrySourceMode> = repository.sourceMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TelemetrySourceMode.MOCK_DEMO)

    val connectionState: StateFlow<TelemetryConnectionState> = repository.connectionState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TelemetryConnectionState.DEMO)

    val tripData: StateFlow<TripData> = tripComputer.tripData

    // Aba ativa do aplicativo reformulado (Cluster | Garagem 3D | Diagnóstico)
    private val _activeTab = MutableStateFlow(
        runCatching { AppScreenTab.valueOf(settingsStore.activeTabName ?: "") }
            .getOrDefault(AppScreenTab.CLUSTER)
    )
    val activeTab: StateFlow<AppScreenTab> = _activeTab.asStateFlow()

    // Configuração 3D do Celta sincronizada entre a Garagem 3D e o Cluster
    private val _car3DConfig = MutableStateFlow(settingsStore.loadCar3DConfig())
    val car3DConfig: StateFlow<Car3DConfiguration> = _car3DConfig.asStateFlow()

    // Diálogos interativos
    private val _activeFaults = MutableStateFlow<List<DtcFault>>(DtcDatabase.getSampleFaults())
    val activeFaults: StateFlow<List<DtcFault>> = _activeFaults.asStateFlow()

    private val _showDtcDialog = MutableStateFlow(false)
    val showDtcDialog: StateFlow<Boolean> = _showDtcDialog.asStateFlow()

    private val _showTripDialog = MutableStateFlow(false)
    val showTripDialog: StateFlow<Boolean> = _showTripDialog.asStateFlow()

    private val _showMaintenanceDialog = MutableStateFlow(false)
    val showMaintenanceDialog: StateFlow<Boolean> = _showMaintenanceDialog.asStateFlow()

    private val _showVoiceDialog = MutableStateFlow(false)
    val showVoiceDialog: StateFlow<Boolean> = _showVoiceDialog.asStateFlow()

    val voiceState = voiceManager.assistantState
    val lastVoiceText = voiceManager.lastRecognizedText

    private val _maintenanceItems = MutableStateFlow(maintenanceManager.getMaintenanceItems())
    val maintenanceItems: StateFlow<List<MaintenanceItem>> = _maintenanceItems.asStateFlow()

    private var lastAlternatorAlertTime = 0L

    init {
        if (maintenanceManager.lastParkedLocation == null) {
            maintenanceManager.lastParkedLocation = ParkedLocation(-3.1190, -60.0217, System.currentTimeMillis() - 7200000L)
        }

        // Restaura o modo de telemetria salvo (ex.: USB Serial após religar o carro)
        settingsStore.sourceModeName
            ?.let { runCatching { TelemetrySourceMode.valueOf(it) }.getOrNull() }
            ?.takeIf { it != repository.sourceMode.value }
            ?.let { repository.setSourceMode(it) }

        // Persiste automaticamente qualquer mudança de configuração
        viewModelScope.launch {
            _car3DConfig.collect { settingsStore.saveCar3DConfig(it) }
        }
        viewModelScope.launch {
            _activeTab.collect { settingsStore.activeTabName = it.name }
        }
        viewModelScope.launch {
            repository.sourceMode.collect { settingsStore.sourceModeName = it.name }
        }

        viewModelScope.launch {
            repository.connectionState.collect { state ->
                when (state) {
                    com.celta.launcher.data.TelemetryConnectionState.WAITING_SCANNER -> {
                        if (repository.sourceMode.value == com.celta.launcher.data.TelemetrySourceMode.USB_SERIAL) {
                            audioAlertManager.checkScannerWaiting()
                        }
                    }
                    com.celta.launcher.data.TelemetryConnectionState.ERROR -> {
                        if (repository.sourceMode.value == com.celta.launcher.data.TelemetrySourceMode.USB_SERIAL) {
                            audioAlertManager.checkVehicleNoResponse()
                        }
                    }
                    else -> Unit
                }
            }
        }

        viewModelScope.launch {
            repository.telemetry.collect { tel ->
                tripComputer.updateTelemetry(tel)

                if (repository.sourceMode.value == com.celta.launcher.data.TelemetrySourceMode.USB_SERIAL) {
                    if (tel.status in setOf("no_data", "no_response", "timeout")) {
                        audioAlertManager.checkVehicleNoResponse()
                    } else if (tel.hasAnyReading && !tel.hasFreshReading(maxAgeMs = 10000L)) {
                        audioAlertManager.checkTelemetryStale()
                    }
                }

                tel.coolant?.let { temp ->
                    audioAlertManager.checkCoolantTempAlert(temp)
                }

                if (tel.fuelQuality == FuelQualityStatus.ADULTERATED) {
                    audioAlertManager.checkFuelAlert(true, tel.displayLtft)
                }

                if (tel.isEngineRunning && (tel.volt ?: 12f) < 11.8f) {
                    audioAlertManager.checkAlternatorAlert(tel.volt ?: 12f)
                }
            }
        }
    }

    fun selectTab(tab: AppScreenTab) {
        _activeTab.value = tab
    }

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

    fun openVoiceDialog() { _showVoiceDialog.value = true }
    fun closeVoiceDialog() { _showVoiceDialog.value = false }

    fun clearFaults() {
        _activeFaults.value = emptyList()
        audioAlertManager.play(com.celta.launcher.audio.JarvisClip.DTC_CLEARED)
    }

    fun resetTrip() {
        tripComputer.resetTrip()
        audioAlertManager.play(com.celta.launcher.audio.JarvisClip.TRIP_RESET)
    }

    fun resetMaintenanceItem(id: String) {
        maintenanceManager.resetMaintenance(id)
        _maintenanceItems.value = maintenanceManager.getMaintenanceItems()
        audioAlertManager.play(com.celta.launcher.audio.JarvisClip.MAINT_UPDATED)
    }

    fun toggleSourceMode() {
        val next = if (sourceMode.value == TelemetrySourceMode.MOCK_DEMO) {
            TelemetrySourceMode.USB_SERIAL
        } else {
            TelemetrySourceMode.MOCK_DEMO
        }
        repository.setSourceMode(next)
        if (next == TelemetrySourceMode.USB_SERIAL) {
            audioAlertManager.play(com.celta.launcher.audio.JarvisClip.MODE_USB)
        } else {
            audioAlertManager.play(com.celta.launcher.audio.JarvisClip.MODE_SIM)
        }
    }

    fun triggerTestOverheat() {
        defaultRepo.triggerTestOverheat()
    }

    fun toggleTestReverse() {
        defaultRepo.toggleTestReverse()
    }

    fun triggerTestBadFuel() {
        defaultRepo.triggerTestBadFuel()
    }

    fun testVoiceAlert() {
        audioAlertManager.testJarvis()
    }

    val lastAssistantResponse = commandRouter.lastAssistantResponse
    val showVoiceVisualFeedback = voiceManager.showVisualFeedback

    fun openVoiceAssistant() {
        voiceManager.openVisualAssistant()
    }

    fun dismissVoiceVisualFeedback() {
        voiceManager.dismissVisualFeedback()
    }

    fun toggleHeadlights() {
        _headlightsOn.value = !_headlightsOn.value
    }

    fun setHeadlights(enabled: Boolean) {
        _headlightsOn.value = enabled
    }

    fun toggleHazard() {
        _hazardOn.value = !_hazardOn.value
    }

    fun setHazard(enabled: Boolean) {
        _hazardOn.value = enabled
    }

    fun toggleTurntable() {
        _turntableOn.value = !_turntableOn.value
    }

    fun setTurntable(enabled: Boolean) {
        _turntableOn.value = enabled
    }

    // --- Implementação da Interface JarvisActionListener ---
    override fun onSetHeadlights(enabled: Boolean) {
        setHeadlights(enabled)
    }

    override fun onToggleHeadlights() {
        toggleHeadlights()
    }

    override fun onSetHazard(enabled: Boolean) {
        setHazard(enabled)
    }

    override fun onToggleHazard() {
        toggleHazard()
    }

    override fun onSetTurntable(enabled: Boolean) {
        setTurntable(enabled)
    }

    override fun onToggleTurntable() {
        toggleTurntable()
    }

    override fun onSelectTab(tab: AppScreenTab) {
        selectTab(tab)
    }

    override fun onOpenDtcDialog() {
        openDtcDialog()
    }

    override fun onOpenTripDialog() {
        openTripDialog()
    }

    override fun onOpenMaintenanceDialog() {
        openMaintenanceDialog()
    }

    override fun onClearFaults() {
        clearFaults()
    }

    override fun onResetTrip() {
        resetTrip()
    }

    override fun onChangeCarColor(hexColor: String, colorName: String) {
        val parsed = runCatching { android.graphics.Color.parseColor(hexColor).toLong() and 0xFFFFFFFFL }
            .getOrDefault(_car3DConfig.value.neonColorHex)
        _car3DConfig.value = _car3DConfig.value.copy(
            paintHex = hexColor,
            neonColorHex = parsed
        )
    }

    override fun onToggleSourceMode() {
        toggleSourceMode()
    }

    fun testVoiceCommand(cmd: String) {
        voiceManager.simulateVoiceCommand(cmd)
    }

    override fun onCleared() {
        super.onCleared()
        usbSerialManager.stop()
        voiceManager.stop()
        musicPlayer.release()
        audioAlertManager.release()
    }
}
