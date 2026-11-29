package com.celta.launcher.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.celta.launcher.data.TripData
import com.celta.launcher.ui.designsystem.atoms.AutomotiveButton
import com.celta.launcher.ui.designsystem.atoms.MetricText
import com.celta.launcher.ui.designsystem.molecules.TelemetryMetricCell
import com.celta.launcher.ui.designsystem.templates.AutomotiveModalDialogTemplate
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

/**
 * Diálogo modal de Computador de Bordo e Economia de Combustível (Trip A).
 * Refatorado com o template atômico veicular AutomotiveModalDialogTemplate.
 */
@Composable
fun TripEconomyDialog(
    tripData: TripData,
    fuelPrice: Float,
    onResetTrip: () -> Unit,
    onDismiss: () -> Unit,
    onAdjustFuelPrice: (Float) -> Unit = {}
) {
    AutomotiveModalDialogTemplate(
        title = "Computador de Bordo",
        subtitle = "Estimativa parcial; não inclui consumo parado. Confira o preço por litro",
        icon = Icons.Default.AttachMoney,
        iconTint = AutomotiveColors.Success,
        badgeText = "TRIP A",
        badgeColor = AutomotiveColors.CyanAccent,
        onDismiss = onDismiss,
        actions = {
            AutomotiveButton(
                text = "Zerar Viagem",
                icon = Icons.Default.Refresh,
                isWarning = true,
                onClick = onResetTrip
            )
        }
    ) {
        // 1. Custo Total da Viagem em Destaque
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AutomotiveSpacing.radiusLarge))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF0F261A), Color(0xFF0D1B14))
                    )
                )
                .border(
                    1.dp,
                    AutomotiveColors.Success.copy(alpha = 0.5f),
                    RoundedCornerShape(AutomotiveSpacing.radiusLarge)
                )
                .padding(AutomotiveSpacing.spacingMedium),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "CUSTO TOTAL DESTA VIAGEM",
                    style = AutomotiveTypography.LabelSmall,
                    color = AutomotiveColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                MetricText(
                    value = String.format("%.2f", tripData.costReais),
                    unit = "R$",
                    valueColor = AutomotiveColors.Success,
                    valueStyle = AutomotiveTypography.SpeedometerCompact
                )
                Spacer(modifier = Modifier.height(6.dp))

                // Ajuste Rápido do Preço da Gasolina/Etanol
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                            .background(AutomotiveColors.CyanAccent.copy(alpha = 0.15f))
                            .border(1.dp, AutomotiveColors.CyanAccent.copy(alpha = 0.3f), RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                            .clickable { onAdjustFuelPrice(-0.10f) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "−0,10",
                            style = AutomotiveTypography.LabelSmall,
                            color = AutomotiveColors.CyanAccent
                        )
                    }

                    Text(
                        text = "Baseado em R$ %.2f / L".format(fuelPrice),
                        style = AutomotiveTypography.BodySmall,
                        color = AutomotiveColors.TextSecondary
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                            .background(AutomotiveColors.CyanAccent.copy(alpha = 0.15f))
                            .border(1.dp, AutomotiveColors.CyanAccent.copy(alpha = 0.3f), RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                            .clickable { onAdjustFuelPrice(0.10f) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "+0,10",
                            style = AutomotiveTypography.LabelSmall,
                            color = AutomotiveColors.CyanAccent
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingMedium))

        // 2. Grade com Moléculas Atômicas de Telemetria
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.spacingSmall)
        ) {
            TelemetryMetricCell(
                icon = Icons.Default.Timeline,
                label = "Distância",
                value = String.format("%.1f", tripData.distanceKm),
                unit = "km",
                modifier = Modifier.weight(1f)
            )
            TelemetryMetricCell(
                icon = Icons.Default.Speed,
                label = "Média",
                value = String.format("%.1f", tripData.averageConsumptionKmPerL),
                unit = "km/L",
                alertState = tripData.averageConsumptionKmPerL < 10f,
                modifier = Modifier.weight(1f)
            )
            TelemetryMetricCell(
                icon = Icons.Default.LocalGasStation,
                label = "Combustível",
                value = String.format("%.2f", tripData.fuelConsumedLiters),
                unit = "L",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingMedium))

        // 3. Índice Eco-Drive (Condução Suave)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                .background(AutomotiveColors.SurfaceVariant)
                .padding(AutomotiveSpacing.spacingMedium)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Índice Eco-Drive (Eficiência)",
                            style = AutomotiveTypography.BodyMedium,
                            color = AutomotiveColors.TextPrimary
                        )
                    }
                    Text(
                        text = "${tripData.ecoScore} / 100",
                        style = AutomotiveTypography.TitleMedium,
                        color = if (tripData.ecoScore >= 80) AutomotiveColors.Success else AutomotiveColors.Warning
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(AutomotiveColors.CardBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((tripData.ecoScore / 100f).coerceIn(0f, 1f))
                            .height(8.dp)
                            .background(if (tripData.ecoScore >= 80) AutomotiveColors.Success else AutomotiveColors.Warning)
                    )
                }
            }
        }
    }
}
