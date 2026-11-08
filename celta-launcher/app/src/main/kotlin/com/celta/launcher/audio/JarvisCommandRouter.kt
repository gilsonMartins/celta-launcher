package com.celta.launcher.audio

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.util.Log
import android.view.KeyEvent
import com.celta.launcher.domain.TelemetryRepository
import com.celta.launcher.model.VehicleTelemetry
import com.celta.launcher.ui.main.AppScreenTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Interface de ações no veículo e na interface que o Jarvis pode disparar.
 */
interface JarvisActionListener {
    fun onSetHeadlights(enabled: Boolean)
    fun onToggleHeadlights()
    fun onSetHazard(enabled: Boolean)
    fun onToggleHazard()
    fun onSetTurntable(enabled: Boolean)
    fun onToggleTurntable()
    fun onSelectTab(tab: AppScreenTab)
    fun onOpenDtcDialog()
    fun onOpenTripDialog()
    fun onOpenMaintenanceDialog()
    fun onClearFaults()
    fun onResetTrip()
    fun onChangeCarColor(hexColor: String, colorName: String)
    fun onToggleSourceMode()
}

/** Intenções explícitas para migração gradual das regras por substring. */
private enum class JarvisIntent {
    TURNTABLE_ON, TURNTABLE_OFF, MEDIA_PLAY, MEDIA_PAUSE
}

/**
 * Roteador de Comandos de Voz do Jarvis.
 * Interpreta o texto falado e executa a ação correspondente (Faróis, Alerta, Telas, Telemetria, Mídia ou Hardware).
 */
