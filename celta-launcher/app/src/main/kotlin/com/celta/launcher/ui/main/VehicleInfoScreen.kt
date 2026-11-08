package com.celta.launcher.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.RotateRight

import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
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

/**
 * Tela de Informações e Telemetria Detalhada do Veículo (Chevrolet Celta VHC-E 1.0).
 * Refatorada em conformidade com o Atomic Design System Veicular:
 * - Alta legibilidade para condução veicular (UDF, tipografia padronizada e contraste de cores);
 * - Layout responsivo adaptado para Widescreen, Paisagem Compacta e Retrato;
 * - Visualização de sensores da ECU Multec H (ECT, TPS, STFT, LTFT, IAT e Tensão).
 */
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.md)
        ) {
            // Header do Veículo e Estado da Conexão ECU
            VehicleHeaderStatusCard(telemetry = telemetry)

            if (isLandscape) {
                // Layout 2 Colunas para Widescreen / Paisagem
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.md)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.md)
                    ) {
                        EngineThermalHealthCard(telemetry = telemetry)
                        FuelInjectionDiagnosticsCard(telemetry = telemetry)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.md)
                    ) {
                        ElectricalSystemCard(telemetry = telemetry)
                        AirIntakeSensorsCard(telemetry = telemetry)
                    }
                }
            } else {
                // Layout Coluna Única para Smartphones em Modo Retrato
                EngineThermalHealthCard(telemetry = telemetry)
                ElectricalSystemCard(telemetry = telemetry)
                FuelInjectionDiagnosticsCard(telemetry = telemetry)
                AirIntakeSensorsCard(telemetry = telemetry)
            }
        }
    }
}

@Composable
private fun VehicleHeaderStatusCard(
    telemetry: VehicleTelemetry,
    modifier: Modifier = Modifier
) {
    val isOk = telemetry.status == "ok" && telemetry.hasFreshReading()
    val statusColor = if (isOk) AutomotiveColors.Mint else AutomotiveColors.Amber

    Row(
        modifier = modifier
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
            Column {
                Text(
                    text = "CHEVROLET CELTA 1.0 VHC-E",
                    style = AutomotiveTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                    color = AutomotiveColors.TextPrimary
                )
                Text(
                    text = "Injeção Eletrônica Delphi Multec H · Flexpower",
                    style = AutomotiveTypography.BodyExtraSmall,
                    color = AutomotiveColors.TextSecondary
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)
        ) {
            StatusIndicatorDot(color = statusColor)
            Text(
                text = when {
                    telemetry.status == "demo" -> "Modo Demonstração"
                    !telemetry.hasAnyReading -> "Aguardando Leitura"
                    telemetry.hasFreshReading() -> "ECU Conectada"
                    else -> "Leitura Antiga"
                },
                style = AutomotiveTypography.BodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = statusColor
            )
        }
    }
}

@Composable
private fun EngineThermalHealthCard(
    telemetry: VehicleTelemetry,
    modifier: Modifier = Modifier
) {
    val tempColor = when {
        telemetry.isOverheatingCritical -> AutomotiveColors.Red
        telemetry.isOverheatingWarning -> AutomotiveColors.Amber
        else -> AutomotiveColors.Mint
    }

    VehicleSectionCard(
        title = "MOTOR VHC-E & ARREFECIMENTO",
        icon = Icons.Rounded.DeviceThermostat,
        accentColor = tempColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (telemetry.isOverheating) "ALERTA: SUPERHEAT!" else "Faixa Nominal Operacional (82-92°C)",
                    style = AutomotiveTypography.BodySmall,
                    color = tempColor
                )
            }
            Text(
                text = "${telemetry.displayCoolant}°C",
                style = AutomotiveTypography.TitleMedium.copy(fontWeight = FontWeight.Black),
                color = tempColor
            )
        }

        // Barra de Temperatura
        val progress = ((telemetry.coolant ?: 88f) / 120f).coerceIn(0f, 1f)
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

        VehicleMetricRow(
            label = "Velocidade Dinâmica",
            value = telemetry.speed?.let { "${it.toInt()}" } ?: "—",
            unit = "km/h",
            icon = Icons.Rounded.Speed
        )
        VehicleMetricRow(
            label = "Rotação Atual",
            value = telemetry.rpm?.let { "${it.toInt()}" } ?: "—",
            unit = "rpm",
            icon = Icons.AutoMirrored.Rounded.RotateRight
        )
        VehicleMetricRow(
            label = "Abertura Borboleta (TPS)",
            value = telemetry.tps?.let { String.format(Locale.forLanguageTag("pt-BR"), "%.0f", it) } ?: "—",
            unit = "%",
            icon = Icons.Rounded.Tune
        )
    }
}

