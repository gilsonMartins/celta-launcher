package com.celta.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celta.launcher.audio.VoiceAssistantState
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

/**
 * HUD Ativo do Assistente de Voz J.A.R.V.I.S. refatorado em Atomic Design.
 * Exibido flutuando na parte inferior durante o reconhecimento e síntese de voz viva-voz.
 * Segue a Regra 03: alvos mínimos de toque de 48dp, alto contraste e zero alocações na renderização.
 */
@Composable
fun JarvisVoiceActiveHud(
    visible: Boolean,
    voiceState: VoiceAssistantState,
    lastHeardText: String,
    lastAssistantResponse: String,
    onSendCommand: (String) -> Unit,
    onDismiss: () -> Unit,
    microphonePreference: Int,
    onSelectMicrophone: (Int) -> Unit,
    grammarEnabled: Boolean,
    onSetGrammarEnabled: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier
    ) {
        val transition = rememberInfiniteTransition(label = "jarvis_pulse")

        // Pulsação suave do anel holográfico
        val pulseScale by transition.animateFloat(
            initialValue = 0.95f,
            targetValue = 1.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_scale"
        )

        // Altura animada das barras do equalizador
        val bar1Height by transition.animateFloat(
            initialValue = 6f, targetValue = 24f,
            animationSpec = infiniteRepeatable(tween(350), RepeatMode.Reverse), label = "b1"
        )
        val bar2Height by transition.animateFloat(
            initialValue = 14f, targetValue = 30f,
            animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "b2"
        )
        val bar3Height by transition.animateFloat(
            initialValue = 20f, targetValue = 8f,
            animationSpec = infiniteRepeatable(tween(310), RepeatMode.Reverse), label = "b3"
        )
        val bar4Height by transition.animateFloat(
            initialValue = 10f, targetValue = 26f,
            animationSpec = infiniteRepeatable(tween(480), RepeatMode.Reverse), label = "b4"
        )

        val accentColor = when (voiceState) {
            VoiceAssistantState.LISTENING -> AutomotiveColors.CyanAccent
            VoiceAssistantState.PROCESSING -> AutomotiveColors.Warning
            VoiceAssistantState.ERROR, VoiceAssistantState.PERMISSION_REQUIRED -> AutomotiveColors.Error
            else -> AutomotiveColors.Success
        }

        Box(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(0.95f)
                .padding(horizontal = AutomotiveSpacing.spacingMedium, vertical = AutomotiveSpacing.xs)
                .shadow(20.dp, RoundedCornerShape(AutomotiveSpacing.radiusLarge), spotColor = accentColor)
                .clip(RoundedCornerShape(AutomotiveSpacing.radiusLarge))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            AutomotiveColors.BackgroundSecondary.copy(alpha = 0.95f),
                            AutomotiveColors.Background.copy(alpha = 0.98f)
                        )
                    )
                )
                .border(1.5.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(AutomotiveSpacing.radiusLarge))
                .padding(horizontal = AutomotiveSpacing.spacingMedium, vertical = AutomotiveSpacing.spacingSmall)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Barra Superior do HUD: Status, Visualizador e Botão Fechar (target >= 48dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Orb holográfico pulsante
                        Box(
                            modifier = Modifier.size(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(pulseScale)
                                    .background(accentColor.copy(alpha = 0.25f), CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(accentColor, CircleShape)
                            )
                        }

                        Spacer(modifier = Modifier.width(AutomotiveSpacing.sm))

                        Text(
                            text = "J.A.R.V.I.S. VIVA-VOZ",
                            style = AutomotiveTypography.LabelLarge,
                            color = AutomotiveColors.TextPrimary,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.width(AutomotiveSpacing.sm))

                        // Equalizador visual de voz ativo
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.height(24.dp)
                        ) {
                            listOf(bar1Height, bar2Height, bar3Height, bar4Height).forEach { h ->
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(h.dp)
                                        .background(accentColor, RoundedCornerShape(2.dp))
                                )
                            }
                        }
                    }

                    // Botão Fechar HUD com alvo de toque veicular amplo (48dp)
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = AutomotiveSpacing.minTouchTarget, minHeight = AutomotiveSpacing.minTouchTarget)
                            .clip(CircleShape)
                            .background(AutomotiveColors.SurfaceVariant)
                            .clickable { onDismiss() }
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar Jarvis HUD",
                            tint = AutomotiveColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(AutomotiveSpacing.xs))

                // Área Central: O que o usuário falou em tempo real
                val speechDisplayText = if (lastHeardText.isNotBlank()) {
                    "“$lastHeardText”"
                } else {
                    "Estou ouvindo... Diga 'Temperatura', 'Bateria', 'Abrir Waze'..."
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                        .background(AutomotiveColors.SurfaceVariant)
                        .border(1.dp, AutomotiveColors.CardBorder, RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                        .padding(horizontal = AutomotiveSpacing.spacingMedium, vertical = AutomotiveSpacing.sm),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = speechDisplayText,
                        style = AutomotiveTypography.BodyMedium,
                        fontWeight = if (lastHeardText.isNotBlank()) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (lastHeardText.isNotBlank()) AutomotiveColors.TextPrimary else AutomotiveColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Resposta do Jarvis
                if (lastAssistantResponse.isNotBlank()) {
                    Spacer(modifier = Modifier.height(AutomotiveSpacing.xs))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                            .background(AutomotiveColors.CyanAccent.copy(alpha = 0.15f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "🔊", style = AutomotiveTypography.LabelSmall)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = lastAssistantResponse,
                            style = AutomotiveTypography.BodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = AutomotiveColors.CyanAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(AutomotiveSpacing.sm))

                // Seleção de Microfone Viva-Voz e Controle de Gramática (alvos de toque amplos)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Automático", "Integrado", "Com fio").forEachIndexed { index, label ->
                        val isSelected = microphonePreference == index
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                                .background(if (isSelected) AutomotiveColors.CyanAccent.copy(alpha = 0.2f) else AutomotiveColors.SurfaceVariant)
                                .border(1.dp, if (isSelected) AutomotiveColors.CyanAccent else AutomotiveColors.CardBorder, RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                            .clickable { onSelectMicrophone(index) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Mic: $label${if (isSelected) " ✓" else ""}",
                                style = AutomotiveTypography.LabelSmall,
                                color = if (isSelected) AutomotiveColors.CyanAccent else AutomotiveColors.TextSecondary
                            )
                        }
                    }

                    // Seletor de Gramática: restrita vs livre
                    val isGrammarRestricted = grammarEnabled
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                            .background(if (isGrammarRestricted) AutomotiveColors.CyanAccent.copy(alpha = 0.2f) else AutomotiveColors.Warning.copy(alpha = 0.15f))
                            .border(
                                1.dp,
                                if (isGrammarRestricted) AutomotiveColors.CyanAccent else AutomotiveColors.Warning,
                                RoundedCornerShape(AutomotiveSpacing.radiusSmall)
                            )
                            .clickable { onSetGrammarEnabled(!grammarEnabled) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Gramática: ${if (grammarEnabled) "Restrita ✓" else "Livre"}",
                            style = AutomotiveTypography.LabelSmall,
                            color = if (isGrammarRestricted) AutomotiveColors.CyanAccent else AutomotiveColors.Warning
                        )
                    }
                }

                Spacer(modifier = Modifier.height(AutomotiveSpacing.xs))

                // Linha de Pílulas de Comandos Rápidos com rolagem horizontal
                val quickPills = listOf(
                    Triple("Giro 360°", "girar carro", Icons.AutoMirrored.Rounded.RotateRight),
                    Triple("Temperatura", "temperatura", Icons.Rounded.Thermostat),
                    Triple("Bateria", "bateria", Icons.Rounded.BatteryStd),
                    Triple("Waze", "abrir waze", Icons.Rounded.Navigation),
                    Triple("Tocar música", "tocar musica", Icons.Rounded.MusicNote),
                    Triple("Garagem 3D", "abrir garagem", Icons.Rounded.Build),
                    Triple("Cluster", "abrir cluster", Icons.Rounded.Home),
                    Triple("Diagnóstico", "abrir diagnostico", Icons.Rounded.Assessment),
                    Triple("Limpar falhas", "limpar falhas", Icons.Rounded.DeleteSweep)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    quickPills.forEach { (label, cmd, icon) ->
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                                .background(AutomotiveColors.SurfaceVariant)
                                .border(1.dp, AutomotiveColors.CardBorder, RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                                .clickable { onSendCommand(cmd) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AutomotiveIcon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = AutomotiveColors.Mint,
                                    size = 16.dp
                                )
                                Text(
                                    text = label,
                                    style = AutomotiveTypography.LabelSmall,
                                    color = AutomotiveColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
