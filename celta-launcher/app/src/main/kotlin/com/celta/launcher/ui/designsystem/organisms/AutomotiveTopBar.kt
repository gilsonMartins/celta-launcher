package com.celta.launcher.ui.designsystem.organisms

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celta.launcher.R
import com.celta.launcher.ui.designsystem.molecules.TelemetryMetricCell
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import java.util.Locale

@Composable
fun AutomotiveTopBar(
    statusText: String,
    statusColor: Color,
    coolantTempC: Float?,
    isOverheating: Boolean,
    voltageV: Float?,
    isBatteryLow: Boolean,
    onLogoClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) AutomotiveSpacing.sm else AutomotiveSpacing.md)
    ) {
        // Logo do Launcher
        Image(
            painter = painterResource(R.drawable.smart_brand),
            contentDescription = "CarLauncher Início",
            colorFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                0.35f, 0.35f, 0.30f, 0f, 0f,
                0.10f, 0.80f, 0.10f, 0f, 0f,
                0.10f, 0.80f, 0.10f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            ))),
            modifier = Modifier
                .size(if (compact) 36.dp else 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onLogoClick)
        )

        // Nome da Aplicação
        Text(
            text = "CarLauncher",
            color = AutomotiveColors.TextPrimary,
            fontSize = if (compact) 18.sp else 24.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )

        // Status da Conexão ECU / Demonstração
        Text(
            text = statusText,
            color = statusColor,
            fontSize = if (compact) 11.sp else 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        // Métrica de Temperatura
        TelemetryMetricCell(
            icon = Icons.Rounded.DeviceThermostat,
            label = "Motor",
            value = coolantTempC?.let { "${it.toInt()}°" } ?: "—°",
            unit = "C",
            compact = compact,
            alertState = isOverheating
        )

        // Métrica de Voltagem
        TelemetryMetricCell(
            icon = Icons.Rounded.BatteryStd,
            label = "Bateria",
            value = voltageV?.let { String.format(Locale.forLanguageTag("pt-BR"), "%.1f", it) } ?: "—",
            unit = "V",
            compact = compact,
            alertState = isBatteryLow
        )
    }
}
