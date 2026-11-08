package com.celta.launcher.ui.designsystem.molecules

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

/**
 * Molécula seletora de cor veicular para o personalizador de garagem.
 * Respeita a área mínima de toque de 48x48dp e exibe anel de foco luminoso quando selecionada.
 */
@Composable
fun ColorPickerChip(
    colorName: String,
    colorHex: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val parsedColor = runCatching {
        Color(android.graphics.Color.parseColor(colorHex))
    }.getOrDefault(Color.Gray)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 28.dp),
                role = Role.RadioButton,
                onClick = onSelect
            )
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(
                    if (isSelected) AutomotiveColors.CyanAccent.copy(alpha = 0.25f)
                    else Color.Transparent
                )
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) AutomotiveColors.CyanAccent else AutomotiveColors.CardBorder,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(parsedColor)
                    .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = colorName,
            style = AutomotiveTypography.LabelSmall,
            color = if (isSelected) AutomotiveColors.CyanAccent else AutomotiveColors.TextSecondary,
            maxLines = 1
        )
    }
}
