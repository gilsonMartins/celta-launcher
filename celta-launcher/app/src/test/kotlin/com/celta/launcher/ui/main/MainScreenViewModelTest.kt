package com.celta.launcher.ui.main

import app.cash.turbine.test
import com.celta.launcher.audio.AudioAlertManager
import com.celta.launcher.audio.JarvisClip
import com.celta.launcher.audio.JarvisCommandRouter
import com.celta.launcher.audio.JarvisVoiceManager
import com.celta.launcher.audio.LocalMusicPlayer
import com.celta.launcher.audio.VoiceAssistantState
import com.celta.launcher.data.DefaultTelemetryRepository
import com.celta.launcher.data.MaintenanceManager
import com.celta.launcher.data.SerialEvent
import com.celta.launcher.data.SerialLineSource
import com.celta.launcher.data.TelemetryJsonParser
import com.celta.launcher.data.TripComputer
import com.celta.launcher.data.TripData
import com.celta.launcher.domain.SettingsRepository
import com.celta.launcher.domain.TelemetryConnectionState
import com.celta.launcher.domain.TelemetryRepository
import com.celta.launcher.domain.TelemetrySimulator
import com.celta.launcher.domain.TelemetrySourceMode
import com.celta.launcher.domain.usecase.EvaluateTelemetryAlertsUseCase
import com.celta.launcher.domain.usecase.ObserveTelemetryUseCase
import com.celta.launcher.domain.usecase.SimulateTelemetryFaultUseCase
import com.celta.launcher.domain.usecase.SimulatedFault
import com.celta.launcher.domain.usecase.TelemetryAlert
import com.celta.launcher.domain.usecase.ToggleTelemetrySourceUseCase
import com.celta.launcher.model.Car3DConfiguration
import com.celta.launcher.model.VehicleTelemetry
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertNull
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.get

