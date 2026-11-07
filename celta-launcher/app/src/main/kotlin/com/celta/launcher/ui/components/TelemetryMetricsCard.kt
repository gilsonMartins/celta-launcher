package com.celta.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.celta.launcher.model.VehicleTelemetry

@Composable
fun TelemetryMetricsCard(
    telemetry: VehicleTelemetry,
    modifier: Modifier = Modifier
) {
    val coolant = telemetry.displayCoolant
    val (coolantColor, tempStatus) = when {
        telemetry.isOverheatingCritical -> Color(0xFFFF1744) to "CRÍTICO"
        telemetry.isOverheatingWarning -> Color(0xFFFF9100) to "ATENÇÃO"
        coolant >= 75 -> Color(0xFF00E676) to "NORMAL"
        else -> Color(0xFF38BDF8) to "FRIO"
    }

    val fuelQuality = telemetry.fuelQuality
    val volt = telemetry.displayVoltage
    val voltColor = when {
        volt >= 13.5f -> Color(0xFF00E676)
        volt >= 12.0f -> Color(0xFFFF9100)
        else -> Color(0xFFFF1744)
    }
    val kmPerL = telemetry.estimatedConsumptionKmPerL

    // Grade 2x2 minimalista e limpa logo abaixo do velocímetro
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CleanMetricTile(
                title = "MOTOR",
                value = if (coolant > 0) "${coolant}°C" else "--",
                badge = tempStatus,
                accentColor = coolantColor,
                modifier = Modifier.weight(1f)
            )
            CleanMetricTile(
                title = "GASOLINA",
                value = "${telemetry.fuelHealthPercent}%",
                badge = if (telemetry.fuelHealthPercent >= 80) "BOA" else "ALERTA",
                accentColor = fuelQuality.color,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CleanMetricTile(
                title = "BATERIA",
                value = String.format("%.1fV", volt),
                badge = if (volt >= 13.5f) "CARGA" else "OK",
                accentColor = voltColor,
                modifier = Modifier.weight(1f)
            )
            CleanMetricTile(
                title = "CONSUMO",
                value = if (kmPerL > 0) String.format("%.1f", kmPerL) else "--",
                badge = "km/L",
                accentColor = Color(0xFF00E5FF),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CleanMetricTile(
    title: String,
    value: String,
    badge: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF11151E))
            .border(1.dp, Color(0xFF1F2737), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8E99A8)
            )
            Text(
                text = badge,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                modifier = Modifier
                    .background(accentColor.copy(alpha = 0.14f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }

        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            color = Color.White
        )
    }
}
