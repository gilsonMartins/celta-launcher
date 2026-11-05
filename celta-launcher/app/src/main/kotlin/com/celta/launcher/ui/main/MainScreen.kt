package com.celta.launcher.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.celta.launcher.model.FuelQualityStatus
import com.celta.launcher.ui.components.CeltaFront2DView
import com.celta.launcher.ui.components.DynamicVehicle3DView
import com.celta.launcher.ui.components.JarvisVoiceActiveHud
import com.celta.launcher.ui.components.LauncherDock
import com.celta.launcher.ui.components.SpeedometerCard
import com.celta.launcher.ui.components.TachometerGauge
import com.celta.launcher.ui.components.TelemetryMetricsCard
import com.celta.launcher.ui.dialogs.DtcScannerDialog
import com.celta.launcher.ui.dialogs.JarvisVoiceDialog
import com.celta.launcher.ui.dialogs.MaintenanceDialog
import com.celta.launcher.ui.dialogs.TripEconomyDialog
import com.celta.launcher.audio.VoiceAssistantState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MainScreen(
    onItemClick: ((NavKey) -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: MainScreenViewModel = viewModel()
) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val sourceMode by viewModel.sourceMode.collectAsStateWithLifecycle()
    val tripData by viewModel.tripData.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val car3DConfig by viewModel.car3DConfig.collectAsStateWithLifecycle()

    val showDtc by viewModel.showDtcDialog.collectAsStateWithLifecycle()
    val showTrip by viewModel.showTripDialog.collectAsStateWithLifecycle()
    val showMaintenance by viewModel.showMaintenanceDialog.collectAsStateWithLifecycle()
    val showVoice by viewModel.showVoiceDialog.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val lastVoiceText by viewModel.lastVoiceText.collectAsStateWithLifecycle()
    val lastAssistantResponse by viewModel.lastAssistantResponse.collectAsStateWithLifecycle()
    val showVoiceVisualFeedback by viewModel.showVoiceVisualFeedback.collectAsStateWithLifecycle()
    val headlightsOn by viewModel.headlightsOn.collectAsStateWithLifecycle()
    val hazardOn by viewModel.hazardOn.collectAsStateWithLifecycle()
    val turntableOn by viewModel.turntableOn.collectAsStateWithLifecycle()
    val activeFaults by viewModel.activeFaults.collectAsStateWithLifecycle()
    val maintenanceItems by viewModel.maintenanceItems.collectAsStateWithLifecycle()

    val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    // 1. Diálogos Interativos (Modais)
    if (showDtc) {
        DtcScannerDialog(
            faults = activeFaults,
            onClearFaults = { viewModel.clearFaults() },
            onDismiss = { viewModel.closeDtcDialog() }
        )
    }

    if (showTrip) {
        TripEconomyDialog(
            tripData = tripData,
            fuelPrice = viewModel.maintenanceManager.fuelPricePerLiter,
            onResetTrip = { viewModel.resetTrip() },
            onDismiss = { viewModel.closeTripDialog() }
        )
    }

    if (showMaintenance) {
        MaintenanceDialog(
            odometerKm = viewModel.maintenanceManager.currentOdometerKm,
            items = maintenanceItems,
            parkedLocation = viewModel.maintenanceManager.lastParkedLocation,
            onResetItem = { viewModel.resetMaintenanceItem(it) },
            onDismiss = { viewModel.closeMaintenanceDialog() }
        )
    }

    if (showVoice) {
        JarvisVoiceDialog(
            voiceState = voiceState,
            lastHeardText = lastVoiceText,
            onSendCommand = { viewModel.testVoiceCommand(it) },
            onDismiss = { viewModel.closeVoiceDialog() }
        )
    }

    // 2. Estrutura Principal Dividida em 3 Telas (Cluster | Garagem 3D | Diagnóstico)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF090B0E))
            .safeDrawingPadding()
            .padding(top = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Barra de Topo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "CELTA CLUSTER",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 1.4.sp,
                        // Toque simula a ré engatada (modo demonstração)
                        modifier = Modifier.clickable { viewModel.toggleTestReverse() }
                    )
                    Text(
                        text = "  •  ${activeTab.label}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = car3DConfig.neonColor
                    )
                    Spacer(modifier = Modifier.padding(start = 10.dp))
                    // Badge Interativo do Jarvis Voice Assistant
                    val voiceColor = when (voiceState) {
                        VoiceAssistantState.LISTENING -> Color(0xFF00E5FF)
                        VoiceAssistantState.PROCESSING -> Color(0xFFFFD600)
                        VoiceAssistantState.PERMISSION_REQUIRED, VoiceAssistantState.ERROR -> Color(0xFFFF5252)
                        else -> Color.Gray
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(Color(0x2200E5FF), RoundedCornerShape(6.dp))
                            .clickable { viewModel.openVoiceAssistant() }
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(text = "🎙️", fontSize = 11.sp)
                        Spacer(modifier = Modifier.padding(start = 4.dp))
                        Text(
                            text = if (lastVoiceText.isNotBlank()) "\"$lastVoiceText\"" else "JARVIS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = voiceColor
                        )
                    }
                }

                // Alertas Prioritários
                AnimatedVisibility(
                    visible = telemetry.isOverheatingCritical || telemetry.isOverheatingWarning || telemetry.fuelQuality == FuelQualityStatus.ADULTERATED,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val alertText = when {
                        telemetry.isOverheatingCritical -> "🚨 PERIGO: MOTOR 98°C - PARAR O CARRO"
                        telemetry.isOverheatingWarning -> "⚠️ AVISO: MOTOR AQUECENDO (95°C)"
                        telemetry.fuelQuality == FuelQualityStatus.ADULTERATED -> "⛽ ALERTA: GASOLINA ADULTERADA DETECTADA"
                        else -> ""
                    }
                    val alertBg = if (telemetry.isOverheatingCritical || telemetry.fuelQuality == FuelQualityStatus.ADULTERATED) Color(0x33FF1744) else Color(0x33FF9100)
                    val alertColor = if (telemetry.isOverheatingCritical || telemetry.fuelQuality == FuelQualityStatus.ADULTERATED) Color(0xFFFF1744) else Color(0xFFFF9100)

                    Text(
                        text = alertText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = alertColor,
                        modifier = Modifier
                            .background(alertBg, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = String.format("R$ %.2f", tripData.costReais),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00E676),
                        modifier = Modifier
                            .background(Color(0x2200E676), RoundedCornerShape(6.dp))
                            .clickable { viewModel.openTripDialog() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Spacer(modifier = Modifier.padding(start = 10.dp))
                    Text(
                        text = currentTime,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Conteúdo Central da Aba Ativa
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (activeTab) {
                    // TELA 1: CLUSTER REORGANIZADO
                    // 1) Esquerda: RPM compacto + TPS
                    // 2) Centro (Grande Destaque): Carro 3D WebGL PBR com lataria completa sincronizado com a Garagem
                    // 3) Direita: Velocímetro no topo + Grade 2x2 minimalista de sensores logo abaixo
                    AppScreenTab.CLUSTER -> {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Esquerda: RPM Menor + Acelerador
                            TachometerGauge(
                                rpm = telemetry.rpm ?: 0f,
                                throttlePercent = telemetry.displayThrottle,
                                maxRpm = 7000f,
                                modifier = Modifier.weight(0.56f)
                            )

                            // 2. Centro: Carro Celta 2010 (Vista Frontal 2D Vetorial de Alta Precisão)
                            CeltaFront2DView(
                                telemetry = telemetry,
                                config = car3DConfig,
                                headlightsOn = headlightsOn,
                                hazardOn = hazardOn,
                                turntableOn = turntableOn,
                                onOpenGarage = { viewModel.selectTab(AppScreenTab.GARAGE_3D) },
                                modifier = Modifier
                                    .weight(1.38f)
                                    .fillMaxHeight()
                            )

                            // 3. Direita: Velocímetro no Topo + Sensores Limpos em Grade 2x2
                            Column(
                                modifier = Modifier
                                    .weight(0.96f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SpeedometerCard(
                                    speed = telemetry.speed ?: 0f,
                                    gearSuggestion = calculateGear(telemetry.speed ?: 0f, telemetry.rpm ?: 0f)
                                )
                                TelemetryMetricsCard(
                                    telemetry = telemetry,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // TELA 2: GARAGEM / EDITOR 3D EM TELA CHEIA (ESTILO TESLA / BYD)
                    AppScreenTab.GARAGE_3D -> {
                        GarageEditor3DScreen(
                            telemetry = telemetry,
                            config = car3DConfig,
                            onUpdateConfig = { viewModel.updateCar3DConfig(it) },
                            onSelectPreset = { viewModel.selectCarPreset(it) },
                            onUpdateProfileNode = { idx, z, y -> viewModel.updateProfileNode(idx, z, y) }
                        )
                    }

                    // TELA 3: CENTRAL DE DIAGNÓSTICO & COMBUSTÍVEL
                    AppScreenTab.DIAGNOSTICS -> {
                        DiagnosticsFuelScreen(
                            telemetry = telemetry,
                            tripData = tripData,
                            activeFaultCount = activeFaults.size,
                            onOpenDtc = { viewModel.openDtcDialog() },
                            onOpenTrip = { viewModel.openTripDialog() },
                            onOpenMaintenance = { viewModel.openMaintenanceDialog() },
                            onTriggerOverheat = { viewModel.triggerTestOverheat() },
                            onTriggerBadFuel = { viewModel.triggerTestBadFuel() },
                            onTestVoice = { viewModel.testVoiceAlert() }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Barra Inferior Limpa com Navegação de Abas e Botão do Jarvis
            LauncherDock(
                activeTab = activeTab,
                onSelectTab = { viewModel.selectTab(it) },
                currentMode = sourceMode,
                onToggleMode = { viewModel.toggleSourceMode() },
                onOpenVoice = { viewModel.openVoiceAssistant() },
                accentColor = car3DConfig.neonColor
            )
        }

        // HUD Holográfico de Voz Ativo do Jarvis (Aparece imediatamente quando escutando ou ativado por voz)
        JarvisVoiceActiveHud(
            visible = showVoiceVisualFeedback,
            voiceState = voiceState,
            lastHeardText = lastVoiceText,
            lastAssistantResponse = lastAssistantResponse,
            onSendCommand = { viewModel.testVoiceCommand(it) },
            onDismiss = { viewModel.dismissVoiceVisualFeedback() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 54.dp)
        )
    }

    // 3. Câmera de ré em tela cheia (sobrepõe tudo enquanto a ré estiver engatada)
    if (telemetry.isReverse) {
        RearCameraScreen(modifier = Modifier.fillMaxSize())
    }
}

private fun calculateGear(speed: Float, rpm: Float): String {
    if (speed < 5f || rpm < 600f) return "N"
    val ratio = speed / (rpm / 1000f)
    return when {
        ratio in 5.0f..10.0f -> "1ª"
        ratio in 10.1f..17.0f -> "2ª"
        ratio in 17.1f..25.0f -> "3ª"
        ratio in 25.1f..35.0f -> "4ª"
        ratio > 35.0f -> "5ª"
        else -> "D"
    }
}
