package com.celta.launcher.ui.designsystem.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

@Composable
fun AutomotiveTouchTarget(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minSize: Dp = AutomotiveSpacing.minTouchTarget,
    role: Role? = Role.Button,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = minSize, minHeight = minSize)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                enabled = enabled,
                role = role,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Botão atômico otimizado para ambientes automotivos.
 * Garante altura mínima segura para condução (>= 44dp/48dp), cantos arredondados e cores de alto contraste.
 */
@Composable
fun AutomotiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isWarning: Boolean = false
) {
    val containerColor = when {
        !enabled -> AutomotiveColors.SurfaceSubtle
        isWarning -> AutomotiveColors.Error.copy(alpha = 0.2f)
        else -> AutomotiveColors.SurfaceVariant
    }

    val contentColor = when {
        !enabled -> AutomotiveColors.TextDisabled
        isWarning -> AutomotiveColors.Error
        else -> AutomotiveColors.TextPrimary
    }

    val borderColor = when {
        !enabled -> Color.Transparent
        isWarning -> AutomotiveColors.Error.copy(alpha = 0.5f)
        else -> AutomotiveColors.BorderSubtle
    }

    AutomotiveTouchTarget(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .clip(RoundedCornerShape(AutomotiveSpacing.radiusMedium))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(AutomotiveSpacing.radiusMedium))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                AutomotiveIcon(
                    imageVector = icon,
                    contentDescription = text,
                    size = AutomotiveIconSize.COMPACT,
                    tint = contentColor
                )
                Spacer(modifier = Modifier.width(AutomotiveSpacing.xs))
            }
            Text(
                text = text,
                style = AutomotiveTypography.LabelLarge,
                color = contentColor
            )
        }
    }
}
