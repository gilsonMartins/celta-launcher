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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.celta.launcher.audio.VoiceAssistantState
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.templates.AutomotiveModalDialogTemplate
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

data class QuickVoiceCommand(
    val title: String,
    val commandText: String,
    val icon: ImageVector
)

/**
 * Diálogo modal do Assistente Jarvis por Voz.
 * Refatorado com o template atômico veicular AutomotiveModalDialogTemplate.
 */
@Composable
fun JarvisVoiceDialog(
    voiceState: VoiceAssistantState,
    lastHeardText: String,
    rawHypothesis: String = "",
    diagnostic: String = "idle",
    commandHistory: List<String> = emptyList(),
    onSendCommand: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val quickCommands = listOf(
        QuickVoiceCommand("Girar carro 360", "girar carro", Icons.AutoMirrored.Rounded.RotateRight),
        QuickVoiceCommand("Garagem 3D", "abrir garagem", Icons.Rounded.Build),
        QuickVoiceCommand("Painel principal", "abrir cluster", Icons.Rounded.Home),
        QuickVoiceCommand("Temperatura", "temperatura", Icons.Rounded.Thermostat),
        QuickVoiceCommand("Bateria", "bateria", Icons.Rounded.BatteryStd),
        QuickVoiceCommand("Combustível", "combustivel", Icons.Rounded.LocalGasStation),
        QuickVoiceCommand("Status geral", "status geral", Icons.Rounded.Assessment),
        QuickVoiceCommand("Abrir Waze", "abrir waze", Icons.Rounded.Navigation),
        QuickVoiceCommand("Tocar música", "tocar musica", Icons.Rounded.MusicNote),
        QuickVoiceCommand("Pausar mídia", "pausar", Icons.Rounded.PauseCircle),
        QuickVoiceCommand("Aumentar volume", "aumentar volume", Icons.AutoMirrored.Rounded.VolumeUp),
        QuickVoiceCommand("Limpar falhas", "limpar falhas", Icons.Rounded.DeleteSweep),
        QuickVoiceCommand("Zerar viagem", "zerar viagem", Icons.Rounded.RestartAlt)
    )

    val stateColor = when (voiceState) {
        VoiceAssistantState.LISTENING -> AutomotiveColors.CyanAccent
        VoiceAssistantState.PROCESSING -> AutomotiveColors.Warning
        VoiceAssistantState.PERMISSION_REQUIRED, VoiceAssistantState.ERROR -> AutomotiveColors.Error
        else -> AutomotiveColors.TextSecondary
    }

    val stateLabel = when (voiceState) {
        VoiceAssistantState.LISTENING -> "OUVINDO..."
        VoiceAssistantState.PROCESSING -> "PROCESSANDO..."
        VoiceAssistantState.LOADING_MODEL -> "CARREGANDO..."
        VoiceAssistantState.PERMISSION_REQUIRED -> "SEM PERMISSÃO"
        VoiceAssistantState.ERROR -> "OFFLINE"
        VoiceAssistantState.UNINITIALIZED -> "DESATIVADO"
        else -> "DESATIVADO"
    }

    AutomotiveModalDialogTemplate(
        title = "J.A.R.V.I.S. Assistente",
        subtitle = "Controle por voz veicular offline e viva-voz",
        icon = Icons.Rounded.Mic,
        iconTint = stateColor,
        badgeText = stateLabel,
        badgeColor = stateColor,
        onDismiss = onDismiss
    ) {
        // 1. Feedback do que foi ouvido
        if (lastHeardText.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                    .background(AutomotiveColors.SurfaceVariant)
                    .border(1.dp, AutomotiveColors.CyanAccent.copy(alpha = 0.3f), RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                    .padding(AutomotiveSpacing.spacingMedium),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Último reconhecimento: \"$lastHeardText\"",
                    style = AutomotiveTypography.BodyMedium,
                    color = AutomotiveColors.TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingMedium))
        }

        // 2. Diagnóstico de Hipóteses
        if (diagnostic != "idle" || rawHypothesis.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                    .background(AutomotiveColors.BackgroundSecondary)
                    .border(1.dp, AutomotiveColors.CardBorder, RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                    .padding(10.dp)
            ) {
                Text("DIAGNÓSTICO OFFLINE", style = AutomotiveTypography.LabelSmall, color = stateColor)
                Spacer(modifier = Modifier.height(2.dp))
                Text("Estado: $diagnostic", style = AutomotiveTypography.BodySmall, color = AutomotiveColors.TextSecondary)
                if (rawHypothesis.isNotBlank()) {
                    Text("Hipótese: $rawHypothesis", style = AutomotiveTypography.BodySmall, color = AutomotiveColors.TextPrimary, maxLines = 2)
                }
            }
            Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingMedium))
        }

        Text(
            text = "Diga \"Jarvis...\" ou toque em um comando rápido:",
            style = AutomotiveTypography.LabelSmall,
            color = AutomotiveColors.TextSecondary
        )

        Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingSmall))

        // 3. Grade de Comandos Rápidos em 2 colunas com alvos de toque veiculares (>= 48dp)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val chunked = quickCommands.chunked(2)
            chunked.forEach { rowCommands ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowCommands.forEach { cmd ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                                .background(AutomotiveColors.SurfaceVariant)
                                .border(1.dp, AutomotiveColors.CardBorder, RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                                .clickable {
                                    onSendCommand(cmd.commandText)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp)
                        ) {
                            AutomotiveIcon(
                                imageVector = cmd.icon,
                                contentDescription = cmd.title,
                                tint = AutomotiveColors.CyanAccent,
                                size = 20.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = cmd.title,
                                style = AutomotiveTypography.BodySmall,
                                color = AutomotiveColors.TextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                    if (rowCommands.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
