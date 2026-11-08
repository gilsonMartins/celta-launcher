package com.celta.launcher.ui.designsystem.molecules

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIconSize
import com.celta.launcher.ui.designsystem.atoms.AutomotiveTouchTarget
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing

@Composable
fun PlaybackControls(
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else AutomotiveSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Anterior
        AutomotiveTouchTarget(
            onClick = onPrevious,
            enabled = enabled
        ) {
            AutomotiveIcon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Faixa Anterior",
                size = if (compact) AutomotiveIconSize.COMPACT else AutomotiveIconSize.STANDARD,
                tint = if (enabled) AutomotiveColors.TextPrimary else AutomotiveColors.TextDisabled
            )
        }

        // Play / Pause Principal
        val playBtnSize = if (compact) 44.dp else 52.dp
        AutomotiveTouchTarget(
            onClick = onTogglePlay,
            enabled = enabled,
            modifier = Modifier
                .size(playBtnSize)
                .clip(CircleShape)
                .background(if (enabled) AutomotiveColors.Mint else AutomotiveColors.SurfaceVariant)
        ) {
            AutomotiveIcon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                size = AutomotiveIconSize.STANDARD,
                tint = if (enabled) AutomotiveColors.Background else AutomotiveColors.TextDisabled
            )
        }

        // Próximo
        AutomotiveTouchTarget(
            onClick = onNext,
            enabled = enabled
        ) {
            AutomotiveIcon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Próxima Faixa",
                size = if (compact) AutomotiveIconSize.COMPACT else AutomotiveIconSize.STANDARD,
                tint = if (enabled) AutomotiveColors.TextPrimary else AutomotiveColors.TextDisabled
            )
        }

        // Atualizar
        AutomotiveTouchTarget(
            onClick = onRefresh
        ) {
            AutomotiveIcon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Atualizar Faixas",
                size = AutomotiveIconSize.COMPACT,
                tint = AutomotiveColors.Mint
            )
        }
    }
}
