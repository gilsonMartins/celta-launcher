package com.celta.launcher.ui.designsystem.organisms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.celta.launcher.model.Car3DConfiguration
import com.celta.launcher.model.CarBodyPreset
import com.celta.launcher.ui.designsystem.atoms.AutomotiveButton
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.molecules.ColorPickerChip
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

private data class CeltaColorOption(val name: String, val hex: String)

private val celtaOfficialColors = listOf(
    CeltaColorOption("Prata Polaris", "#cbd5e1"),
    CeltaColorOption("Preto Liszt", "#0f172a"),
    CeltaColorOption("Vermelho Lyra", "#b91c1c"),
    CeltaColorOption("Branco Mahler", "#f8fafc"),
    CeltaColorOption("Azul Sirena", "#0284c7"),
    CeltaColorOption("Cinza Scandium", "#475569")
)

/**
 * Organismo atômico de customização veicular da Garagem 3D.
 * Fornece seleção de cor, tamanho de roda, altura de suspensão e abertura de portas/capô.
 * Totalmente adaptável para visualização em modo Paisagem ou Retrato em smartphones.
 */
@Composable
fun GarageCustomizationToolbar(
    config: Car3DConfiguration,
    onUpdateConfig: (Car3DConfiguration) -> Unit,
    modifier: Modifier = Modifier,
    onSelectPreset: ((CarBodyPreset) -> Unit)? = null
) {
    var activeSubTab by remember { mutableStateOf(0) } // 0 = Cores, 1 = Rodas/Molas, 2 = Portas/Peças

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AutomotiveSpacing.radiusLarge))
            .background(AutomotiveColors.BackgroundSecondary.copy(alpha = 0.92f))
            .border(1.dp, AutomotiveColors.CardBorder, RoundedCornerShape(AutomotiveSpacing.radiusLarge))
            .padding(AutomotiveSpacing.spacingMedium)
    ) {
        // 1. Mini-abas de categorias com alvos de toque amplos
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AutomotiveButton(
                    text = "Pintura",
                    icon = Icons.Default.Palette,
                    onClick = { activeSubTab = 0 },
                    enabled = true,
                    isWarning = false,
                    modifier = Modifier.height(44.dp)
                )
                AutomotiveButton(
                    text = "Setup",
                    icon = Icons.Default.Tune,
                    onClick = { activeSubTab = 1 },
                    enabled = true,
                    isWarning = false,
                    modifier = Modifier.height(44.dp)
                )
                AutomotiveButton(
                    text = "Aberturas",
                    icon = Icons.Default.MeetingRoom,
                    onClick = { activeSubTab = 2 },
                    enabled = true,
                    isWarning = false,
                    modifier = Modifier.height(44.dp)
                )
            }

            // Botão Reset
            AutomotiveButton(
                text = "Reset",
                icon = Icons.Default.Refresh,
                onClick = { onUpdateConfig(Car3DConfiguration()) },
                enabled = true,
                isWarning = false,
                modifier = Modifier.height(44.dp)
            )
        }

        Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingSmall))

        // 2. Conteúdo da sub-aba ativa
        when (activeSubTab) {
            0 -> {
                // Seletor de Cores com rolagem horizontal fluida
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    celtaOfficialColors.forEach { color ->
                        ColorPickerChip(
                            colorName = color.name,
                            colorHex = color.hex,
                            isSelected = config.paintHex.equals(color.hex, ignoreCase = true),
                            onSelect = { onUpdateConfig(config.copy(paintHex = color.hex)) }
                        )
                    }
                }
            }

            1 -> {
                // Setup: Rodas e Suspensão
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Seletores de Aro
                    Column {
                        Text(
                            text = "RODAS / ARO",
                            style = AutomotiveTypography.LabelSmall,
                            color = AutomotiveColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "14\" OEM" to 1.0f,
                                "16\" Sport" to 1.12f,
                                "18\" Track" to 1.24f
                            ).forEach { (label, scale) ->
                                val isSelected = kotlin.math.abs(config.rimScale - scale) < 0.05f
                                AutomotiveButton(
                                    text = label,
                                    onClick = { onUpdateConfig(config.copy(rimScale = scale)) },
                                    modifier = Modifier.height(40.dp)
                                )
                            }
                        }
                    }

                    // Seletores de Altura de Suspensão
                    Column {
                        Text(
                            text = "SUSPENSÃO",
                            style = AutomotiveTypography.LabelSmall,
                            color = AutomotiveColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "Original" to 0f,
                                "-40mm" to -0.08f,
                                "-80mm Fixa" to -0.16f
                            ).forEach { (label, susp) ->
                                AutomotiveButton(
                                    text = label,
                                    onClick = { onUpdateConfig(config.copy(suspY = susp)) },
                                    modifier = Modifier.height(40.dp)
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                // Aberturas interativas: Capô e Portas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AutomotiveButton(
                        text = if (config.hoodOpen) "Fechar Capô" else "Abrir Capô VHC-E",
                        icon = Icons.Default.DirectionsCar,
                        onClick = { onUpdateConfig(config.copy(hoodOpen = !config.hoodOpen)) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    )
                    AutomotiveButton(
                        text = if (config.doorsOpen) "Fechar Portas" else "Abrir Portas",
                        icon = Icons.Default.MeetingRoom,
                        onClick = { onUpdateConfig(config.copy(doorsOpen = !config.doorsOpen)) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    )
                }
            }
        }
    }
}
