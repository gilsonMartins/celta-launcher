package com.celta.launcher.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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
import androidx.compose.ui.unit.sp
import com.celta.launcher.data.TripData
import com.celta.launcher.model.VehicleTelemetry
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIconSize
import com.celta.launcher.ui.designsystem.atoms.AutomotiveTouchTarget
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography
import com.celta.launcher.ui.theme.color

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
    onTriggerStaleReading: () -> Unit = {},
    onTriggerNoResponse: () -> Unit = {},
    onExportDiagnostics: () -> Unit = {},
    onTestVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AutomotiveColors.Background)
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            // Layout Paisagem (Widescreen / Landscape de Smartphone)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(AutomotiveSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm)
            ) {
                FuelQualityCard(
                    telemetry = telemetry,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                EngineVhcHealthCard(
                    telemetry = telemetry,
                    tripData = tripData,
                    modifier = Modifier.weight(1.05f).fillMaxHeight()
                )
                ToolsAndSimulationCard(
                    activeFaultCount = activeFaultCount,
                    onOpenDtc = onOpenDtc,
                    onOpenTrip = onOpenTrip,
                    onOpenMaintenance = onOpenMaintenance,
                    onTriggerOverheat = onTriggerOverheat,
                    onTriggerBadFuel = onTriggerBadFuel,
                    onTriggerStaleReading = onTriggerStaleReading,
                    onTriggerNoResponse = onTriggerNoResponse,
                    onExportDiagnostics = onExportDiagnostics,
                    onTestVoice = onTestVoice,
                    modifier = Modifier.weight(0.95f).fillMaxHeight()
                )
            }
        } else {
            // Layout Retrato (Smartphone Vertical)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(AutomotiveSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.md)
            ) {
                FuelQualityCard(
                    telemetry = telemetry,
                    modifier = Modifier.fillMaxWidth()
                )
                EngineVhcHealthCard(
                    telemetry = telemetry,
                    tripData = tripData,
                    modifier = Modifier.fillMaxWidth()
                )
                ToolsAndSimulationCard(
                    activeFaultCount = activeFaultCount,
                    onOpenDtc = onOpenDtc,
                    onOpenTrip = onOpenTrip,
                    onOpenMaintenance = onOpenMaintenance,
                    onTriggerOverheat = onTriggerOverheat,
                    onTriggerBadFuel = onTriggerBadFuel,
                    onTriggerStaleReading = onTriggerStaleReading,
                    onTriggerNoResponse = onTriggerNoResponse,
                    onExportDiagnostics = onExportDiagnostics,
                    onTestVoice = onTestVoice,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun FuelQualityCard(
    telemetry: VehicleTelemetry,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(AutomotiveColors.Surface)
            .border(1.dp, telemetry.fuelQuality.color.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(AutomotiveSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)
        ) {
            AutomotiveIcon(
                imageVector = Icons.Rounded.LocalGasStation,
                contentDescription = null,
                tint = AutomotiveColors.Mint,
                size = AutomotiveIconSize.COMPACT
            )
            Text(
                text = "QUALIDADE DO COMBUSTÍVEL",
                style = AutomotiveTypography.TitleSmall,
                color = AutomotiveColors.Mint
            )
        }

        Text(
            text = telemetry.fuelQuality.label,
            style = AutomotiveTypography.TitleMedium,
            color = telemetry.fuelQuality.color
        )
        Text(
            text = telemetry.fuelQuality.description,
            style = AutomotiveTypography.BodySmall,
            color = AutomotiveColors.TextSecondary
        )

        // Barra de Saúde da Mistura
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Saúde da Mistura", style = AutomotiveTypography.BodySmall)
                Text(
                    text = "${telemetry.fuelHealthPercent}%",
                    style = AutomotiveTypography.BodySmall.copy(fontWeight = FontWeight.Bold),
                    color = telemetry.fuelQuality.color
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(AutomotiveColors.SurfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(telemetry.fuelHealthPercent / 100f)
                        .fillMaxHeight()
                        .background(telemetry.fuelQuality.color)
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Métricas de Injeção
        DiagMetricRow("Ajuste Longo Prazo (LTFT)", String.format("%+.1f%%", telemetry.displayLtft), telemetry.fuelQuality.color)
        DiagMetricRow("Ajuste Curto Prazo (STFT)", String.format("%+.1f%%", telemetry.stft ?: 0f), AutomotiveColors.Blue)
        DiagMetricRow("Relação Ar/Combustível", String.format("%.1f:1", telemetry.displayAfr), AutomotiveColors.TextPrimary)
        DiagMetricRow("Consumo Instantâneo", String.format("%.1f km/L", telemetry.estimatedConsumptionKmPerL), AutomotiveColors.Mint)
    }
}

@Composable
private fun EngineVhcHealthCard(
    telemetry: VehicleTelemetry,
    tripData: TripData,
    modifier: Modifier = Modifier
) {
    val tempColor = when {
        telemetry.isOverheatingCritical -> AutomotiveColors.Red
        telemetry.isOverheatingWarning -> AutomotiveColors.Amber
        else -> AutomotiveColors.Mint
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(AutomotiveColors.Surface)
            .border(
                1.dp,
                if (telemetry.isOverheating) AutomotiveColors.Red else AutomotiveColors.BorderSubtle,
                RoundedCornerShape(16.dp)
            )
            .padding(AutomotiveSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)
            ) {
                AutomotiveIcon(
                    imageVector = Icons.Rounded.DeviceThermostat,
                    contentDescription = null,
                    tint = tempColor,
                    size = AutomotiveIconSize.COMPACT
                )
                Text(
                    text = "MOTOR VHC-E & ELÉTRICA",
                    style = AutomotiveTypography.TitleSmall,
                    color = tempColor
                )
            }
            Text(
                text = "${telemetry.displayCoolant}°C",
                style = AutomotiveTypography.TitleMedium.copy(fontWeight = FontWeight.Black),
                color = tempColor
            )
        }

        Text(
            text = if (telemetry.isOverheating) "ALERTA TÉRMICO!" else "Faixa Nominal Operacional (82-92°C)",
            style = AutomotiveTypography.BodySmall,
            color = tempColor
        )

        Spacer(modifier = Modifier.height(2.dp))

        DiagMetricRow(
            label = "Bateria / Alternador",
            value = String.format("%.1f V", telemetry.displayVoltage),
            valueColor = if (telemetry.isBatteryLow) AutomotiveColors.Red else AutomotiveColors.Mint
        )
        DiagMetricRow(
            label = "Acelerador (TPS)",
            value = String.format("%.0f%%", telemetry.displayThrottle),
            valueColor = AutomotiveColors.Blue
        )
        DiagMetricRow(
            label = "Avanço Ignição",
            value = String.format("%.1f°", telemetry.timing ?: 12f),
            valueColor = AutomotiveColors.TextPrimary
        )
        DiagMetricRow(
            label = "Temp. Ar (IAT)",
            value = String.format("%.0f°C", telemetry.iat ?: 34f),
            valueColor = AutomotiveColors.TextSecondary
        )
        DiagMetricRow(
            label = "Custo da Viagem",
            value = String.format("R$ %.2f (%.1f km)", tripData.costReais, tripData.distanceKm),
            valueColor = AutomotiveColors.Mint
        )
    }
}

@Composable
private fun ToolsAndSimulationCard(
    activeFaultCount: Int,
    onOpenDtc: () -> Unit,
    onOpenTrip: () -> Unit,
    onOpenMaintenance: () -> Unit,
    onTriggerOverheat: () -> Unit,
    onTriggerBadFuel: () -> Unit,
    onTriggerStaleReading: () -> Unit = {},
    onTriggerNoResponse: () -> Unit = {},
    onExportDiagnostics: () -> Unit = {},
    onTestVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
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
                imageVector = Icons.Rounded.Build,
                contentDescription = null,
                tint = AutomotiveColors.Mint,
                size = AutomotiveIconSize.COMPACT
            )
            Text(
                text = "FERRAMENTAS OBD2",
                style = AutomotiveTypography.TitleSmall,
                color = AutomotiveColors.Mint
            )
        }

        DiagActionRowButton(
            title = "Scanner de Falhas DTC ($activeFaultCount)",
            subtitle = "Diagnóstico e limpeza ISO 9141-2",
            accentColor = if (activeFaultCount > 0) AutomotiveColors.Amber else AutomotiveColors.Mint,
            icon = Icons.Rounded.Warning,
            onClick = onOpenDtc
        )

        DiagActionRowButton(
            title = "Computador de Viagem",
            subtitle = "Consumo médio e custo em reais",
            accentColor = AutomotiveColors.Blue,
            icon = Icons.Rounded.Route,
            onClick = onOpenTrip
        )

        DiagActionRowButton(
            title = "Manutenção & Odômetro",
            subtitle = "Óleo, correias e filtros",
            accentColor = AutomotiveColors.Purple,
            icon = Icons.Rounded.Handyman,
            onClick = onOpenMaintenance
        )

        Spacer(modifier = Modifier.height(2.dp))

        // Botões de Simulação
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)
        ) {
            SimTouchButton("🔥 98°C", AutomotiveColors.Red, Modifier.weight(1f), onTriggerOverheat)
            SimTouchButton("⛽ Gas. Ruim", AutomotiveColors.Amber, Modifier.weight(1f), onTriggerBadFuel)
            SimTouchButton("🔊 Jarvis", AutomotiveColors.Blue, Modifier.weight(1f), onTestVoice)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)
        ) {
            SimTouchButton("🕒 Congelado", AutomotiveColors.Amber, Modifier.weight(1f), onTriggerStaleReading)
            SimTouchButton("⚠️ Sem Resp.", AutomotiveColors.Red, Modifier.weight(1f), onTriggerNoResponse)
            SimTouchButton("📋 Exportar", AutomotiveColors.Mint, Modifier.weight(1f), onExportDiagnostics)
        }
    }
}