class JarvisCommandRouter(
    private val context: Context,
    private val audioAlertManager: AudioAlertManager,
    private val telemetryRepository: TelemetryRepository,
    private val musicPlayer: LocalMusicPlayer
) {
    private val TAG = "JarvisCommandRouter"
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    var actionListener: JarvisActionListener? = null

    private val _lastAssistantResponse = MutableStateFlow("Jarvis pronto para comandos de voz.")
    val lastAssistantResponse: StateFlow<String> = _lastAssistantResponse.asStateFlow()

    fun hasPendingConfirmation(): Boolean =
        pendingConfirmation != null && System.currentTimeMillis() <= confirmationExpiresAt

    private var pendingConfirmation: (() -> Unit)? = null
    private var confirmationExpiresAt = 0L

    private fun speakAndRespond(text: String) {
        _lastAssistantResponse.value = text
        audioAlertManager.speak(text)
    }

    /**
     * Processa a frase reconhecida pelo Vosk STT.
     * Retorna true se um comando foi reconhecido e executado.
     */
    fun processCommand(recognizedText: String): Boolean {
        val clean = normalizeSpeech(recognizedText)
        Log.i(TAG, "Processando comando de voz: '$clean'")

        if (clean.isBlank()) return false

        // Não redirecionar antigos comandos de luzes para outra ação por engano.
        if (Regex("\\b(farol|farois|pisca)\\b").containsMatchIn(clean) ||
            Regex("\\b(ligar|liga|desligar|desliga|acender|apagar) alerta\\b").containsMatchIn(clean)) {
            speakAndRespond("O controle de faróis e pisca-alerta por voz não está disponível.")
            return false
        }

        if (pendingConfirmation != null && System.currentTimeMillis() <= confirmationExpiresAt) {
            when {
                clean == "sim" || (clean.contains("confirmar") && !clean.contains("nao")) || clean.contains("pode fazer") || clean.contains("prossiga") -> {
                    val action = pendingConfirmation
                    pendingConfirmation = null
                    confirmationExpiresAt = 0L
                    action?.invoke()
                    return true
                }
                clean == "nao" || clean.contains("nao confirmar") || clean.contains("cancelar") || clean.contains("cancela") -> {
                    pendingConfirmation = null
                    confirmationExpiresAt = 0L
                    speakAndRespond("Ação cancelada.")
                    return true
                }
            }
        } else if (pendingConfirmation != null) {
            pendingConfirmation = null
            confirmationExpiresAt = 0L
        }

        val currentTelemetry = telemetryRepository.telemetry.value
        val parsedIntent = parseIntent(clean)

        return when {
            // --- 0. CONTROLE DO JARVIS (SILENCIAR / PARAR FALA) ---
            clean.contains("silencio") || clean.contains("cala a boca") || clean.contains("para de falar") || clean.contains("chega") -> {
                audioAlertManager.stopSpeaking()
                _lastAssistantResponse.value = "Silenciado."
                true
            }
            clean.contains("silenciar jarvis") || clean.contains("modo silencioso") || clean.contains("mutar jarvis") -> {
                speakAndRespond("Jarvis no modo silencioso.")
                audioAlertManager.setJarvisMuted(true)
                true
            }
            clean.contains("ativar jarvis") || clean.contains("desmutar jarvis") || clean.contains("reativar jarvis") || clean.contains("falar jarvis") -> {
                audioAlertManager.setJarvisMuted(false)
                speakAndRespond("Modo de voz do Jarvis reativado, senhor.")
                true
            }

            // --- 3. ROTAÇÃO 360 DO CARRO 3D (Descontinuada) ---
            parsedIntent == JarvisIntent.TURNTABLE_OFF || clean.contains("parar giro") || clean.contains("parar 360") || clean.contains("parar rotacao") || clean.contains("desligar 360") -> {
                speakAndRespond("A visualização 3D do veículo não está disponível nesta versão.")
                true
            }
            parsedIntent == JarvisIntent.TURNTABLE_ON || clean.contains("girar") || clean.contains("360") -> {
                speakAndRespond("A visualização 3D do veículo não está disponível nesta versão.")
                true
            }

            // --- 4. CORES DA PINTURA DO CELTA (Descontinuadas) ---
            clean.contains("azul") || clean.contains("vermelho") || clean.contains("prata") || clean.contains("preto") || clean.contains("branco") -> {
                speakAndRespond("A visualização 3D do veículo não está disponível nesta versão.")
                true
            }

            // --- 5. NAVEGAÇÃO ENTRE ABAS DO APP ---
            clean.contains("cluster") || clean.contains("painel") || clean.contains("velocimetro") -> {
                actionListener?.onSelectTab(AppScreenTab.CLUSTER)
                speakAndRespond("Abrindo o painel de instrumentos.")
                true
            }
            clean.contains("garagem") || clean.contains("abrir veiculo") || clean.contains("informacoes do veiculo") -> {
                actionListener?.onSelectTab(AppScreenTab.GARAGE_3D)
                speakAndRespond("Abrindo informações do veículo.")
                true
            }
            clean.contains("diagnostico") || clean.contains("sensor") || clean.contains("sensores") -> {
                actionListener?.onSelectTab(AppScreenTab.DIAGNOSTICS)
                speakAndRespond("Abrindo a central de diagnóstico.")
                true
            }

            // --- 6. DIÁLOGOS E LEITURAS ESPECÍFICAS ---
            clean.contains("limpar falha") || clean.contains("apagar erro") || clean.contains("apagar falha") -> {
                requestConfirmation("Confirma apagar os códigos de falha?", {
                    actionListener?.onClearFaults()
                    speakAndRespond("Códigos de falhas apagados com sucesso.")
                })
                true
            }
            clean.contains("zerar viagem") || clean.contains("resetar viagem") -> {
                pendingConfirmation = {
                    actionListener?.onResetTrip()
                    speakAndRespond("Dados da viagem zerados.")
                }
                confirmationExpiresAt = System.currentTimeMillis() + 20_000L
                speakAndRespond("Confirma zerar os dados da viagem? Diga sim ou não.")
                true
            }
            clean.contains("falha") || clean.contains("dtc") || clean.contains("scanner") || clean.contains("escanear") -> {
                actionListener?.onOpenDtcDialog()
                speakAndRespond("Abrindo varredura de códigos DTC.")
                true
            }
            clean.contains("viagem") || clean.contains("consumo") || clean.contains("gasto") -> {
                actionListener?.onOpenTripDialog()
                speakAndRespond("Abrindo relatório de consumo de viagem.")
                true
            }
            clean.contains("manutencao") || clean.contains("revisao") || clean.contains("oleo") -> {
                actionListener?.onOpenMaintenanceDialog()
                speakAndRespond("Abrindo plano de manutenção preventiva.")
                true
            }

            // --- 7. TELEMETRIA / SENSORES DO CELTA (OBD2) ---
            clean.contains("velocidade") || clean.contains("km") -> {
                val vel = currentTelemetry.speed
                if (vel == null) {
                    _lastAssistantResponse.value = "Velocidade indisponível."
                } else {
                    _lastAssistantResponse.value = "Velocidade atual: ${vel.toInt()} quilômetros por hora."
                }
                audioAlertManager.speakSpeed(vel)
                true
            }
            clean.contains("rpm") || clean.contains("rotacao") -> {
                val rpm = currentTelemetry.rpm
                if (rpm == null) {
                    _lastAssistantResponse.value = "Rotação do motor indisponível."
                } else {
                    _lastAssistantResponse.value = "Rotação do motor em ${rpm.toInt()} rotações por minuto."
                }
                audioAlertManager.speakRpm(rpm)
                true
            }
            clean.contains("temperatura") || clean.contains("motor") -> {
                handleTemperatureQuery(currentTelemetry)
                true
            }
            clean.contains("bateria") || clean.contains("voltagem") || clean.contains("tensao") || clean.contains("alternador") -> {
                handleBatteryQuery(currentTelemetry)
                true
            }
            clean.contains("combustivel") || clean.contains("gasolina") || clean.contains("etanol") -> {
                handleFuelQuery(currentTelemetry)
                true
            }
            clean.contains("status") || clean.contains("geral") || clean.contains("relatorio") -> {
                handleFullStatusQuery(currentTelemetry)
                true
            }

            // --- 8. NAVEGAÇÃO EXTERNA / GPS ---
            clean.contains("waze") -> {
                speakAndRespond("Abrindo o Waze.")
                launchApp("com.waze")
                true
            }
            clean.contains("mapa") || clean.contains("maps") -> {
                speakAndRespond("Iniciando Google Maps.")
                launchApp("com.google.android.apps.maps")
                true
            }

            // --- 9. CONTROLE DO PLAYER LOCAL ---
            clean == "musica" || clean.contains("abrir musica") -> {
                musicPlayer.playCurrentOrFirst()
                speakAndRespond("Reproduzindo música do celular por Bluetooth.")
                true
            }
            parsedIntent == JarvisIntent.MEDIA_PAUSE || clean.contains("parar musica") || clean.contains("pausar musica") || clean.contains("parar midia") ||
            clean == "parar" || clean == "para" || clean == "pausar" || clean == "pause" || clean == "stop" -> {
                audioAlertManager.stopSpeaking()
                musicPlayer.pause()
                speakAndRespond("Música pausada.")
                true
            }
            parsedIntent == JarvisIntent.MEDIA_PLAY || clean.contains("continuar") || clean.contains("retomar") || clean.contains("tocar") || clean.contains("play") || clean.contains("musica") -> {
                musicPlayer.playCurrentOrFirst()
                speakAndRespond("Reproduzindo música do celular por Bluetooth.")
                true
            }
            clean.contains("proxima") || clean.contains("avancar") || clean.contains("pular") -> {
                musicPlayer.next()
                speakAndRespond("Avançando para a próxima faixa.")
                true
            }
            clean.contains("anterior") || clean.contains("voltar") -> {
                musicPlayer.previous()
                speakAndRespond("Retornando à faixa anterior.")
                true
            }
            clean.contains("mutar musica") || clean.contains("mudo") || clean.contains("sem som") -> {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI)
                speakAndRespond("Som alternado.")
                true
            }

            // --- 10. HORÁRIO / RELÓGIO ---
            clean.contains("hora") || clean.contains("horas") || clean.contains("relogio") -> {
                val cal = java.util.Calendar.getInstance()
                val now = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(cal.time)
                _lastAssistantResponse.value = "Agora são $now."
                audioAlertManager.speakTime(cal)
                true
            }

            // --- 11. VOLUME DO SOM ---
            clean.contains("aumentar") && clean.contains("volume") -> {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                speakAndRespond("Volume aumentado.")
                true
            }
            clean.contains("diminuir") && clean.contains("volume") -> {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                speakAndRespond("Volume reduzido.")
                true
            }

            // --- 12. MODO DE SIMULAÇÃO / DEMO / USB ---
            clean.contains("demonstracao") || clean.contains("simulacao") || clean.contains("usb") || clean.contains("modo") -> {
                actionListener?.onToggleSourceMode()
                true
            }

            else -> {
                Log.d(TAG, "Nenhum comando mapeado para: '$clean'")
                _lastAssistantResponse.value = "Comando não reconhecido."
                false
            }
        }
    }

    /**
     * Verifica rapidamente se a frase falada contém uma intenção válida para o veículo.
     */
    fun isKnownCommand(text: String): Boolean {
        val clean = normalizeSpeech(text)
        if (clean.isBlank() || clean == "[unk]") return false
        return clean.contains("silencio") || clean.contains("cala a boca") || clean.contains("para de falar") ||
                clean.contains("chega") || clean.contains("silenciar") || clean.contains("mutar") ||
                clean.contains("desmutar") || clean.contains("reativar") ||
                clean.contains("girar") || clean.contains("360") ||
                clean.contains("azul") || clean.contains("vermelho") || clean.contains("prata") ||
                clean.contains("preto") || clean.contains("branco") ||
                clean.contains("cluster") || clean.contains("painel") || clean.contains("velocimetro") ||
                clean.contains("garagem") || clean.contains("diagnostico") || clean.contains("sensor") ||
                clean.contains("sensores") || clean.contains("falha") || clean.contains("falhas") ||
                clean.contains("dtc") || clean.contains("scanner") || clean.contains("escanear") ||
                clean.contains("limpar") || clean.contains("apagar") || clean.contains("desligar") ||
                clean.contains("viagem") || clean.contains("consumo") || clean.contains("gasto") ||
                clean.contains("zerar") || clean.contains("resetar") || clean.contains("manutencao") ||
                clean.contains("revisao") || clean.contains("oleo") || clean.contains("velocidade") ||
                clean.contains("km") || clean.contains("rpm") || clean.contains("rotacao") ||
                clean.contains("temperatura") || clean.contains("motor") ||
                clean.contains("bateria") || clean.contains("voltagem") || clean.contains("tensao") ||
                clean.contains("alternador") || clean.contains("combustivel") || clean.contains("gasolina") ||
                clean.contains("etanol") || clean.contains("status") || clean.contains("geral") ||
                clean.contains("relatorio") || clean.contains("waze") || clean.contains("mapa") ||
                clean.contains("maps") || clean.contains("musica") ||
                clean.contains("tocar") || clean.contains("play") || clean.contains("pausar") ||
                clean.contains("pause") || clean.contains("parar") || clean.contains("para") ||
                clean.contains("stop") || clean.contains("continuar") || clean.contains("retomar") ||
                clean.contains("proxima") || clean.contains("avancar") || clean.contains("pular") ||
                clean.contains("anterior") || clean.contains("voltar") || clean.contains("volume") ||
                clean.contains("mudo") || clean.contains("sem som") || clean.contains("hora") ||
                clean.contains("horas") || clean.contains("relogio") || clean.contains("aumentar") ||
                clean.contains("diminuir") || clean.contains("demonstracao") || clean.contains("simulacao") ||
                clean.contains("usb") || clean.contains("modo") || clean.contains("jarvis")
    }

    private fun handleTemperatureQuery(t: VehicleTelemetry) {
        val temp = t.displayCoolant
        if (temp <= 0) {
            val resp = "Sensor de temperatura aguardando leitura da injeção."
            _lastAssistantResponse.value = resp
            audioAlertManager.speak(resp)
            return
        }

        when {
            t.isOverheatingCritical -> {
                _lastAssistantResponse.value = "Atenção crítica! Temperatura em $temp graus. Risco iminente de superaquecimento!"
                audioAlertManager.speakTemperature(temp.toFloat(), isOverheatingCritical = true)
            }
            t.isOverheatingWarning -> {
                _lastAssistantResponse.value = "Alerta: Motor aquecendo. Temperatura em $temp graus."
                audioAlertManager.speakTemperature(temp.toFloat(), isOverheatingWarning = true)
            }
            else -> {
                _lastAssistantResponse.value = "Temperatura do motor em $temp graus, operando na faixa normal."
                audioAlertManager.speakTemperature(temp.toFloat())
            }
        }
    }

    private fun normalizeSpeech(value: String): String = java.text.Normalizer
        .normalize(value.lowercase(java.util.Locale.getDefault()), java.text.Normalizer.Form.NFD)
        .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
        .replace("[^\\p{L}\\p{N}\\s]".toRegex(), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    /** Parser estrito para frases ambíguas; o roteamento legado permanece como fallback. */
    private fun parseIntent(clean: String): JarvisIntent? {
        fun starts(vararg phrases: String) = phrases.any { clean == it || clean.startsWith("$it ") }
        return when {
            starts("parar giro", "parar 360", "parar rotacao", "desligar 360") -> JarvisIntent.TURNTABLE_OFF
            starts("iniciar giro", "iniciar rotacao") || clean == "girar" || clean == "360" -> JarvisIntent.TURNTABLE_ON
            starts("parar musica", "pausar musica", "parar midia", "pausar midia") -> JarvisIntent.MEDIA_PAUSE
            starts("continuar musica", "retomar musica", "tocar musica", "play musica") -> JarvisIntent.MEDIA_PLAY
            else -> null
        }
    }

    private fun requestConfirmation(prompt: String, action: () -> Unit): Boolean {
        pendingConfirmation = action
        confirmationExpiresAt = System.currentTimeMillis() + 20_000L
        speakAndRespond("$prompt Diga sim para confirmar ou não para cancelar.")
        return true
    }

    private fun handleBatteryQuery(t: VehicleTelemetry) {
        val volt = t.displayVoltage
        if (volt <= 0f) {
            val resp = "Aguardando leitura de tensão do alternador."
            _lastAssistantResponse.value = resp
            audioAlertManager.speak(resp)
            return
        }

        val formatted = String.format(java.util.Locale.US, "%.1f", volt)
        when {
            volt < 12.0f -> {
                _lastAssistantResponse.value = "Atenção: Tensão da bateria baixa, em $formatted volts. Verifique a carga."
            }
            volt in 13.5f..14.6f -> {
                _lastAssistantResponse.value = "Bateria e alternador normais, em $formatted volts."
            }
            volt > 15.0f -> {
                _lastAssistantResponse.value = "Aviso: Sobretensão no alternador, em $formatted volts."
            }
            else -> {
                _lastAssistantResponse.value = "Tensão da bateria em $formatted volts."
            }
        }
        audioAlertManager.speakVoltage(volt)
    }

    private fun handleFuelQuery(t: VehicleTelemetry) {
        val quality = t.fuelQuality.label
        val health = t.fuelHealthPercent
        speakAndRespond("Combustível analisado: $quality, índice de qualidade em $health por cento.")
    }

    private fun handleFullStatusQuery(t: VehicleTelemetry) {
        val temp = t.displayCoolant
        val volt = String.format(java.util.Locale.US, "%.1f", t.displayVoltage)
        val rpm = t.displayRpm
        _lastAssistantResponse.value = "Relatório dos sistemas: Motor a $rpm RPM, temperatura $temp graus, bateria em $volt volts."
        audioAlertManager.speakFullReport(t.rpm, temp.toFloat(), t.displayVoltage)
    }

    private fun launchApp(packageName: String) {
        try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } else {
                speakAndRespond("O aplicativo solicitado não está instalado.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao abrir aplicativo $packageName", e)
        }
    }

    private fun sendMediaKeyEvent(keyCode: Int) {
        try {
            val eventDown = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
            val eventUp = KeyEvent(KeyEvent.ACTION_UP, keyCode)
            audioManager.dispatchMediaKeyEvent(eventDown)
            audioManager.dispatchMediaKeyEvent(eventUp)
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao enviar evento de mídia $keyCode", e)
        }
    }
}
