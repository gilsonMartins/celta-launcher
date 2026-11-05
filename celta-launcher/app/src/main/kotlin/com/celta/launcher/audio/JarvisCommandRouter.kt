package com.celta.launcher.audio

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.util.Log
import android.view.KeyEvent
import com.celta.launcher.data.TelemetryRepository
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

/**
 * Roteador de Comandos de Voz do Jarvis.
 * Interpreta o texto falado e executa a ação correspondente (Faróis, Alerta, Telas, Telemetria, Mídia ou Hardware).
 */
class JarvisCommandRouter(
    private val context: Context,
    private val audioAlertManager: AudioAlertManager,
    private val telemetryRepository: TelemetryRepository
) {
    private val TAG = "JarvisCommandRouter"
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    var actionListener: JarvisActionListener? = null

    private val _lastAssistantResponse = MutableStateFlow("Jarvis pronto para comandos de voz.")
    val lastAssistantResponse: StateFlow<String> = _lastAssistantResponse.asStateFlow()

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

        if (pendingConfirmation != null && System.currentTimeMillis() <= confirmationExpiresAt) {
            when {
                clean == "sim" || clean.contains("confirmar") || clean.contains("pode fazer") || clean.contains("prossiga") -> {
                    val action = pendingConfirmation
                    pendingConfirmation = null
                    confirmationExpiresAt = 0L
                    action?.invoke()
                    return true
                }
                clean == "nao" || clean.contains("cancelar") || clean.contains("cancela") -> {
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

        return when {
            // --- 0. CONTROLE DO JARVIS (SILENCIAR / PARAR FALA) ---
            clean.contains("silencio") || clean.contains("cala a boca") || clean.contains("para de falar") || clean.contains("chega") -> {
                audioAlertManager.stopSpeaking()
                _lastAssistantResponse.value = "Silenciado."
                true
            }
            clean.contains("silenciar jarvis") || clean.contains("modo silencioso") || clean.contains("mutar jarvis") -> {
                audioAlertManager.setJarvisMuted(true)
                _lastAssistantResponse.value = "Jarvis no modo silencioso."
                true
            }
            clean.contains("ativar jarvis") || clean.contains("desmutar jarvis") || clean.contains("reativar jarvis") || clean.contains("falar jarvis") -> {
                audioAlertManager.setJarvisMuted(false)
                speakAndRespond("Modo de voz do Jarvis reativado, senhor.")
                true
            }

            // --- 1. FARÓIS DO CELTA (3D E FÍSICO) ---
            clean.contains("apagar faro") || clean.contains("desligar faro") -> {
                requestConfirmation("Confirma apagar os faróis?", {
                    actionListener?.onSetHeadlights(false)
                    speakAndRespond("Faróis do Celta apagados.")
                })
                true
            }
            clean.contains("farol") || clean.contains("farois") || clean.contains("acender") || clean.contains("ligar faro") -> {
                requestConfirmation("Confirma acender os faróis?", {
                    actionListener?.onSetHeadlights(true)
                    speakAndRespond("Faróis do Celta acesos!")
                })
                true
            }

            // --- 2. PISCA-ALERTA ---
            clean.contains("desligar alerta") || clean.contains("apagar alerta") || clean.contains("parar alerta") -> {
                requestConfirmation("Confirma desligar o pisca-alerta?", {
                    actionListener?.onSetHazard(false)
                    speakAndRespond("Pisca-alerta desativado.")
                })
                true
            }
            clean.contains("alerta") || clean.contains("pisca") -> {
                requestConfirmation("Confirma acionar o pisca-alerta?", {
                    actionListener?.onToggleHazard()
                    speakAndRespond("Pisca-alerta alternado.")
                })
                true
            }

            // --- 3. ROTAÇÃO 360 DO CARRO 3D ---
            clean.contains("parar giro") || clean.contains("parar 360") || clean.contains("parar rotacao") || clean.contains("desligar 360") -> {
                actionListener?.onSetTurntable(false)
                speakAndRespond("Rotação 360 pausada.")
                true
            }
            clean.contains("girar") || clean.contains("rotacao") || clean.contains("360") -> {
                requestConfirmation("Confirma iniciar a rotação 360 do carro?", {
                    actionListener?.onToggleTurntable()
                    speakAndRespond("Modo de rotação 360 alternado.")
                })
                true
            }

            // --- 4. CORES DA PINTURA DO CELTA ---
            clean.contains("azul") -> {
                actionListener?.onChangeCarColor("#00E5FF", "Azul Ciano")
                speakAndRespond("Pintura azul ciano aplicada ao Celta.")
                true
            }
            clean.contains("vermelho") -> {
                actionListener?.onChangeCarColor("#FF1744", "Vermelho Sport")
                speakAndRespond("Pintura vermelho esportivo aplicada ao Celta.")
                true
            }
            clean.contains("prata") -> {
                actionListener?.onChangeCarColor("#CFD8DC", "Prata Lunar")
                speakAndRespond("Pintura prata lunar aplicada ao Celta.")
                true
            }
            clean.contains("preto") -> {
                actionListener?.onChangeCarColor("#1E2530", "Preto Ônix")
                speakAndRespond("Pintura preto ônix aplicada ao Celta.")
                true
            }
            clean.contains("branco") -> {
                actionListener?.onChangeCarColor("#F8FAFC", "Branco Summit")
                speakAndRespond("Pintura branco summit aplicada ao Celta.")
                true
            }

            // --- 5. NAVEGAÇÃO ENTRE ABAS DO APP ---
            clean.contains("cluster") || clean.contains("painel") || clean.contains("velocimetro") -> {
                actionListener?.onSelectTab(AppScreenTab.CLUSTER)
                speakAndRespond("Exibindo painel de instrumentos Cluster.")
                true
            }
            clean.contains("garagem") || clean.contains("personalizar") || clean.contains("modificar") -> {
                actionListener?.onSelectTab(AppScreenTab.GARAGE_3D)
                speakAndRespond("Abrindo Garagem 3D do Celta.")
                true
            }
            clean.contains("diagnostico") || clean.contains("sensor") || clean.contains("sensores") -> {
                actionListener?.onSelectTab(AppScreenTab.DIAGNOSTICS)
                speakAndRespond("Abrindo central de diagnóstico e injeção.")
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
                requestConfirmation("Confirma zerar os dados da viagem?", {
                    actionListener?.onResetTrip()
                    speakAndRespond("Computador de bordo e viagem zerados.")
                })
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
                val vel = currentTelemetry.displaySpeed
                speakAndRespond("Velocidade atual: $vel quilômetros por hora.")
                true
            }
            clean.contains("rpm") || clean.contains("rotacao") -> {
                val rpm = currentTelemetry.displayRpm
                speakAndRespond("Rotação do motor em $rpm rotações por minuto.")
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

            // --- 9. CONTROLE DE MÍDIA / MÚSICA / SPOTIFY ---
            clean.contains("spotify") -> {
                speakAndRespond("Abrindo o Spotify.")
                launchApp("com.spotify.music")
                true
            }
            clean.contains("parar musica") || clean.contains("pausar musica") || clean.contains("parar midia") ||
            clean.contains("parar") || clean.contains("para") || clean.contains("pausar") || clean.contains("pause") || clean.contains("stop") -> {
                audioAlertManager.stopSpeaking()
                sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PAUSE)
                speakAndRespond("Mídia pausada.")
                true
            }
            clean.contains("continuar") || clean.contains("retomar") || clean.contains("tocar") || clean.contains("play") || clean.contains("musica") -> {
                sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY)
                speakAndRespond("Reproduzindo mídia.")
                true
            }
            clean.contains("proxima") || clean.contains("avancar") || clean.contains("pular") -> {
                sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT)
                speakAndRespond("Avançando faixa.")
                true
            }
            clean.contains("anterior") || clean.contains("voltar") -> {
                sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                speakAndRespond("Faixa anterior.")
                true
            }
            clean.contains("mutar musica") || clean.contains("mudo") || clean.contains("sem som") -> {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI)
                speakAndRespond("Som alternado.")
                true
            }

            // --- 10. HORÁRIO / RELÓGIO ---
            clean.contains("hora") || clean.contains("horas") || clean.contains("relogio") -> {
                val now = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                speakAndRespond("Agora são $now.")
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
                speakAndRespond("Modo de telemetria alternado.")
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
                clean.contains("farol") || clean.contains("farois") || clean.contains("acender") ||
                clean.contains("alerta") || clean.contains("pisca") ||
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
                clean.contains("maps") || clean.contains("spotify") || clean.contains("musica") ||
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
            speakAndRespond("Sensor de temperatura aguardando leitura da injeção.")
            return
        }

        when {
            t.isOverheatingCritical -> {
                speakAndRespond("Atenção crítica! Temperatura em $temp graus. Risco iminente de superaquecimento!")
            }
            t.isOverheatingWarning -> {
                speakAndRespond("Alerta: Motor aquecendo. Temperatura em $temp graus.")
            }
            else -> {
                speakAndRespond("Temperatura do motor em $temp graus, operando na faixa normal.")
            }
        }
    }

    private fun normalizeSpeech(value: String): String = java.text.Normalizer
        .normalize(value.lowercase(java.util.Locale.getDefault()), java.text.Normalizer.Form.NFD)
        .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun requestConfirmation(prompt: String, action: () -> Unit): Boolean {
        pendingConfirmation = action
        confirmationExpiresAt = System.currentTimeMillis() + 7_000L
        speakAndRespond("$prompt Diga sim para confirmar ou não para cancelar.")
        return true
    }

    private fun handleBatteryQuery(t: VehicleTelemetry) {
        val volt = t.displayVoltage
        if (volt <= 0f) {
            speakAndRespond("Aguardando leitura de tensão do alternador.")
            return
        }

        val formatted = String.format(java.util.Locale.US, "%.1f", volt)
        when {
            volt < 12.0f -> {
                speakAndRespond("Atenção: Tensão da bateria baixa, em $formatted volts. Verifique a carga.")
            }
            volt in 13.5f..14.6f -> {
                speakAndRespond("Bateria e alternador normais, em $formatted volts.")
            }
            volt > 15.0f -> {
                speakAndRespond("Aviso: Sobretensão no alternador, em $formatted volts.")
            }
            else -> {
                speakAndRespond("Tensão da bateria em $formatted volts.")
            }
        }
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
        speakAndRespond("Relatório dos sistemas: Motor a $rpm RPM, temperatura $temp graus, bateria em $volt volts.")
    }

    private fun launchApp(packageName: String) {
        try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } else {
                speakAndRespond("Aplicativo não instalado na central.")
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
