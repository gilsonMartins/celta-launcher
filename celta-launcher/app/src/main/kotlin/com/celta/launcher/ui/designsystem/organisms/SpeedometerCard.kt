package com.celta.launcher.ui.designsystem.organisms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.atoms.CircularGaugeArc
import com.celta.launcher.ui.designsystem.atoms.MetricText
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

@Composable
fun SpeedometerCard(
    currentSpeedKmh: Int,
    currentRpm: Int,
    modifier: Modifier = Modifier,
    maxSpeedKmh: Int = 220,
    compact: Boolean = false,
    speedLimitKmh: Int? = null
) {
    val speedRatio = (currentSpeedKmh.toFloat() / maxSpeedKmh).coerceIn(0f, 1f)
    val gaugeColor = when {
        currentSpeedKmh > 120 -> AutomotiveColors.Red
        currentSpeedKmh > 90 -> AutomotiveColors.Amber
        else -> AutomotiveColors.Mint
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(AutomotiveColors.Surface)
            .padding(if (compact) AutomotiveSpacing.sm else AutomotiveSpacing.md),
        contentAlignment = Alignment.Center
    ) {
        val gaugeSize = if (compact) 130.dp else 190.dp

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
                    value = currentSpeedKmh.toString(),
                    unit = "km/h",
                    compact = compact,
                    valueStyle = if (compact) AutomotiveTypography.SpeedometerCompact else AutomotiveTypography.SpeedometerStandard
                )
                if (currentRpm > 0) {
                    Text(
                        text = "$currentRpm rpm",
                        style = if (compact) AutomotiveTypography.BodyExtraSmall else AutomotiveTypography.BodySmall,
                        color = AutomotiveColors.TextSecondary
                    )
                }
            }
        }
    }
}
