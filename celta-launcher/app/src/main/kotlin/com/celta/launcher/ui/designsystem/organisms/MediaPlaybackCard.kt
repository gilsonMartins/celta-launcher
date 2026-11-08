package com.celta.launcher.ui.designsystem.organisms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.atoms.StatusIndicatorDot
import com.celta.launcher.ui.designsystem.molecules.PlaybackControls
import com.celta.launcher.ui.designsystem.molecules.TrackMetadataSnippet
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

@Composable
fun MediaPlaybackCard(
    title: String,
    artist: String,
    isPlaying: Boolean,
    bluetoothConnected: Boolean,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(AutomotiveColors.Surface)
            .padding(if (compact) AutomotiveSpacing.sm else AutomotiveSpacing.md)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else AutomotiveSpacing.sm),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Header com status Bluetooth
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)
            ) {
                StatusIndicatorDot(
                    color = if (bluetoothConnected) AutomotiveColors.Mint else AutomotiveColors.TextDisabled,
                    diameter = if (compact) 6.dp else 8.dp
                )
                Text(
                    text = if (bluetoothConnected) "Bluetooth Conectado" else "Aguardando Conexão",
                    style = if (compact) AutomotiveTypography.BodyExtraSmall else AutomotiveTypography.BodySmall,
                    color = if (bluetoothConnected) AutomotiveColors.Mint else AutomotiveColors.TextDisabled
                )
            }

            // Metadados da Música
            TrackMetadataSnippet(
                title = title.ifBlank { "Música Bluetooth" },
                artist = artist.ifBlank { if (bluetoothConnected) "Celular Pareado" else "Toque para conectar" },
                compact = compact,
                modifier = Modifier.fillMaxWidth()
            )

            // Controles de Reprodução
            PlaybackControls(
                isPlaying = isPlaying,
                onTogglePlay = onTogglePlay,
                onPrevious = onPrevious,
                onNext = onNext,
                onRefresh = onRefresh,
                enabled = bluetoothConnected,
                compact = compact,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
