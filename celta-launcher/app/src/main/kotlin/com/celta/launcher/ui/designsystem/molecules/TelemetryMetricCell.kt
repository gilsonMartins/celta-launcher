package com.celta.launcher.ui.designsystem.molecules

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIconSize
import com.celta.launcher.ui.designsystem.atoms.MetricText
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

@Composable
fun TelemetryMetricCell(
    icon: ImageVector,
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    alertState: Boolean = false,
    iconTint: Color = if (alertState) AutomotiveColors.Amber else AutomotiveColors.Mint
) {
    val bg = if (alertState) Color(0x33FFB74D) else AutomotiveColors.SurfaceVariant

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(
                horizontal = if (compact) AutomotiveSpacing.sm else AutomotiveSpacing.md,
                vertical = if (compact) AutomotiveSpacing.xs else AutomotiveSpacing.sm
            )
    ) {
        if (compact) {
            // Disposição Vertical em telas compactas (economiza largura horizontal)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                AutomotiveIcon(
                    imageVector = icon,
                    contentDescription = label,
                    size = AutomotiveIconSize.COMPACT,
                    tint = iconTint
                )
                MetricText(
                    value = value,
                    unit = unit,
                    compact = true
                )
            }
        } else {
            // Disposição Horizontal Widescreen
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm)
            ) {
                AutomotiveIcon(
                    imageVector = icon,
                    contentDescription = label,
                    size = AutomotiveIconSize.STANDARD,
                    tint = iconTint
                )
                Column {
                    Text(
                        text = label,
                        style = AutomotiveTypography.BodySmall,
                        maxLines = 1
                    )
                    MetricText(
                        value = value,
                        unit = unit,
                        compact = false
                    )
                }
            }
        }
    }
}
