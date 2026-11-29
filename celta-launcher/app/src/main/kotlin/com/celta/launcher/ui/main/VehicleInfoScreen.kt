package com.celta.launcher.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.celta.launcher.model.VehicleTelemetry
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIconSize
import com.celta.launcher.ui.designsystem.atoms.MetricText
import com.celta.launcher.ui.designsystem.atoms.StatusIndicatorDot
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography
import java.util.Locale
import kotlin.math.abs

@Composable
fun VehicleInfoScreen(
    telemetry: VehicleTelemetry,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AutomotiveColors.Background)
            .padding(AutomotiveSpacing.sm)
    ) {
        val isLandscape = maxWidth > maxHeight
        val reading = if (telemetry.hasFreshReading()) telemetry else VehicleTelemetry(status = telemetry.status)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.md)
        ) {
            // Header com status da conexão
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AutomotiveColors.Surface)
                    .border(1.dp, AutomotiveColors.BorderSubtle, RoundedCornerShape(16.dp))
                    .padding(horizontal = AutomotiveSpacing.md, vertical = AutomotiveSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm)
                ) {
                    AutomotiveIcon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = "Veículo",
                        tint = AutomotiveColors.Mint,
                        size = AutomotiveIconSize.STANDARD
                    )
                    Text(
                        text = "Chevrolet Celta VHC-E 1.0",
                        style = AutomotiveTypography.TitleMedium
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)
                ) {
                    StatusIndicatorDot(
                        color = if (telemetry.status == "ok" && telemetry.hasFreshReading()) AutomotiveColors.Mint else AutomotiveColors.Amber
                    )
                    Text(
                        text = when {
                            telemetry.status == "demo" -> "Modo Demonstração"
                            !telemetry.hasAnyReading -> "Aguardando Leitura"
                            telemetry.hasFreshReading() -> "ECU Conectada"
                            else -> "Leitura Antiga"
                        },
                        style = AutomotiveTypography.BodySmall,
                        color = AutomotiveColors.TextSecondary
                    )
                }
            }

            if (isLandscape) {
                // Layout em 2 colunas para Paisagem (Landscape / Widescreen)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.md)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.md)
                    ) {
                        EngineHealthCard(reading)
                        InjectionCard(reading)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.md)
                    ) {
                        ElectricalHealthCard(reading)
                        SensorsSummaryCard(reading)
                    }
                }
            } else {
                // Layout em 1 coluna para Retrato (Smartphone Vertical)
                EngineHealthCard(reading)
                ElectricalHealthCard(reading)
                InjectionCard(reading)
                SensorsSummaryCard(reading)
            }
        }
    }
}

@Composable
private fun EngineHealthCard(telemetry: VehicleTelemetry) {
    val tempColor = when {
        telemetry.isOverheatingCritical -> AutomotiveColors.Red
        telemetry.isOverheatingWarning -> AutomotiveColors.Amber
        else -> AutomotiveColors.Mint
    }

    InfoSectionCard(
        title = "Motor VHC-E & Arrefecimento",
        icon = Icons.Rounded.Speed,
        accentColor = tempColor
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (telemetry.coolant == null) "Temperatura indisponível" else if (telemetry.isOverheating) "ALERTA: SUPERAQUECIMENTO!" else "Temperatura recebida",
                style = AutomotiveTypography.BodySmall,
                color = tempColor
            )
            Text(
                text = telemetry.coolant?.let { "${it.toInt()}°C" } ?: "— °C",
                style = AutomotiveTypography.TitleMedium.copy(fontWeight = FontWeight.Black),
                color = tempColor
            )
        }

        // Barra de Temperatura
        val progress = ((telemetry.coolant ?: 0f) / 120f).coerceIn(0f, 1f)
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = tempColor,
            trackColor = AutomotiveColors.SurfaceVariant
        )

        Spacer(modifier = Modifier.height(2.dp))

        InfoDataRow(
            label = "Velocidade Atual",
            value = telemetry.speed?.let { "${it.toInt()}" } ?: "—",
            unit = "km/h",
            icon = Icons.Rounded.Speed
        )
        InfoDataRow(
            label = "Rotação do Motor",
            value = telemetry.rpm?.let { "${it.toInt()}" } ?: "—",
            unit = "rpm",
            icon = Icons.AutoMirrored.Rounded.RotateRight
        )
        InfoDataRow(
            label = "Temperatura do Motor (ECT)",
            value = telemetry.coolant?.let { "${it.toInt()}" } ?: "—",
            unit = "°C",
            icon = Icons.Rounded.DeviceThermostat,
            valueColor = tempColor
        )
        InfoDataRow(
            label = "Posição Borboleta (TPS)",
            value = telemetry.tps?.let { String.format(Locale.forLanguageTag("pt-BR"), "%.0f", it) } ?: "—",
            unit = "%",
            icon = Icons.Rounded.Tune
        )
    }
}