@Composable
private fun DiagMetricRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(AutomotiveColors.SurfaceVariant)
            .padding(horizontal = AutomotiveSpacing.sm, vertical = AutomotiveSpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = AutomotiveTypography.BodyExtraSmall, color = AutomotiveColors.TextSecondary)
        Text(
            text = value,
            style = AutomotiveTypography.BodySmall.copy(fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
            color = valueColor
        )
    }
}

@Composable
private fun DiagActionRowButton(
    title: String,
    subtitle: String,
    accentColor: Color,
    icon: ImageVector,
    onClick: () -> Unit
) {
    AutomotiveTouchTarget(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AutomotiveColors.SurfaceVariant)
            .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(horizontal = AutomotiveSpacing.sm, vertical = AutomotiveSpacing.xs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm)
        ) {
            AutomotiveIcon(imageVector = icon, contentDescription = title, tint = accentColor, size = AutomotiveIconSize.COMPACT)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = AutomotiveTypography.BodySmall.copy(fontWeight = FontWeight.Bold), color = AutomotiveColors.TextPrimary)
                Text(text = subtitle, style = AutomotiveTypography.BodyExtraSmall, color = AutomotiveColors.TextSecondary)
            }
            AutomotiveIcon(imageVector = Icons.Rounded.ChevronRight, contentDescription = null, tint = AutomotiveColors.TextSecondary, size = AutomotiveIconSize.COMPACT)
        }
    }
}

@Composable
private fun SimTouchButton(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    AutomotiveTouchTarget(
        onClick = onClick,
        minSize = 38.dp,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color, RoundedCornerShape(8.dp))
            .padding(vertical = 6.dp)
    ) {
        Text(text = label, style = AutomotiveTypography.BodyExtraSmall.copy(fontWeight = FontWeight.Bold), color = color)
    }
}
