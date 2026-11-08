package com.celta.launcher.audio

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.vosk.Model
import org.vosk.android.RecognitionListener
import org.vosk.android.StorageService
import java.io.File
import java.io.IOException

enum class VoiceAssistantState {
    UNINITIALIZED,
    LOADING_MODEL,
    LISTENING,
    PROCESSING,
    SPEAKING,
    PERMISSION_REQUIRED,
    ERROR
}

/**
 * Gerenciador de Reconhecimento de Voz Offline para a Central Multimídia.
 *
 * Características essenciais de estabilidade no veículo:
 *  1. Acionamento Estrito: Só processa ações se acionado pelo botão OU pela palavra-chave "Jarvis".
 *     Conversas paralelas, ruído do trânsito e músicas no rádio são 100% descartados em silêncio.
 *  2. Anti-Auto-Chamada / Supressão de Eco: Enquanto o Jarvis fala (TTS ou MediaPlayer),
 *     a escuta é pausada e qualquer áudio capturado é descartado, evitando que a própria voz do
 *     Jarvis dispare comandos em loop infinito.
 */
class JarvisVoiceManager(
    private val context: Context,
    val commandRouter: JarvisCommandRouter,
    private val audioAlertManager: AudioAlertManager,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val speechSource: SpeechRecognitionSource = VoskSpeechDataSource(context)
) : RecognitionListener {

    private companion object {
        const val POST_PLAYBACK_GUARD_MS = 180L
        const val COMMAND_WINDOW_MS = 10_000L
    }

    private val TAG = "JarvisVoiceManager"

    private val _assistantState = MutableStateFlow(VoiceAssistantState.UNINITIALIZED)
    val assistantState: StateFlow<VoiceAssistantState> = _assistantState.asStateFlow()

    private val _lastRecognizedText = MutableStateFlow("")
    val lastRecognizedText: StateFlow<String> = _lastRecognizedText.asStateFlow()
    private val _lastRawHypothesis = MutableStateFlow("")
    val lastRawHypothesis: StateFlow<String> = _lastRawHypothesis.asStateFlow()
    private val _lastRecognitionDiagnostic = MutableStateFlow("idle")
    val lastRecognitionDiagnostic: StateFlow<String> = _lastRecognitionDiagnostic.asStateFlow()
    private val _lastAudioMetrics = MutableStateFlow<VoskSpeechEvent.AudioMetrics?>(null)
    val lastAudioMetrics: StateFlow<VoskSpeechEvent.AudioMetrics?> = _lastAudioMetrics.asStateFlow()
    private val _firstAudioAfterPlaybackLatencyMs = MutableStateFlow<Long?>(null)
    val firstAudioAfterPlaybackLatencyMs: StateFlow<Long?> = _firstAudioAfterPlaybackLatencyMs.asStateFlow()

    private val _commandHistory = MutableStateFlow<List<String>>(emptyList())
    /** Últimos comandos efetivamente encaminhados ao roteador, limitados para diagnóstico. */
    val commandHistory: StateFlow<List<String>> = _commandHistory.asStateFlow()

    private val _showVisualFeedback = MutableStateFlow(false)
    val showVisualFeedback: StateFlow<Boolean> = _showVisualFeedback.asStateFlow()

    val lastAssistantResponse: StateFlow<String> = commandRouter.lastAssistantResponse

    private var recognitionJob: Job? = null
    private var autoDismissJob: Job? = null
    private var errorRetryJob: Job? = null
    private val micSettings = context.getSharedPreferences("jarvis_microphone", Context.MODE_PRIVATE)
    private val _microphonePreference = MutableStateFlow(micSettings.getInt("input", 0).coerceIn(0, 2))
    val microphonePreference: StateFlow<Int> = _microphonePreference.asStateFlow()
    private val _grammarEnabled = MutableStateFlow(micSettings.getBoolean("grammar_enabled", true))
    val grammarEnabled: StateFlow<Boolean> = _grammarEnabled.asStateFlow()

    fun selectMicrophone(preference: Int) {
        val selected = preference.coerceIn(0, 2)
        if (selected == _microphonePreference.value) return
        _microphonePreference.value = selected
        scope.launch(ioDispatcher) { micSettings.edit().putInt("input", selected).apply() }
        recognitionJob?.cancel()
        recognitionJob = null
        startListening()
    }

    /** Alterna a gramática restrita para comparação controlada do reconhecedor Vosk. */
    fun setGrammarEnabled(enabled: Boolean) {
        if (enabled == _grammarEnabled.value) return
        _grammarEnabled.value = enabled
        scope.launch(ioDispatcher) { micSettings.edit().putBoolean("grammar_enabled", enabled).apply() }
        recognitionJob?.cancel()
        recognitionJob = null
        startListening()
    }
    private var model: Model? = null

    // Controle de estado de escuta ativa vs passiva
    @Volatile
    private var isAwaitingCommand = false
    private var commandWindowExpiry = 0L

    // Evita executar duas vezes o mesmo resultado quando o Vosk entrega onResult
    // e onFinalResult para a mesma fala.
    private var lastExecutedText = ""
    private var lastExecutedAt = 0L
    @Volatile
    private var stopped = false
    private var errorRetryCount = 0

    // Carimbo temporal para bloquear eco residual de alto-falantes
    @Volatile
    private var silenceUntilTimestamp = 0L
    @Volatile private var playbackFinishedAtMs: Long? = null

    private fun scheduleAutoDismiss(delayMs: Long) {
        autoDismissJob?.cancel()
        autoDismissJob = scope.launch {
            delay(delayMs)
            _showVisualFeedback.value = false
            isAwaitingCommand = false
            audioAlertManager.duckAudio(false)
        }
    }

    init {
        // Conecta o supressor de eco ao gerenciador de áudio
        audioAlertManager.playbackListener = object : AudioPlaybackListener {
            override fun onPlaybackStarted() {
                silenceUntilTimestamp = Long.MAX_VALUE
                _assistantState.value = VoiceAssistantState.SPEAKING
                scope.launch {
                    try {
                        speechSource.setPaused(true)
                        Log.d(TAG, "SpeechService pausado - Jarvis falando.")
                    } catch (e: Exception) {
                        Log.w(TAG, "Falha ao pausar SpeechService: ${e.message}")
                    }
                }
            }

            override fun onPlaybackFinished() {
                // Mantém margem curta para dissipar a reverberação sem perder a fala inicial.
                silenceUntilTimestamp = System.currentTimeMillis() + POST_PLAYBACK_GUARD_MS
                playbackFinishedAtMs = android.os.SystemClock.elapsedRealtime()
                scope.launch {
                    if (!stopped) {
                        _assistantState.value = VoiceAssistantState.LISTENING
                    }
                    try {
                        speechSource.setPaused(false)
                        Log.d(TAG, "SpeechService retomado - microfone liberado.")
                    } catch (e: Exception) {
                        Log.w(TAG, "Falha ao retomar SpeechService: ${e.message}")
                    }
                }
            }
        }
    }

    // Gramática expandida: suporte a controles do veículo, navegação de abas, OBD2, multimídia e silenciamento
    private val grammarJson = """
        [
            "jarvis", "assistente", "ei", "abrir", "mostrar", "ativar", "reativar", "falar", "voz",
            "temperatura", "motor", "bateria", "voltagem", "tensao", "alternador",
            "combustivel", "gasolina", "etanol", "status", "geral", "relatorio",
            "velocidade", "km", "rpm", "rotacao",
            "apagar", "desligar", "girar", "360",
            "cluster", "painel", "veiculo", "informacoes", "diagnostico", "sensor", "sensores",
            "falha", "falhas", "dtc", "scanner", "escanear", "limpar",
            "viagem", "consumo", "gasto", "zerar", "resetar", "manutencao", "revisao", "oleo",
            "azul", "vermelho", "prata", "preto", "branco",
            "waze", "mapa", "maps", "musica", "tocar", "play", "pausar", "pause",
            "parar", "para", "stop", "continuar", "retomar", "proxima", "avancar", "pular",
            "anterior", "voltar", "silencio", "chega", "mudo", "mutar", "desmutar",
            "hora", "horas", "relogio",
            "volume", "aumentar", "diminuir",
            "demonstracao", "simulacao", "usb", "modo", "[unk]"
        ]
    """.trimIndent().replace("\n", "").replace(" ", "")

    fun start() {
        stopped = false
        errorRetryCount = 0
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            _assistantState.value = VoiceAssistantState.PERMISSION_REQUIRED
            Log.w(TAG, "Permissão RECORD_AUDIO não concedida.")
            return
        }

        _assistantState.value = VoiceAssistantState.LOADING_MODEL
        initVoskModel()
    }

    private fun initVoskModel() {
        scope.launch(ioDispatcher) {
            try {
                // 1. Tenta carregar primeiro do storage externo se os arquivos já foram copiados
                val externalModelDir = File(context.getExternalFilesDir(null), "model")
                val modelFile = File(externalModelDir, "final.mdl")
                if (modelFile.exists()) {
                    Log.i(TAG, "Carregando modelo Vosk diretamente de: ${externalModelDir.absolutePath}")
                    val loadedModel = Model(externalModelDir.absolutePath)
                    if (stopped) {
                        loadedModel.close()
                        return@launch
                    }
                    model = loadedModel
                    startListening()
                    return@launch
                }

                // 2. Tenta descompactar da pasta assets/model-pt
                StorageService.unpack(context, "model-pt", "model",
                    { loadedModel: Model ->
                        Log.i(TAG, "Modelo descompactado de assets com sucesso!")
                        if (stopped) {
                            loadedModel.close()
                            return@unpack
                        }
                        model = loadedModel
                        startListening()
                    },
                    { exception: IOException ->
                        Log.e(TAG, "Falha ao descompactar modelo Vosk de assets: ${exception.message}", exception)
                        _assistantState.value = VoiceAssistantState.ERROR
                    }
                )
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao inicializar Vosk", e)
                _assistantState.value = VoiceAssistantState.ERROR
            }
        }
    }

    fun startListening() {
        if (stopped) return
        val currentModel = model ?: run {
            start()
            return
        }
        if (recognitionJob?.isActive == true) {
            _assistantState.value = VoiceAssistantState.LISTENING
            return
        }
        _assistantState.value = VoiceAssistantState.LISTENING
        recognitionJob = scope.launch {
            try {
                speechSource.recognitionEvents(
                    model = currentModel,
                    microphonePreference = _microphonePreference.value,
                    grammar = grammarJson.takeIf { _grammarEnabled.value }
                ).collect { event ->
                    when (event) {
                        VoskSpeechEvent.ListeningStarted -> {
                            _assistantState.value = VoiceAssistantState.LISTENING
                            Log.i(TAG, "Jarvis escuta em background ativa!")
                        }
                        is VoskSpeechEvent.AudioMetrics -> {
                            _lastAudioMetrics.value = event
                            val finishedAt = playbackFinishedAtMs
                            if (finishedAt != null && event.elapsedRealtimeMs >= finishedAt) {
                                _firstAudioAfterPlaybackLatencyMs.value = event.elapsedRealtimeMs - finishedAt
                                playbackFinishedAtMs = null
                            }
                        }
                        is VoskSpeechEvent.Partial -> onPartialResult(event.hypothesisJson)
                        is VoskSpeechEvent.Result -> onResult(event.hypothesisJson)
                        is VoskSpeechEvent.FinalResult -> onFinalResult(event.hypothesisJson)
                        is VoskSpeechEvent.Error -> onError(event.exception)
                        VoskSpeechEvent.Timeout -> onTimeout()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao iniciar SpeechService", e)
                _assistantState.value = VoiceAssistantState.ERROR
            }
        }
    }

    fun stop() {
        stopped = true
        autoDismissJob?.cancel()
        autoDismissJob = null
        errorRetryJob?.cancel()
        errorRetryJob = null
        recognitionJob?.cancel()
        recognitionJob = null
        model?.close()
        model = null
        _assistantState.value = VoiceAssistantState.UNINITIALIZED
    }

    /**
     * Acionado quando o usuário clica no botão de microfone / Jarvis na tela.
     * Abre a janela de comando e aguarda a fala por até 8 segundos, reduzindo
     * automaticamente o volume da música (Audio Ducking) para escuta límpida.
     */
    fun activateListeningForCommand(withVoicePrompt: Boolean = false) {
        autoDismissJob?.cancel()
        isAwaitingCommand = true
        commandWindowExpiry = System.currentTimeMillis() + COMMAND_WINDOW_MS
        _lastRecognizedText.value = ""
        _lastRawHypothesis.value = ""
        _lastRecognitionDiagnostic.value = "listening"
        _showVisualFeedback.value = true

        // Reduz o volume da música no rádio/Spotify para o microfone escutar nitidamente
        audioAlertManager.duckAudio(true)

        if (_assistantState.value != VoiceAssistantState.LISTENING && model != null) {
            startListening()
        }

        if (withVoicePrompt) {
            audioAlertManager.promptListening()
        }

        // Agenda fechamento automático caso o usuário não fale nada
        scheduleAutoDismiss(COMMAND_WINDOW_MS)
    }

    fun openVisualAssistant() {
        activateListeningForCommand(withVoicePrompt = false)
    }

    fun dismissVisualFeedback() {
        autoDismissJob?.cancel()
        autoDismissJob = null
        _showVisualFeedback.value = false
        isAwaitingCommand = false
        audioAlertManager.duckAudio(false)
    }

    // --- RecognitionListener Callbacks ---

    override fun onPartialResult(hypothesis: String?) {
        // Bloqueia qualquer processamento se o Jarvis estiver falando
        if (audioAlertManager.isSpeaking || System.currentTimeMillis() < silenceUntilTimestamp) {
            _lastRecognitionDiagnostic.value = "post_playback_guard"
            return
        }

        hypothesis?.let {
            _lastRawHypothesis.value = it
            val text = parseJsonText(it, "partial").lowercase().trim()
            if (text.isNotBlank()) {
                _lastRecognitionDiagnostic.value = if ("[unk]" in text) "recognized_with_unknown" else "recognized_partial"
                // A interface só acompanha fala após ativação explícita.
                if (isAwaitingCommand && System.currentTimeMillis() <= commandWindowExpiry) {
                    _lastRecognizedText.value = text
                    _showVisualFeedback.value = true
                    commandWindowExpiry = System.currentTimeMillis() + COMMAND_WINDOW_MS
                    scheduleAutoDismiss(COMMAND_WINDOW_MS)
                }
            } else _lastRecognitionDiagnostic.value = "empty_partial"
        }
    }

    override fun onResult(hypothesis: String?) {
        if (audioAlertManager.isSpeaking || System.currentTimeMillis() < silenceUntilTimestamp) {
            return
        }

        hypothesis?.let {
            _lastRawHypothesis.value = it
            val text = parseJsonText(it, "text")
            if (text.isNotBlank()) {
                _lastRecognitionDiagnostic.value = if ("[unk]" in text) "recognized_with_unknown" else "recognized"
                Log.d(TAG, "Resultado STT: $text")
                handleRecognizedUtterance(text)
            } else _lastRecognitionDiagnostic.value = "empty_result"
        }
    }

    override fun onFinalResult(hypothesis: String?) {
        if (audioAlertManager.isSpeaking || System.currentTimeMillis() < silenceUntilTimestamp) {
            return
        }

        hypothesis?.let {
            _lastRawHypothesis.value = it
            val text = parseJsonText(it, "text")
            if (text.isNotBlank()) {
                _lastRecognitionDiagnostic.value = if ("[unk]" in text) "recognized_with_unknown" else "recognized_final"
                Log.d(TAG, "Resultado final STT: $text")
                handleRecognizedUtterance(text)
            } else _lastRecognitionDiagnostic.value = "empty_final_result"
        }
    }

    override fun onError(exception: java.lang.Exception?) {
        Log.e(TAG, "Erro durante reconhecimento de áudio", exception)
        recognitionJob?.cancel()
        recognitionJob = null
        if (!stopped && errorRetryCount < 3) {
            errorRetryCount++
            _assistantState.value = VoiceAssistantState.PROCESSING
            val retryDelay = 750L * errorRetryCount
            errorRetryJob?.cancel()
            errorRetryJob = scope.launch {
                delay(retryDelay)
                if (!stopped) startListening()
            }
        } else {
            _assistantState.value = VoiceAssistantState.ERROR
        }
    }

    override fun onTimeout() {
        errorRetryCount = 0
        Log.d(TAG, "Vosk timeout - reiniciando escuta contínua")
        recognitionJob?.cancel()
        recognitionJob = null
        startListening()
    }

    /**
     * Processa a frase reconhecida:
     * 1. Ignora eco ou áudio emitido pelo próprio sistema enquanto o Jarvis fala.
     * 2. Se a frase contiver a wake-word "Jarvis": abre escuta ativa ou executa o comando associado.
     * 3. Se estiver em modo aguardando comando (após toque no botão ou chamada prévia): executa o comando.
     * 4. Comandos sem wake word só são aceitos enquanto a janela foi aberta pelo botão
     *    ou por uma chamada anterior à wake word.
     * 5. Ruídos, conversas paralelas no carro ou frases não mapeadas são descartadas em silêncio.
     */
    private fun handleRecognizedUtterance(rawText: String) {
        val clean = normalizeSpeech(rawText)

        // Se o Jarvis está falando ou no buffer de silêncio, ignora sumariamente (anti-eco)
        if (audioAlertManager.isSpeaking || System.currentTimeMillis() < silenceUntilTimestamp) {
            Log.d(TAG, "Ignorado: áudio originado pelo próprio sistema (anti-eco ativo).")
            return
        }

        if (clean.isBlank() || clean == "[unk]") {
            return
        }

        // A frase de reativação precisa funcionar enquanto a voz está silenciada.
        // Nesse comando específico, "Jarvis" pode aparecer no fim da frase.
        if (clean in setOf("reativar jarvis", "ativar jarvis", "desmutar jarvis", "reativar voz")) {
            executeCommand(clean)
            return
        }

        // Verifica expiração da janela de comando por tempo
        if (isAwaitingCommand && System.currentTimeMillis() > commandWindowExpiry) {
            isAwaitingCommand = false
        }

        // CENÁRIO 1: O usuário chamou "Jarvis" ou "Ei Jarvis"
        val wakeWord = Regex("\\bjarvis\\b").find(clean)
        if (wakeWord != null) {
            val commandPart = clean.substring(wakeWord.range.last + 1).trim()
            if (commandPart.isBlank() || commandPart == "ei" || commandPart.length < 2) {
                Log.i(TAG, "Wake-word 'Jarvis' detectada. Ativando escuta interativa.")
                activateListeningForCommand(withVoicePrompt = true)
                return
            } else {
                Log.i(TAG, "Wake-word + comando combinados: '$commandPart'")
                executeCommand(commandPart)
                return
            }
        }

        // CENÁRIO 2: Estava explicitamente aguardando comando (após apertar o botão ou após "Jarvis")
        if (isAwaitingCommand) {
            isAwaitingCommand = false
            executeCommand(clean)
            return
        }

        // Somente respostas explícitas à confirmação em andamento passam sem nova chamada.
        if (commandRouter.hasPendingConfirmation() &&
            clean in setOf("sim", "nao", "confirmar", "pode fazer", "prossiga", "cancelar", "cancela")) {
            executeCommand(clean)
            return
        }

        Log.d(TAG, "Fala ignorada: assistente não foi chamado.")
    }

    private fun executeCommand(commandText: String) {
        val now = System.currentTimeMillis()
        if (commandText == lastExecutedText && now - lastExecutedAt < 1200L) {
            Log.d(TAG, "Resultado duplicado ignorado: '$commandText'")
            return
        }
        lastExecutedText = commandText
        lastExecutedAt = now
        _commandHistory.value = (_commandHistory.value + commandText).takeLast(20)
        autoDismissJob?.cancel()
        _lastRecognizedText.value = commandText
        _assistantState.value = VoiceAssistantState.PROCESSING
        _showVisualFeedback.value = true

        scope.launch {
            commandRouter.processCommand(commandText)
            if (!audioAlertManager.isSpeaking) _assistantState.value = VoiceAssistantState.LISTENING
            // Mantém o feedback visual por 5 segundos após a resposta
            scheduleAutoDismiss(5000L)
        }
    }

    private fun parseJsonText(jsonStr: String, key: String): String {
        return try {
            val obj = JSONObject(jsonStr)
            obj.optString(key, "").trim()
        } catch (e: Exception) {
            ""
        }
    }

    private fun normalizeSpeech(value: String): String = java.text.Normalizer
        .normalize(value.lowercase(java.util.Locale.getDefault()), java.text.Normalizer.Form.NFD)
        .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
        .replace("[^\\p{L}\\p{N}\\s]".toRegex(), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    /**
     * Permite testar os comandos de voz diretamente via UI / Botões de teste rápido
     */
    fun simulateVoiceCommand(commandText: String) {
        Log.i(TAG, "Simulação de comando de voz: $commandText")
        isAwaitingCommand = true
        commandWindowExpiry = System.currentTimeMillis() + COMMAND_WINDOW_MS
        handleRecognizedUtterance(commandText)
    }
}
