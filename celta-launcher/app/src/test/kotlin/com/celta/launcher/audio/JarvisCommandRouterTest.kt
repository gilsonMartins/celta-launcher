package com.celta.launcher.audio

import android.content.Context
import android.media.AudioManager
import android.util.Log
import app.cash.turbine.test
import com.celta.launcher.domain.TelemetryRepository
import com.celta.launcher.model.VehicleTelemetry
import com.celta.launcher.ui.main.AppScreenTab
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class JarvisCommandRouterTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var context: Context
    private lateinit var audioManager: AudioManager
    private lateinit var audioAlertManager: AudioAlertManager
    private lateinit var telemetryRepository: TelemetryRepository
    private lateinit var musicPlayer: LocalMusicPlayer
    private lateinit var actionListener: JarvisActionListener
    private lateinit var telemetryFlow: MutableStateFlow<VehicleTelemetry>
    private lateinit var router: JarvisCommandRouter

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.i(any(), any()) } returns 0
        every { Log.d(any(), any()) } returns 0
        every { Log.w(any(), any<String>()) } returns 0
        every { Log.e(any(), any()) } returns 0
        every { Log.e(any(), any(), any()) } returns 0

        audioManager = mockk(relaxed = true)
        context = mockk(relaxed = true) {
            every { getSystemService(Context.AUDIO_SERVICE) } returns audioManager
        }
        audioAlertManager = mockk(relaxed = true)
        telemetryFlow = MutableStateFlow(
            VehicleTelemetry(
                status = "ok",
                rpm = 2100f,
                speed = 65f,
                coolant = 88f,
                volt = 14.1f
            )
        )
        telemetryRepository = mockk(relaxed = true) {
            every { telemetry } returns telemetryFlow
        }
        musicPlayer = mockk(relaxed = true)
        actionListener = mockk(relaxed = true)

        router = JarvisCommandRouter(
            context = context,
            audioAlertManager = audioAlertManager,
            telemetryRepository = telemetryRepository,
            musicPlayer = musicPlayer
        ).apply {
            this.actionListener = this@JarvisCommandRouterTest.actionListener
        }
    }

    @After
    fun tearDown() {
        unmockkStatic(Log::class)
    }

    @Test
    fun `comandos de farois alerta e giro 360 respondem indisponibilidade sem acionar callbacks legados`() =
        runTest(testDispatcher) {
            // Arrange & Act & Assert
            router.lastAssistantResponse.test {
                assertEquals("Jarvis pronto para comandos de voz.", awaitItem())

                val headlightsHandled = router.processCommand("ligar farol")
                assertFalse(headlightsHandled)
                assertEquals(
                    "O controle de faróis e pisca-alerta por voz não está disponível.",
                    awaitItem()
                )

                val hazardHandled = router.processCommand("ligar alerta")
                assertFalse(hazardHandled)

                val turntableHandled = router.processCommand("girar 360")
                assertTrue(turntableHandled)
                assertEquals(
                    "A visualização 3D do veículo não está disponível nesta versão.",
                    awaitItem()
                )

                verify(exactly = 2) {
                    audioAlertManager.speak("O controle de faróis e pisca-alerta por voz não está disponível.")
                }
                verify(exactly = 1) {
                    audioAlertManager.speak("A visualização 3D do veículo não está disponível nesta versão.")
                }
                verify(exactly = 0) { actionListener.onSetHeadlights(any()) }
                verify(exactly = 0) { actionListener.onSetHazard(any()) }
                verify(exactly = 0) { actionListener.onSetTurntable(any()) }

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `comandos de navegacao de abas acionam onSelectTab para DIAGNOSTICS e CLUSTER`() =
        runTest(testDispatcher) {
            // Arrange & Act & Assert
            router.lastAssistantResponse.test {
                assertEquals("Jarvis pronto para comandos de voz.", awaitItem())

                val diagHandled = router.processCommand("abrir diagnóstico")
                assertTrue(diagHandled)
                assertEquals("Abrindo a central de diagnóstico.", awaitItem())
                verify(exactly = 1) { actionListener.onSelectTab(AppScreenTab.DIAGNOSTICS) }

                val clusterHandled = router.processCommand("painel cluster")
                assertTrue(clusterHandled)
                assertEquals("Abrindo o painel de instrumentos.", awaitItem())
                verify(exactly = 1) { actionListener.onSelectTab(AppScreenTab.CLUSTER) }

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `comandos revisados abrem os destinos existentes e garagem deixa de ser reconhecida`() =
        runTest(testDispatcher) {
            assertTrue(router.processCommand("abrir veículo"))
            verify(exactly = 1) { actionListener.onSelectTab(AppScreenTab.GARAGE_3D) }

            assertTrue(router.processCommand("abrir diagnóstico"))
            verify(exactly = 1) { actionListener.onSelectTab(AppScreenTab.DIAGNOSTICS) }

            assertTrue(router.processCommand("mostrar falhas"))
            verify(exactly = 1) { actionListener.onOpenDtcDialog() }

            assertTrue(router.processCommand("abrir viagem"))
            verify(exactly = 1) { actionListener.onOpenTripDialog() }

            assertTrue(router.processCommand("abrir manutenção"))
            verify(exactly = 1) { actionListener.onOpenMaintenanceDialog() }

            assertTrue(router.processCommand("abrir música"))
            verify(exactly = 1) { musicPlayer.playCurrentOrFirst() }

            assertTrue(router.processCommand("abrir Waze"))
            assertFalse(router.processCommand("abrir garagem"))
        }

    @Test
    fun `reativar voz tira Jarvis do modo silencioso`() {
        assertTrue(router.processCommand("reativar voz"))
        verify(exactly = 1) { audioAlertManager.setJarvisMuted(false) }
        verify(exactly = 1) { audioAlertManager.speak("Modo de voz do Jarvis reativado, senhor.") }
    }

    @Test
    fun `fluxo de confirmacao em duas etapas executa onClearFaults ao confirmar com sim`() =
        runTest(testDispatcher) {
            // Arrange & Act & Assert
            router.lastAssistantResponse.test {
                assertEquals("Jarvis pronto para comandos de voz.", awaitItem())

                // Etapa 1: Solicita limpeza de falhas -> pede confirmação
                val requested = router.processCommand("limpar falhas")
                assertTrue(requested)
                assertTrue(router.hasPendingConfirmation())
                assertEquals(
                    "Confirma apagar os códigos de falha? Diga sim para confirmar ou não para cancelar.",
                    awaitItem()
                )
                verify(exactly = 0) { actionListener.onClearFaults() }

                // Etapa 2: Confirma com "sim" -> executa onClearFaults()
                val confirmed = router.processCommand("sim")
                assertTrue(confirmed)
                assertFalse(router.hasPendingConfirmation())
                assertEquals("Códigos de falhas apagados com sucesso.", awaitItem())
                verify(exactly = 1) { actionListener.onClearFaults() }

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `fluxo de confirmacao em duas etapas cancela operacao ao responder nao`() =
        runTest(testDispatcher) {
            // Arrange & Act & Assert
            router.lastAssistantResponse.test {
                assertEquals("Jarvis pronto para comandos de voz.", awaitItem())

                router.processCommand("apagar falha")
                assertTrue(router.hasPendingConfirmation())
                assertEquals(
                    "Confirma apagar os códigos de falha? Diga sim para confirmar ou não para cancelar.",
                    awaitItem()
                )

                val cancelled = router.processCommand("não")
                assertTrue(cancelled)
                assertFalse(router.hasPendingConfirmation())
                assertEquals("Ação cancelada.", awaitItem())
                verify(exactly = 0) { actionListener.onClearFaults() }

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `comandos de midia acionam LocalMusicPlayer para tocar pausar e avancar faixa`() =
        runTest(testDispatcher) {
            // Arrange & Act & Assert
            router.lastAssistantResponse.test {
                assertEquals("Jarvis pronto para comandos de voz.", awaitItem())

                assertTrue(router.processCommand("tocar música"))
                assertEquals("Reproduzindo música do celular por Bluetooth.", awaitItem())
                verify(exactly = 1) { musicPlayer.playCurrentOrFirst() }

                assertTrue(router.processCommand("pausar música"))
                assertEquals("Música pausada.", awaitItem())
                verify(exactly = 1) { musicPlayer.pause() }

                assertTrue(router.processCommand("próxima faixa"))
                assertEquals("Avançando para a próxima faixa.", awaitItem())
                verify(exactly = 1) { musicPlayer.next() }

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `comando desconhecido ou em branco retorna false e informa comando nao reconhecido`() =
        runTest(testDispatcher) {
            // Arrange & Act & Assert
            router.lastAssistantResponse.test {
                assertEquals("Jarvis pronto para comandos de voz.", awaitItem())

                assertFalse(router.processCommand("   "))
                expectNoEvents()

                assertFalse(router.processCommand("ativar propulsor orbital"))
                assertEquals("Comando não reconhecido.", awaitItem())

                cancelAndIgnoreRemainingEvents()
            }
        }
}