/**
 * Suíte constitucional de testes unitários (Regra 05):
 * - Artigo I: MockK estrito (`verify(exactly = 1)` / `coVerify`), Domain isolado, KoinTest com `stopKoin()`.
 * - Artigo II: `StandardTestDispatcher`, `Dispatchers.setMain/resetMain`, Turbine (`flow.test { ... }`).
 * - Artigo III: Padrão AAA (Arrange-Act-Assert), happy path, JSON malformado, erro de USB e debounce de persistência.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainScreenViewModelTest : KoinTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var repository: TelemetryRepository
    private lateinit var simulator: TelemetrySimulator
    private lateinit var settings: SettingsRepository
    private lateinit var audioAlertManager: AudioAlertManager
    private lateinit var musicPlayer: LocalMusicPlayer
    private lateinit var commandRouter: JarvisCommandRouter
    private lateinit var voiceManager: JarvisVoiceManager
    private lateinit var maintenanceManager: MaintenanceManager
    private lateinit var tripComputer: TripComputer

    private lateinit var telemetryFlow: MutableStateFlow<VehicleTelemetry>
    private lateinit var sourceModeFlow: MutableStateFlow<TelemetrySourceMode>
    private lateinit var connectionStateFlow: MutableStateFlow<TelemetryConnectionState>

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        telemetryFlow = MutableStateFlow(VehicleTelemetry(status = "demo", rpm = 950f, speed = 0f))
        sourceModeFlow = MutableStateFlow(TelemetrySourceMode.MOCK_DEMO)
        connectionStateFlow = MutableStateFlow(TelemetryConnectionState.DEMO)

        repository = mockk(relaxed = true) {
            every { telemetry } returns telemetryFlow
            every { sourceMode } returns sourceModeFlow
            every { connectionState } returns connectionStateFlow
            every { setSourceMode(any()) } answers {
                sourceModeFlow.value = firstArg()
            }
        }
        simulator = mockk(relaxed = true)
        settings = mockk(relaxed = true) {
            every { loadActiveTabName() } returns null
            every { loadSourceModeName() } returns null
            every { loadCar3DConfig() } returns Car3DConfiguration()
        }
        audioAlertManager = mockk(relaxed = true)
        musicPlayer = mockk(relaxed = true) {
            every { tracks } returns MutableStateFlow(emptyList())
            every { currentIndex } returns MutableStateFlow(-1)
            every { isPlaying } returns MutableStateFlow(false)
            every { bluetoothOutput } returns MutableStateFlow(false)
        }
        commandRouter = mockk(relaxed = true) {
            every { lastAssistantResponse } returns MutableStateFlow("Pronto")
        }
        voiceManager = mockk(relaxed = true) {
            every { assistantState } returns MutableStateFlow(VoiceAssistantState.LISTENING)
            every { lastRecognizedText } returns MutableStateFlow("")
            every { showVisualFeedback } returns MutableStateFlow(false)
            every { microphonePreference } returns MutableStateFlow(0)
            every { grammarEnabled } returns MutableStateFlow(true)
        }
        maintenanceManager = mockk(relaxed = true) {
            every { lastParkedLocation } returns null
            every { getMaintenanceItems() } returns emptyList()
        }
        tripComputer = mockk(relaxed = true) {
            every { tripData } returns MutableStateFlow(TripData())
        }
    }

    @After
    fun tearDown() {
        stopKoin()
        Dispatchers.resetMain()
    }

    private fun createViewModel(): MainScreenViewModel = MainScreenViewModel(
        repository = repository,
        observeTelemetry = ObserveTelemetryUseCase(repository),
        toggleTelemetrySource = ToggleTelemetrySourceUseCase(repository),
        simulateFault = SimulateTelemetryFaultUseCase(simulator),
        evaluateAlerts = EvaluateTelemetryAlertsUseCase { 10_000L },
        settings = settings,
        audioAlertManager = audioAlertManager,
        musicPlayer = musicPlayer,
        commandRouter = commandRouter,
        voiceManager = voiceManager,
        maintenanceManager = maintenanceManager,
        tripComputer = tripComputer,
        defaultDispatcher = testDispatcher
    )

    @Test
    fun `telemetry inicialmente disponivel em modo demo com Turbine`() = runTest(testDispatcher) {
        // Arrange
        val viewModel = createViewModel()
        viewModel.startVoiceAfterFirstFrame()
        advanceTimeBy(250)
        runCurrent()

        // Act & Assert
        viewModel.sourceMode.test {
            assertEquals(TelemetrySourceMode.MOCK_DEMO, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        viewModel.telemetry.test {
            val item = awaitItem()
            assertNotNull(item)
            cancelAndIgnoreRemainingEvents()
        }
        verify(exactly = 1) { voiceManager.start() }
    }

    @Test
    fun `toggleSourceMode alterna para USB_SERIAL e toca audio correspondente`() = runTest(testDispatcher) {
        // Arrange
        val viewModel = createViewModel()
        runCurrent()

        // Act & Assert
        viewModel.sourceMode.test {
            assertEquals(TelemetrySourceMode.MOCK_DEMO, awaitItem())
            viewModel.toggleSourceMode()
            runCurrent()
            assertEquals(TelemetrySourceMode.USB_SERIAL, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        verify(exactly = 1) { repository.setSourceMode(TelemetrySourceMode.USB_SERIAL) }
        verify(exactly = 1) { audioAlertManager.play(JarvisClip.MODE_USB) }
        coVerify(exactly = 1) { settings.saveSourceModeName(TelemetrySourceMode.USB_SERIAL.name) }
    }

    @Test
    fun `updateCar3DConfig aplica debounce de 500ms antes de persistir no SettingsRepository`() = runTest(testDispatcher) {
        // Arrange
        val viewModel = createViewModel()
        runCurrent()

        // Act: 3 alterações rápidas (simulando slider da garagem 3D)
        viewModel.updateCar3DConfig(Car3DConfiguration(suspensionMm = -10f))
        advanceTimeBy(100)
        viewModel.updateCar3DConfig(Car3DConfiguration(suspensionMm = -20f))
        advanceTimeBy(100)
        val finalConfig = Car3DConfiguration(suspensionMm = -30f)
        viewModel.updateCar3DConfig(finalConfig)

        // Antes de completar 500ms desde a última emissão, nenhuma gravação deve ter ocorrido
        advanceTimeBy(400)
        coVerify(exactly = 0) { settings.saveCar3DConfig(any()) }

        // Assert: após 500ms, apenas a configuração final é persistida
        advanceTimeBy(200)
        advanceUntilIdle()
        coVerify(exactly = 1) { settings.saveCar3DConfig(finalConfig) }
    }

    @Test
    fun `EvaluateTelemetryAlertsUseCase detecta superaquecimento combustivel adulterado e falha no alternador`() {
        // Arrange
        val useCase = EvaluateTelemetryAlertsUseCase { 20_000L }
        val criticalReading = VehicleTelemetry(
            status = "ok",
            rpm = 2200f,
            coolant = 99f,
            ltft = 22.5f,
            volt = 11.2f,
            ts = 19_500L
        )

        // Act
        val alerts = useCase(criticalReading, TelemetrySourceMode.USB_SERIAL)

        // Assert
        assertTrue(alerts.contains(TelemetryAlert.Coolant(99f)))
        assertTrue(alerts.contains(TelemetryAlert.AdulteratedFuel(22.5f)))
        assertTrue(alerts.contains(TelemetryAlert.AlternatorFailure(11.2f)))
    }

    @Test
    fun `TelemetryJsonParser faz parse de JSON valido e rejeita linhas truncadas ou corrompidas`() {
        // Arrange
        val parser = TelemetryJsonParser { 123456L }

        // Act
        val valid = parser.parse("""{"status":"ok","rpm":3200.5,"speed":82,"coolant":91.0,"gear":"4"}""")
        val truncated = parser.parse("""{"status":"ok","rpm":320""")
        val malformed = parser.parse("""{"status":}""")
        val empty = parser.parse("   ")

        // Assert
        assertNotNull(valid)
        assertEquals("ok", valid?.status)
        assertEquals(3200.5f, valid?.rpm)
        assertEquals(82f, valid?.speed)
        assertEquals("4", valid?.gear)
        assertEquals(123456L, valid?.ts)
        assertNull(truncated)
        assertNull(malformed)
        assertNull(empty)
    }

    @Test
    fun `DefaultTelemetryRepository processa eventos da serial e trata erro de hardware com Turbine`() = runTest(testDispatcher) {
        // Arrange
        val events = MutableSharedFlow<SerialEvent>()
        val fakeSerialSource = object : SerialLineSource {
            override fun events() = events
        }
        val repo = DefaultTelemetryRepository(
            serialSource = fakeSerialSource,
            parser = TelemetryJsonParser { 999L },
            scope = backgroundScope,
            defaultDispatcher = testDispatcher,
            initialMode = TelemetrySourceMode.USB_SERIAL
        )

        // Act & Assert
        runCurrent()
        repo.telemetry.test {
            assertEquals("waiting_usb", awaitItem().status)

            events.emit(SerialEvent.Connected)
            runCurrent()
            assertEquals(TelemetryConnectionState.USB_CONNECTED, repo.connectionState.value)

            // Linha corrompida deve ser ignorada sem derrubar o fluxo
            events.emit(SerialEvent.Line("{invalido"))
            runCurrent()

            // Linha válida deve emitir nova telemetria
            events.emit(SerialEvent.Line("""{"status":"ok","rpm":1500,"speed":40}"""))
            runCurrent()
            val updated = awaitItem()
            assertEquals(1500f, updated.rpm)
            assertEquals(40f, updated.speed)

            // Erro de hardware USB deve atualizar connectionState para ERROR
            events.emit(SerialEvent.Error(" Cabo desconectado "))
            runCurrent()
            assertEquals(TelemetryConnectionState.ERROR, repo.connectionState.value)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `Koin injeta UseCases como factory e Repositorio como singleton`() {
        // Arrange
        startKoin {
            modules(
                module {
                    single<TelemetryRepository> { repository }
                    single<TelemetrySimulator> { simulator }
                    factory { ObserveTelemetryUseCase(get()) }
                    factory { SimulateTelemetryFaultUseCase(get()) }
                }
            )
        }

        // Act
        val repo1: TelemetryRepository = get()
        val repo2: TelemetryRepository = get()
        val uc1: ObserveTelemetryUseCase = get()
        val uc2: ObserveTelemetryUseCase = get()
        val faultUc: SimulateTelemetryFaultUseCase = get()
        faultUc(SimulatedFault.OVERHEAT)

        // Assert
        assertTrue(repo1 === repo2)
        assertTrue(uc1 !== uc2)
        verify(exactly = 1) { simulator.triggerTestOverheat() }
    }
}
