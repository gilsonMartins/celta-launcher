package com.celta.launcher.ui.designsystem.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

/**
 * Template atômico para diálogos modais do ambiente automotivo.
 * Projetado para conformidade com a Regra Constitucional 03:
 * - Ocupa até 92% da largura em smartphones e até 640.dp em telas widescreen.
 * - Suporta rolagem interna suave com limites de altura para evitar overflow em telas compactas (ex: 800x480).
 * - Botão de fechar generoso com área de toque de 56x56dp no canto superior direito.
 * - Alto contraste e separação visual clara entre cabeçalho, corpo e rodapé de ações.
 */
@Composable
fun AutomotiveModalDialogTemplate(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = AutomotiveColors.CyanAccent,
    subtitle: String? = null,
    badgeText: String? = null,
    badgeColor: Color = AutomotiveColors.Warning,
    actions: @Composable (RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AutomotiveSpacing.spacingMedium),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(0.94f)
                    .fillMaxHeight(0.9f)
                    .clip(RoundedCornerShape(AutomotiveSpacing.radiusLarge))
                    .background(AutomotiveColors.BackgroundSecondary)
                    .border(
                        width = 1.dp,
                        color = AutomotiveColors.CardBorder,
                        shape = RoundedCornerShape(AutomotiveSpacing.radiusLarge)
                    )
                    .padding(AutomotiveSpacing.spacingLarge)
            ) {
                // 1. Cabeçalho Atômico do Modal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (icon != null) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(AutomotiveSpacing.radiusMedium))
                                    .background(iconTint.copy(alpha = 0.15f))
                                    .border(1.dp, iconTint.copy(alpha = 0.3f), RoundedCornerShape(AutomotiveSpacing.radiusMedium)),
                                contentAlignment = Alignment.Center
                            ) {
                                AutomotiveIcon(
                                    imageVector = icon,
                                    contentDescription = title,
                                    tint = iconTint,
                                    size = 28.dp
                                )
                            }
                            Spacer(modifier = Modifier.width(AutomotiveSpacing.spacingMedium))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = title,
                                    style = AutomotiveTypography.TitleMedium,
                                    color = AutomotiveColors.TextPrimary
                                )
                                if (badgeText != null) {
                                    Spacer(modifier = Modifier.width(AutomotiveSpacing.spacingSmall))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(AutomotiveSpacing.radiusSmall))
                                            .background(badgeColor.copy(alpha = 0.2f))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = AutomotiveTypography.LabelSmall,
                                            color = badgeColor
                                        )
                                    }
                                }
                            }
                            if (subtitle != null) {
                                Text(
                                    text = subtitle,
                                    style = AutomotiveTypography.BodySmall,
                                    color = AutomotiveColors.TextSecondary
                                )
                            }
                        }
                    }

                    // Botão Fechar com alvo de toque veicular amplo (56dp)
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(AutomotiveColors.SurfaceVariant)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar diálogo",
                            tint = AutomotiveColors.TextSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingMedium))

                // 2. Linha divisória sutil
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(AutomotiveColors.CardBorder)
                )

                Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingMedium))

                // 3. Conteúdo rolável com limite de altura adaptativo para telas menores
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    content()
                }

                // 4. Rodapé de Ações
                if (actions != null) {
                    Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingMedium))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(AutomotiveColors.CardBorder)
                    )
                    Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingMedium))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        actions()
                    }
                }
            }
        }
    }
}
