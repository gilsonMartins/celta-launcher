package com.celta.launcher.ui.dialogs

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.celta.launcher.audio.VoiceAssistantState

data class QuickVoiceCommand(
    val title: String,
    val commandText: String,
    val icon: ImageVector
)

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
        VoiceAssistantState.LISTENING -> Color(0xFF00E5FF)
        VoiceAssistantState.PROCESSING -> Color(0xFFFFD600)
        VoiceAssistantState.PERMISSION_REQUIRED, VoiceAssistantState.ERROR -> Color(0xFFFF5252)
        else -> Color.Gray
    }

    val stateLabel = when (voiceState) {
        VoiceAssistantState.LISTENING -> "JARVIS OUVINDO..."
        VoiceAssistantState.PROCESSING -> "PROCESSANDO COMANDO..."
        VoiceAssistantState.LOADING_MODEL -> "CARREGANDO MODELO OFFLINE..."
        VoiceAssistantState.PERMISSION_REQUIRED -> "PERMISSÃO DE ÁUDIO NECESSÁRIA"
        VoiceAssistantState.ERROR -> "MOTOR OFFLINE AGUARDANDO"
        VoiceAssistantState.UNINITIALIZED -> "ASSISTENTE DESATIVADO"
        else -> { "ASSISTENTE DESATIVADO" }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF10141D)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header com animação de status
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(stateColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "J.A.R.V.I.S. VOICE ASSISTANT",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 1.2.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stateLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = stateColor
                )

                if (lastHeardText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E2638), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Último reconhecimento: \"$lastHeardText\"",
                            fontSize = 12.sp,
                            color = Color(0xFFE0E0E0)
                        )
                    }
                }

                if (diagnostic != "idle" || rawHypothesis.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF171D2A), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text("DIAGNÓSTICO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = stateColor)
                        Text("Estado: $diagnostic", fontSize = 11.sp, color = Color.LightGray)
                        if (rawHypothesis.isNotBlank()) {
                            Text("Hipótese: $rawHypothesis", fontSize = 11.sp, color = Color.LightGray, maxLines = 2)
                        }
                        if (commandHistory.isNotEmpty()) {
                            Text("Comandos: ${commandHistory.takeLast(3).joinToString(" · ")}", fontSize = 10.sp, color = Color.Gray, maxLines = 2)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Diga \"Jarvis...\" ou toque em um comando rápido:",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.align(Alignment.Start)
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(quickCommands) { cmd ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(Color(0xFF1A2130), RoundedCornerShape(8.dp))
                                .clickable {
                                    onSendCommand(cmd.commandText)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(cmd.icon, contentDescription = null, tint = stateColor, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = cmd.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "FECHAR",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray,
                    modifier = Modifier
                        .clickable { onDismiss() }
                        .padding(8.dp)
                )
            }
        }
    }
}
