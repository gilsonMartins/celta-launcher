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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.*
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
            initialValue = 6f, targetValue = 26f,
            animationSpec = infiniteRepeatable(tween(350), RepeatMode.Reverse), label = "b1"
        )
        val bar2Height by transition.animateFloat(
            initialValue = 14f, targetValue = 32f,
            animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "b2"
        )
        val bar3Height by transition.animateFloat(
            initialValue = 22f, targetValue = 8f,
            animationSpec = infiniteRepeatable(tween(310), RepeatMode.Reverse), label = "b3"
        )
        val bar4Height by transition.animateFloat(
            initialValue = 10f, targetValue = 28f,
            animationSpec = infiniteRepeatable(tween(480), RepeatMode.Reverse), label = "b4"
        )

        val accentColor = when (voiceState) {
            VoiceAssistantState.LISTENING -> Color(0xFF00E5FF)
            VoiceAssistantState.PROCESSING -> Color(0xFFFFD600)
            VoiceAssistantState.ERROR, VoiceAssistantState.PERMISSION_REQUIRED -> Color(0xFFFF1744)
            else -> Color(0xFF00E676)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .shadow(24.dp, RoundedCornerShape(20.dp), spotColor = accentColor)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xF50D131F),
                            Color(0xF5080C14)
                        )
                    )
                )
                .border(1.5.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Barra Superior do HUD: Status e Botão Fechar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Orb holográfico pulsante
                        Box(
                            modifier = Modifier
                                .size(24.dp),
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

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "J.A.R.V.I.S. VOICE ASSISTANT",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 1.2.sp
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        // Equalizador visual de voz ativo
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.height(24.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(bar1Height.dp)
                                    .background(accentColor, RoundedCornerShape(2.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(bar2Height.dp)
                                    .background(accentColor, RoundedCornerShape(2.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(bar3Height.dp)
                                    .background(accentColor, RoundedCornerShape(2.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(bar4Height.dp)
                                    .background(accentColor, RoundedCornerShape(2.dp))
                            )
                        }
                    }

                    // Botão Fechar HUD
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0x33FFFFFF))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✕",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Área Central: O que o usuário falou em tempo real
                val speechDisplayText = if (lastHeardText.isNotBlank()) {
                    "“$lastHeardText”"
                } else {
                    "Estou ouvindo... Diga 'Temperatura', 'Bateria', 'Abrir Waze'..."
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF141C2B))
                        .border(0.8.dp, Color(0x3300E5FF), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = speechDisplayText,
                        fontSize = 13.sp,
                        fontWeight = if (lastHeardText.isNotBlank()) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (lastHeardText.isNotBlank()) Color.White else Color(0xFF94A3B8),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Resposta do Jarvis
                if (lastAssistantResponse.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x1A00E5FF))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "🔊", fontSize = 11.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = lastAssistantResponse,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF00E5FF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Linha de Pílulas de Comandos Rápidos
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
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    listOf("Automático", "Integrado", "Com fio").forEachIndexed { index, label ->
                        Text(
                            "Mic: $label${if (microphonePreference == index) " ✓" else ""}",
                            color = if (microphonePreference == index) Color.Cyan else Color.White,
                            modifier = Modifier.clickable { onSelectMicrophone(index) }.padding(8.dp)
                        )
                    }
                    Text(
                        "Gramática: ${if (grammarEnabled) "restrita" else "livre"}",
                        color = if (grammarEnabled) Color.Cyan else Color(0xFFFFD600),
                        modifier = Modifier.clickable { onSetGrammarEnabled(!grammarEnabled) }.padding(8.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPills.forEach { (label, cmd, icon) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1B2436))
                                .border(0.8.dp, Color(0xFF334155), RoundedCornerShape(8.dp))
                                .clickable { onSendCommand(cmd) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(icon, contentDescription = null, tint = Color(0xFF8BE8D1), modifier = Modifier.size(15.dp))
                                Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE2E8F0))
                            }
                        }
                    }
                }
            }
        }
    }
}
