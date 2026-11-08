package com.celta.launcher.audio

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import app.cash.turbine.test
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Testes unitários de [JarvisVoiceManager] validando a ponte reativa [SpeechRecognitionSource],
 * seleção de microfone com persistência em IO e despacho de comandos com wake-word.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class JarvisVoiceManagerTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var context: Context
    private lateinit var prefs: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor
    private lateinit var router: JarvisCommandRouter
    private lateinit var audioAlertManager: AudioAlertManager
    private lateinit var speechSource: SpeechRecognitionSource
    private lateinit var speechEvents: MutableSharedFlow<VoskSpeechEvent>

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.i(any(), any()) } returns 0
        every { Log.w(any(), any<String>()) } returns 0
        every { Log.e(any(), any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0

        mockkStatic(ContextCompat::class)

        editor = mockk(relaxed = true) {
            every { putInt(any(), any()) } returns this
            every { putBoolean(any(), any()) } returns this
        }
        prefs = mockk(relaxed = true) {
            every { getInt("input", 0) } returns 0
            every { getBoolean("grammar_enabled", true) } returns true
            every { edit() } returns editor
        }
        context = mockk(relaxed = true) {
            every { getSharedPreferences("jarvis_microphone", Context.MODE_PRIVATE) } returns prefs
        }
        router = mockk(relaxed = true) {
            every { lastAssistantResponse } returns MutableStateFlow("Pronto")
            every { hasPendingConfirmation() } returns false
        }
        audioAlertManager = mockk(relaxed = true) {
            every { isSpeaking } returns false
        }
        speechEvents = MutableSharedFlow()
        speechSource = mockk(relaxed = true) {
            every { recognitionEvents(any(), any(), any(), any()) } returns speechEvents
        }
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `start sem permissao RECORD_AUDIO define estado PERMISSION_REQUIRED`() = runTest(testDispatcher) {
        // Arrange
        every { ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) } returns
            PackageManager.PERMISSION_DENIED
        val manager = JarvisVoiceManager(
            context = context,
            commandRouter = router,
            audioAlertManager = audioAlertManager,
            scope = backgroundScope,
            ioDispatcher = testDispatcher,
            speechSource = speechSource
        )

        // Act & Assert
        manager.assistantState.test {
            assertEquals(VoiceAssistantState.UNINITIALIZED, awaitItem())
            manager.start()
            assertEquals(VoiceAssistantState.PERMISSION_REQUIRED, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `selectMicrophone atualiza microphonePreference e persiste no SharedPreferences em IO`() = runTest(testDispatcher) {
        // Arrange
        every { ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) } returns
            PackageManager.PERMISSION_DENIED
        val manager = JarvisVoiceManager(
            context = context,
            commandRouter = router,
            audioAlertManager = audioAlertManager,
            scope = backgroundScope,
            ioDispatcher = testDispatcher,
            speechSource = speechSource
        )

        // Act & Assert
        manager.microphonePreference.test {
            assertEquals(0, awaitItem())
            manager.selectMicrophone(2)
            runCurrent()
            assertEquals(2, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        verify(exactly = 1) { editor.putInt("input", 2) }
        verify(exactly = 1) { editor.apply() }
    }

    @Test
    fun `setGrammarEnabled atualiza estado e persiste preferencia`() = runTest(testDispatcher) {
        every { ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) } returns
            PackageManager.PERMISSION_DENIED
        val manager = JarvisVoiceManager(
            context = context,
            commandRouter = router,
            audioAlertManager = audioAlertManager,
            scope = backgroundScope,
            ioDispatcher = testDispatcher,
            speechSource = speechSource
        )

        manager.setGrammarEnabled(false)
        runCurrent()

        assertEquals(false, manager.grammarEnabled.value)
        verify(exactly = 1) { editor.putBoolean("grammar_enabled", false) }
        verify(exactly = 1) { editor.apply() }
    }

    @Test
    fun `simulateVoiceCommand registra comando no commandHistory e despacha ao JarvisCommandRouter`() = runTest(testDispatcher) {
        // Arrange
        val manager = JarvisVoiceManager(
            context = context,
            commandRouter = router,
            audioAlertManager = audioAlertManager,
            scope = backgroundScope,
            ioDispatcher = testDispatcher,
            speechSource = speechSource
        )

        // Act & Assert
        manager.commandHistory.test {
            assertEquals(emptyList<String>(), awaitItem())
            manager.simulateVoiceCommand("jarvis abrir diagnostico")
            runCurrent()
            val history = awaitItem()
            assertEquals(listOf("abrir diagnostico"), history)
            cancelAndIgnoreRemainingEvents()
        }

        verify(exactly = 1) { router.processCommand("abrir diagnostico") }
    }

    @Test
    fun `activateListeningForCommand limpa diagnosticos e abre janela de comando`() = runTest(testDispatcher) {
        val manager = JarvisVoiceManager(
            context = context,
            commandRouter = router,
            audioAlertManager = audioAlertManager,
            scope = backgroundScope,
            ioDispatcher = testDispatcher,
            speechSource = speechSource
        )

        manager.onPartialResult("{\"partial\":\"ruido antigo\"}")
        manager.activateListeningForCommand()

        assertEquals("", manager.lastRawHypothesis.value)
        assertEquals("", manager.lastRecognizedText.value)
        assertEquals("listening", manager.lastRecognitionDiagnostic.value)
    }

    @Test
    fun `resultado parcial publica hipotese bruta texto normalizado e diagnostico`() = runTest(testDispatcher) {
        val manager = JarvisVoiceManager(
            context = context,
            commandRouter = router,
            audioAlertManager = audioAlertManager,
            scope = backgroundScope,
            ioDispatcher = testDispatcher,
            speechSource = speechSource
        )
        manager.activateListeningForCommand()

        val raw = "{\"partial\":\"Abrir DIAGNÓSTICO\"}"
        manager.onPartialResult(raw)

        assertEquals(raw, manager.lastRawHypothesis.value)
        assertEquals("abrir diagnóstico", manager.lastRecognizedText.value)
        assertEquals("recognized_partial", manager.lastRecognitionDiagnostic.value)
    }

    @Test
    fun `resultado vazio registra diagnostico sem criar comando`() = runTest(testDispatcher) {
        val manager = JarvisVoiceManager(
            context = context,
            commandRouter = router,
            audioAlertManager = audioAlertManager,
            scope = backgroundScope,
            ioDispatcher = testDispatcher,
            speechSource = speechSource
        )

        manager.onResult("{\"text\":\"\"}")

        assertEquals("empty_result", manager.lastRecognitionDiagnostic.value)
        assertEquals("", manager.lastRecognizedText.value)
        assertFalse(manager.commandHistory.value.isNotEmpty())
    }

    @Test
    fun `reconhecimento final com wake word encaminha comando e registra diagnostico`() = runTest(testDispatcher) {
        val manager = JarvisVoiceManager(
            context = context,
            commandRouter = router,
            audioAlertManager = audioAlertManager,
            scope = backgroundScope,
            ioDispatcher = testDispatcher,
            speechSource = speechSource
        )

        manager.onFinalResult("{\"text\":\"Jarvis abrir diagnóstico\"}")
        runCurrent()

        assertEquals("recognized_final", manager.lastRecognitionDiagnostic.value)
        assertEquals("{\"text\":\"Jarvis abrir diagnóstico\"}", manager.lastRawHypothesis.value)
        verify(exactly = 1) { router.processCommand("abrir diagnostico") }
    }
}
