package com.celta.launcher.ui.designsystem.organisms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.celta.launcher.ui.designsystem.atoms.CircularGaugeArc
import com.celta.launcher.ui.designsystem.atoms.MetricText
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography
import com.celta.launcher.data.TripData
import java.util.Locale

@Composable
fun SpeedometerCard(
    currentSpeedKmh: Int?,
    currentRpm: Int,
    tripData: TripData = TripData(),
    fuelPrice: Float = 0f,
    instantaneousConsumption: Float? = null,
    demo: Boolean = false,
    onOpenDiagnostics: () -> Unit = {},
    modifier: Modifier = Modifier,
    maxSpeedKmh: Int = 220,
    compact: Boolean = false,
    speedLimitKmh: Int? = null
) {
    val speedRatio = ((currentSpeedKmh ?: 0).toFloat() / maxSpeedKmh).coerceIn(0f, 1f)
    val gaugeColor = when {
        (currentSpeedKmh ?: 0) > 120 -> AutomotiveColors.Red
        (currentSpeedKmh ?: 0) > 90 -> AutomotiveColors.Amber
        else -> AutomotiveColors.Mint
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(AutomotiveColors.Surface)
            .border(1.dp, AutomotiveColors.CardBorder, RoundedCornerShape(20.dp))
            .padding(if (compact) AutomotiveSpacing.sm else AutomotiveSpacing.md),
        contentAlignment = Alignment.Center
    ) {
        val gaugeSize = if (compact) 105.dp else 220.dp

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(
            modifier = Modifier.size(gaugeSize),
            contentAlignment = Alignment.Center
        ) {
            CircularGaugeArc(
                progress = speedRatio,
                strokeWidth = if (compact) 8.dp else 12.dp,
                progressColor = gaugeColor,
                trackColor = AutomotiveColors.SurfaceVariant,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                MetricText(
                    value = currentSpeedKmh?.toString() ?: "—",
                    unit = "km/h",
                    compact = compact,
                    valueStyle = if (compact) AutomotiveTypography.SpeedometerCompact else AutomotiveTypography.SpeedometerStandard
                )
                if (currentRpm > 0) {
                    Text(
                        text = "$currentRpm rpm",
                        style = if (compact) AutomotiveTypography.BodyExtraSmall else AutomotiveTypography.BodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AutomotiveColors.TextSecondary
                    )
                }
            }
        }
        val locale = Locale.forLanguageTag("pt-BR")
        val consumption = tripData.averageConsumptionKmPerL.takeIf { !demo && tripData.fuelConsumedLiters > 0f && it > 0f }?.let { String.format(locale, "%.1f km/L", it) } ?: "—"
        val expense = if (demo || fuelPrice <= 0f || tripData.fuelConsumedLiters <= 0f) "—" else String.format(locale, "R$ %.2f", tripData.costReais)
        if (demo) Text("DEMONSTRAÇÃO · dados reais indisponíveis", style = AutomotiveTypography.LabelSmall, color = AutomotiveColors.Mint, maxLines = 1)
        Spacer(Modifier.height(if (compact) 2.dp else 6.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(AutomotiveColors.CardBorder))
        Row(Modifier.fillMaxWidth().padding(vertical = if (compact) 3.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocalGasStation, null, Modifier.size(if (compact) 20.dp else 26.dp), tint = AutomotiveColors.TextPrimary)
            Spacer(Modifier.width(8.dp))
            Text("Consumo médio\nestimado", Modifier.weight(1f), style = AutomotiveTypography.BodySmall, color = AutomotiveColors.TextSecondary, lineHeight = 15.sp)
            Text(consumption, fontSize = if (compact) 14.sp else 19.sp, fontWeight = FontWeight.Bold, color = AutomotiveColors.TextPrimary, maxLines = 1)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(AutomotiveColors.CardBorder))
        Row(Modifier.fillMaxWidth().padding(vertical = if (compact) 3.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AccountBalanceWallet, null, Modifier.size(if (compact) 20.dp else 26.dp), tint = AutomotiveColors.TextPrimary)
            Spacer(Modifier.width(8.dp))
            Text("Gasto estimado\nda viagem", Modifier.weight(1f), style = AutomotiveTypography.BodySmall, color = AutomotiveColors.TextSecondary, lineHeight = 15.sp)
            Text(expense, fontSize = if (compact) 14.sp else 19.sp, fontWeight = FontWeight.Bold, color = AutomotiveColors.TextPrimary, maxLines = 1)
        }
        OutlinedButton(onClick = onOpenDiagnostics, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 8.dp),
            shape = RoundedCornerShape(16.dp), border = BorderStroke(2.dp, AutomotiveColors.Mint),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF397D9C))) {
            Icon(Icons.Rounded.Build, null, Modifier.size(if (compact) 20.dp else 24.dp), tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text("Diagnóstico", color = Color.White, fontWeight = FontWeight.Bold, fontSize = if (compact) 14.sp else 17.sp, maxLines = 1)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Color.White)
        }
        }
    }
}
