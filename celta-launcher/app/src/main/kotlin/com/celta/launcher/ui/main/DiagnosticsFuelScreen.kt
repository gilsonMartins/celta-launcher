package com.celta.launcher.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.celta.launcher.ui.theme.color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celta.launcher.data.TripData
import com.celta.launcher.model.VehicleTelemetry

@Composable
fun DiagnosticsFuelScreen(
    telemetry: VehicleTelemetry,
    tripData: TripData,
    activeFaultCount: Int,
    onOpenDtc: () -> Unit,
    onOpenTrip: () -> Unit,
    onOpenMaintenance: () -> Unit,
    onTriggerOverheat: () -> Unit,
    onTriggerBadFuel: () -> Unit,
    onTriggerStaleReading: () -> Unit,
    onTriggerNoResponse: () -> Unit,
    onExportDiagnostics: () -> Unit,
    onTestVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // CARD 1: LABORATÓRIO DE COMBUSTÍVEL & MISTURA (LTFT / AFR)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF121620))
                .border(1.dp, telemetry.fuelQuality.color.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "⛽ QUALIDADE DO COMBUSTÍVEL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF00E5FF)
                )
                Text(
                    text = telemetry.fuelQuality.label,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = telemetry.fuelQuality.color
                )
                Text(
                    text = telemetry.fuelQuality.description,
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8)
                )
            }

            // Barra de Saúde da Gasolina
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Saúde da Mistura", fontSize = 10.sp, color = Color(0xFFCBD5E1))
                    Text(
                        "${telemetry.fuelHealthPercent}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = telemetry.fuelQuality.color
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF1E2636))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(telemetry.fuelHealthPercent / 100f)
                            .fillMaxHeight()
                            .background(telemetry.fuelQuality.color)
                    )
                }
            }

            // Métricas Técnicas da Sonda Lambda / ECU Multec
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SensorMetricRow("Ajuste Longo Prazo (LTFT)", String.format("%+.1f%%", telemetry.displayLtft), telemetry.fuelQuality.color)
                SensorMetricRow("Ajuste Curto Prazo (STFT)", String.format("%+.1f%%", telemetry.stft ?: 0f), Color(0xFF38BDF8))
                SensorMetricRow("Relação Ar/Combustível (AFR)", String.format("%.1f:1", telemetry.displayAfr), Color(0xFFE2E8F0))
                SensorMetricRow("Consumo Instantâneo", String.format("%.1f km/L", telemetry.estimatedConsumptionKmPerL), Color(0xFF00E676))
            }
        }

        // CARD 2: SAÚDE DO MOTOR VHC-E & PROTEÇÃO SALVA-CABEÇOTE
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF121620))
                .border(
                    1.dp,
                    if (telemetry.isOverheating) Color(0xFFFF1744) else Color(0xFF232B3A),
                    RoundedCornerShape(16.dp)
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "🌡️ MOTOR VHC-E & ELÉTRICA",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF00E5FF)
                )
                val tempColor = when {
                    telemetry.isOverheatingCritical -> Color(0xFFFF1744)
                    telemetry.isOverheatingWarning -> Color(0xFFFF9100)
                    else -> Color(0xFF00E676)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "${telemetry.displayCoolant}°C",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = tempColor
                    )
                    Text(
                        text = if (telemetry.isOverheating) "ALERTA TÉRMICO!" else "NORMAL (82-92°C)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = tempColor
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                SensorMetricRow(
                    "Bateria / Alternador (ATRV)",
                    String.format("%.1f V", telemetry.displayVoltage),
                    if (telemetry.isBatteryLow) Color(0xFFFF1744) else Color(0xFF00E676)
                )
                SensorMetricRow(
                    "Posição Borboleta (TPS)",
                    String.format("%.0f%%", telemetry.displayThrottle),
                    Color(0xFF00E5FF)
                )
                SensorMetricRow(
                    "Avanço de Ignição",
                    String.format("%.1f°", telemetry.timing ?: 12f),
                    Color(0xFFE2E8F0)
                )
                SensorMetricRow(
                    "Temp. Ar Admissão (IAT)",
                    String.format("%.0f°C", telemetry.iat ?: 34f),
                    Color(0xFF94A3B8)
                )
                SensorMetricRow(
                    "Custo Acumulado Viagem",
                    String.format("R$ %.2f (%.1f km)", tripData.costReais, tripData.distanceKm),
                    Color(0xFF00E676)
                )
            }
        }

        // CARD 3: CENTRAL DE FERRAMENTAS OBD2 & SIMULAÇÃO DE BANCADA
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF121620))
                .border(1.dp, Color(0xFF232B3A), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "⚡ CENTRAL OBD2 & TESTES",
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF00E5FF)
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DiagActionButton(
                    title = "Scanner de Falhas DTC ($activeFaultCount)",
                    subtitle = "Ler e apagar erros da injeção ISO 9141-2",
                    accentColor = Color(0xFFFFEA00),
                    onClick = onOpenDtc
                )
                DiagActionButton(
                    title = "Computador de Viagem R$",
                    subtitle = "Consumo, distância e custo em reais",
                    accentColor = Color(0xFF00E676),
                    onClick = onOpenTrip
                )
                DiagActionButton(
                    title = "Plano de Revisões & Odômetro",
                    subtitle = "Correia, óleo, filtro e GPS estacionado",
                    accentColor = Color(0xFF00E5FF),
                    onClick = onOpenMaintenance
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Botões de Simulação Rápida
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SmallSimButton(
                    label = "🔥 Simular 98°C",
                    color = Color(0xFFFF1744),
                    modifier = Modifier.weight(1f),
                    onClick = onTriggerOverheat
                )
                SmallSimButton(
                    label = "⛽ Gas. Ruim",
                    color = Color(0xFFFF9100),
                    modifier = Modifier.weight(1f),
                    onClick = onTriggerBadFuel
                )
                SmallSimButton(
                    label = "🔊 Voz",
                    color = Color(0xFF00E5FF),
                    modifier = Modifier.weight(0.75f),
                    onClick = onTestVoice
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SmallSimButton("🕒 Leitura antiga", Color(0xFFFFC107), Modifier.weight(1f), onTriggerStaleReading)
                SmallSimButton("⚠️ Sem resposta", Color(0xFFFF5252), Modifier.weight(1f), onTriggerNoResponse)
                SmallSimButton("📋 Exportar log", Color(0xFF80CBC4), Modifier.weight(1f), onExportDiagnostics)
            }
        }
    }
}

@Composable
private fun SensorMetricRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF181E2C))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 9.sp, color = Color(0xFF94A3B8))
        Text(
            text = value,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = valueColor
        )
    }
}

@Composable
private fun DiagActionButton(
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF19202E))
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(text = title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text(text = subtitle, fontSize = 8.sp, color = Color(0xFF94A3B8))
    }
}

@Composable
private fun SmallSimButton(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = color)
    }
}
