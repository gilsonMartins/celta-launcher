package com.celta.launcher.ui.designsystem.atoms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

@Composable
fun MetricText(
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    valueColor: Color = AutomotiveColors.TextPrimary,
    unitColor: Color = AutomotiveColors.TextSecondary,
    valueStyle: TextStyle = if (compact) AutomotiveTypography.MetricValueCompact else AutomotiveTypography.MetricValue,
    unitStyle: TextStyle = if (compact) AutomotiveTypography.MetricUnitCompact else AutomotiveTypography.MetricUnit
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else AutomotiveSpacing.xs)
    ) {
        Text(
            text = value,
            style = valueStyle.copy(color = valueColor),
            maxLines = 1
        )
        if (unit.isNotBlank()) {
            Text(
                text = unit,
                style = unitStyle.copy(color = unitColor),
                maxLines = 1,
                modifier = Modifier.padding(bottom = if (compact) 1.dp else 2.dp)
            )
        }
    }
}