@Composable
private fun ElectricalHealthCard(telemetry: VehicleTelemetry) {
    val volt = telemetry.volt
    val isCharging = volt != null && volt >= 13.5f
    val voltColor = if (telemetry.isBatteryLow) AutomotiveColors.Amber else AutomotiveColors.Mint

    InfoSectionCard(
        title = "Sistema Elétrico & Alternador",
        icon = Icons.Rounded.Bolt,
        accentColor = voltColor
    ) {
        InfoDataRow(
            label = "Tensão da Bateria (ATRV)",
            value = volt?.let { String.format(Locale.forLanguageTag("pt-BR"), "%.1f", it) } ?: "—",
            unit = "V",
            icon = Icons.Rounded.BatteryStd,
            valueColor = voltColor
        )
        InfoDataRow(
            label = "Status do Alternador",
            value = if (volt == null) "Indisponível" else if (isCharging) "Tensão a partir de 13,5 V" else "Abaixo de 13,5 V",
            unit = "",
            icon = Icons.Rounded.Power,
            valueColor = if (isCharging) AutomotiveColors.Mint else AutomotiveColors.Amber
        )
    }
}

@Composable
private fun InjectionCard(telemetry: VehicleTelemetry) {
    InfoSectionCard(title = "Injeção Multec H & Mistura", icon = Icons.Rounded.LocalGasStation) {
        Text(
            text = "Correções Lambda e Mistura Ar/Combustível",
            style = AutomotiveTypography.BodySmall,
            color = AutomotiveColors.TextSecondary
        )
        InfoDataRow(
            label = "Ajuste Curto Prazo (STFT)",
            value = telemetry.stft?.let { String.format(Locale.forLanguageTag("pt-BR"), "%+.1f", it) } ?: "—",
            unit = "%",
            icon = Icons.Rounded.Compress,
            valueColor = when {
                telemetry.stft != null && abs(telemetry.stft!!) > 15f -> AutomotiveColors.Amber
                else -> AutomotiveColors.Mint
            }
        )
        InfoDataRow(
            label = "Ajuste Longo Prazo (LTFT)",
            value = telemetry.ltft?.let { String.format(Locale.forLanguageTag("pt-BR"), "%+.1f", it) } ?: "—",
            unit = "%",
            icon = Icons.Rounded.Timeline,
            valueColor = when {
                telemetry.ltft != null && abs(telemetry.ltft!!) > 15f -> AutomotiveColors.Amber
                else -> AutomotiveColors.Mint
            }
        )
    }
}

@Composable
private fun SensorsSummaryCard(telemetry: VehicleTelemetry) {
    InfoSectionCard(title = "Sensores de Admissão", icon = Icons.Rounded.Sensors) {
        InfoDataRow(
            label = "Temp. Ar Admissão (IAT)",
            value = telemetry.iat?.let { "${it.toInt()}" } ?: "—",
            unit = "°C",
            icon = Icons.Rounded.Air
        )
    }
}

@Composable
private fun InfoSectionCard(
    title: String,
    icon: ImageVector,
    accentColor: Color = AutomotiveColors.Mint,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AutomotiveColors.Surface)
            .border(1.dp, AutomotiveColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(AutomotiveSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)
        ) {
            AutomotiveIcon(
                imageVector = icon,
                contentDescription = title,
                size = AutomotiveIconSize.COMPACT,
                tint = accentColor
            )
            Text(
                text = title,
                style = AutomotiveTypography.TitleSmall,
                color = accentColor
            )
        }
        content()
    }
}

@Composable
private fun InfoDataRow(
    label: String,
    value: String,
    unit: String,
    icon: ImageVector,
    valueColor: Color = AutomotiveColors.TextPrimary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(AutomotiveColors.SurfaceVariant)
            .padding(horizontal = AutomotiveSpacing.sm, vertical = AutomotiveSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)
        ) {
            AutomotiveIcon(
                imageVector = icon,
                contentDescription = label,
                size = AutomotiveIconSize.COMPACT,
                tint = AutomotiveColors.TextSecondary
            )
            Text(
                text = label,
                style = AutomotiveTypography.BodySmall,
                color = AutomotiveColors.TextSecondary
            )
        }
        MetricText(
            value = value,
            unit = unit,
            valueColor = valueColor,
            compact = true
        )
    }
}
