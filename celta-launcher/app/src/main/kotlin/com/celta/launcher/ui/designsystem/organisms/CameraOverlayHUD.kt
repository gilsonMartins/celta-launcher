package com.celta.launcher.ui.designsystem.organisms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

/**
 * Organismo de HUD e telemetria para a tela de Câmera de Ré.
 * Inclui:
 * 1. Badge superior de engate de ré ("🅡 CÂMERA DE RÉ - ATIVA")
 * 2. Aviso de segurança veicular regulatório (ISO 17386)
 * 3. Controles inferiores rápidos para alternância de guias e sensor de ré (PDC)
 */
@Composable
fun CameraOverlayHUD(
    showGuides: Boolean,
    onToggleGuides: () -> Unit,
    modifier: Modifier = Modifier,
    onDismissManual: (() -> Unit)? = null,
    distanceWarningMeter: Float? = null
) {
    Box(modifier = modifier) {
        // 1. Barra Superior com Badge de Ré e Aviso de Segurança
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)
                    )
                )
                .padding(horizontal = AutomotiveSpacing.spacingLarge, vertical = AutomotiveSpacing.spacingMedium),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Badge 🅡 Marcha Ré
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                        .background(AutomotiveColors.Error.copy(alpha = 0.85f))
                        .border(1.dp, AutomotiveColors.Error, RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "🅡  MARCHA RÉ ATIVA",
                        style = AutomotiveTypography.LabelLarge,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.width(AutomotiveSpacing.spacingMedium))

                // Aviso de segurança veicular
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AutomotiveIcon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Aviso de segurança",
                        tint = AutomotiveColors.Warning,
                        size = 16.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "VERIFIQUE O ENTORNO DO CELTA ANTES DE MANOBRAR",
                        style = AutomotiveTypography.LabelSmall,
                        color = AutomotiveColors.TextSecondary
                    )
                }
            }

            // Botão Fechar (caso acionado manualmente pelo launcher)
            if (onDismissManual != null) {
                IconButton(
                    onClick = onDismissManual,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Sair da Câmera",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // 2. Barra Inferior de Controles Rápidos
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
                .padding(horizontal = AutomotiveSpacing.spacingLarge, vertical = AutomotiveSpacing.spacingMedium),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Sensor de Proximidade Traseiro (PDC)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .border(1.dp, AutomotiveColors.CardBorder, RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AutomotiveIcon(
                    imageVector = Icons.Default.Security,
                    contentDescription = "Sensor de Estacionamento",
                    tint = if (distanceWarningMeter != null && distanceWarningMeter < 0.6f) {
                        AutomotiveColors.Error
                    } else AutomotiveColors.CyanAccent,
                    size = 20.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "SENSOR DE ESTACIONAMENTO",
                        style = AutomotiveTypography.LabelSmall,
                        color = AutomotiveColors.TextSecondary
                    )
                    Text(
                        text = distanceWarningMeter?.let { "Obstáculo: %.1fm".format(it) } ?: "Radar Ativo (Área Desobstruída)",
                        style = AutomotiveTypography.BodyMedium,
                        color = if (distanceWarningMeter != null && distanceWarningMeter < 0.6f) {
                            AutomotiveColors.Error
                        } else AutomotiveColors.Success
                    )
                }
            }

            // Alternador de Guias Dinâmicas (Target de 56dp)
            IconButton(
                onClick = onToggleGuides,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                    .background(
                        if (showGuides) AutomotiveColors.CyanAccent.copy(alpha = 0.25f)
                        else Color.Black.copy(alpha = 0.65f)
                    )
                    .border(
                        1.dp,
                        if (showGuides) AutomotiveColors.CyanAccent else AutomotiveColors.CardBorder,
                        RoundedCornerShape(AutomotiveSpacing.radiusMedium)
                    )
            ) {
                Icon(
                    imageVector = if (showGuides) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = if (showGuides) "Desativar Linhas Guia" else "Ativar Linhas Guia",
                    tint = if (showGuides) AutomotiveColors.CyanAccent else AutomotiveColors.TextSecondary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
