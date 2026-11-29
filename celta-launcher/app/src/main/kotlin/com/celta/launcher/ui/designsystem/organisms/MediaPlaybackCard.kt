package com.celta.launcher.ui.designsystem.organisms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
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
    feedback: String = "",
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val currentNext by rememberUpdatedState(onNext)
    val currentPrevious by rememberUpdatedState(onPrevious)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(AutomotiveColors.Surface)
            .border(1.dp, AutomotiveColors.CardBorder, RoundedCornerShape(20.dp))
            .semantics {
                if (bluetoothConnected) customActions = listOf(
                    CustomAccessibilityAction("Próxima faixa") { currentNext(); true },
                    CustomAccessibilityAction("Faixa anterior") { currentPrevious(); true }
                )
            }
            .clickable(enabled = bluetoothConnected,
                onClickLabel = if (isPlaying) "Pausar música" else "Retomar música",
                onClick = onTogglePlay)
            .pointerInput(bluetoothConnected) {
                if (bluetoothConnected) {
                    var distance = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { distance = 0f },
                        onHorizontalDrag = { change, amount -> distance += amount; change.consume() },
                        onDragEnd = {
                            if (distance >= 48.dp.toPx()) currentNext()
                            else if (distance <= -48.dp.toPx()) currentPrevious()
                            distance = 0f
                        },
                        onDragCancel = { distance = 0f }
                    )
                }
            }
            .padding(if (compact) AutomotiveSpacing.sm else AutomotiveSpacing.md)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else AutomotiveSpacing.sm),
            modifier = Modifier.fillMaxWidth().align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = AutomotiveColors.Mint, modifier = Modifier.size(if (compact) 26.dp else 36.dp))
                Text("Música Bluetooth", fontSize = if (compact) 16.sp else 21.sp, fontWeight = FontWeight.Bold, color = AutomotiveColors.TextPrimary, maxLines = 1)
            }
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
                    color = if (bluetoothConnected) AutomotiveColors.Mint else AutomotiveColors.TextSecondary
                )
            }

            // Metadados da Música
            Spacer(Modifier.height(if (compact) 2.dp else 10.dp))
            Icon(Icons.Rounded.MusicNote, contentDescription = null,
                modifier = Modifier.size(if (compact) 40.dp else 72.dp).clip(RoundedCornerShape(14.dp))
                    .background(AutomotiveColors.SurfaceVariant).padding(10.dp), tint = AutomotiveColors.Mint)
            Text(title.ifBlank { "Nenhuma faixa disponível" }, modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = if (compact) AutomotiveTypography.TitleSmall else AutomotiveTypography.TitleMedium,
                color = AutomotiveColors.TextPrimary)
            Text(artist.ifBlank { if (bluetoothConnected) "Celular conectado" else "Conecte o celular" },
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, maxLines = 2,
                overflow = TextOverflow.Ellipsis, style = AutomotiveTypography.BodySmall, color = AutomotiveColors.TextSecondary)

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
            if (feedback.isNotBlank()) Text(feedback, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, style = AutomotiveTypography.BodySmall, color = AutomotiveColors.TextPrimary)
            Text("Volume: use os botões da central", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, style = AutomotiveTypography.BodySmall, color = AutomotiveColors.TextSecondary)
        }
    }
}