@Composable
private fun ElectricalSystemCard(
    telemetry: VehicleTelemetry,
    modifier: Modifier = Modifier
) {
    val volt = telemetry.volt
    val isCharging = volt != null && volt >= 13.5f
    val voltColor = if (telemetry.isBatteryLow) AutomotiveColors.Amber else AutomotiveColors.Mint

    VehicleSectionCard(
        title = "SISTEMA ELÉTRICO & ALTERNADOR",
        icon = Icons.Rounded.Bolt,
        accentColor = voltColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isCharging) "Alternador Gerando Carga" else "Sem Carga / Tensão Baixa",
                style = AutomotiveTypography.BodySmall,
                color = voltColor
            )
            Text(
                text = String.format(Locale.forLanguageTag("pt-BR"), "%.1f V", telemetry.displayVoltage),
                style = AutomotiveTypography.TitleMedium.copy(fontWeight = FontWeight.Black),
                color = voltColor
            )
        }

        VehicleMetricRow(
            label = "Tensão Nominal da Bateria",
            value = volt?.let { String.format(Locale.forLanguageTag("pt-BR"), "%.1f", it) } ?: "—",
            unit = "V",
            icon = Icons.Rounded.BatteryStd,
            valueColor = voltColor
        )
        VehicleMetricRow(
            label = "Regulador de Voltagem",
            value = if (isCharging) "13.5V - 14.5V (OK)" else "< 13.5V (Alerta)",
            unit = "",
            icon = Icons.Rounded.Power,
            valueColor = if (isCharging) AutomotiveColors.Mint else AutomotiveColors.Amber
        )
    }
}

@Composable
private fun FuelInjectionDiagnosticsCard(
    telemetry: VehicleTelemetry,
    modifier: Modifier = Modifier
) {
    VehicleSectionCard(
        title = "INJEÇÃO ELETRÔNICA MULTEC H",
        icon = Icons.Rounded.LocalGasStation,
        accentColor = AutomotiveColors.Blue,
        modifier = modifier
    ) {
        Text(
            text = "Correções Lambda e Mistura Ar/Combustível",
            style = AutomotiveTypography.BodySmall,
            color = AutomotiveColors.TextSecondary
        )

        VehicleMetricRow(
            label = "Ajuste Curto Prazo (STFT)",
            value = telemetry.stft?.let { String.format(Locale.forLanguageTag("pt-BR"), "%+.1f", it) } ?: "—",
            unit = "%",
            icon = Icons.Rounded.Compress,
            valueColor = when {
                telemetry.stft != null && kotlin.math.abs(telemetry.stft!!) > 15f -> AutomotiveColors.Amber
                else -> AutomotiveColors.Mint
            }
        )
        VehicleMetricRow(
            label = "Ajuste Longo Prazo (LTFT)",
            value = telemetry.ltft?.let { String.format(Locale.forLanguageTag("pt-BR"), "%+.1f", it) } ?: "—",
            unit = "%",
            icon = Icons.Rounded.Timeline,
            valueColor = when {
                telemetry.ltft != null && kotlin.math.abs(telemetry.ltft!!) > 15f -> AutomotiveColors.Amber
                else -> AutomotiveColors.Mint
            }
        )
    }
}

@Composable
private fun AirIntakeSensorsCard(
    telemetry: VehicleTelemetry,
    modifier: Modifier = Modifier
) {
    VehicleSectionCard(
        title = "ADMISSÃO DE AR & SENSORES",
        icon = Icons.Rounded.Sensors,
        accentColor = AutomotiveColors.Purple,
        modifier = modifier
    ) {
        VehicleMetricRow(
            label = "Temperatura do Ar (IAT)",
            value = telemetry.iat?.let { "${it.toInt()}" } ?: "—",
            unit = "°C",
            icon = Icons.Rounded.Air,
            valueColor = AutomotiveColors.TextPrimary
        )
    }
}

@Composable
private fun VehicleSectionCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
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
private fun VehicleMetricRow(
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
