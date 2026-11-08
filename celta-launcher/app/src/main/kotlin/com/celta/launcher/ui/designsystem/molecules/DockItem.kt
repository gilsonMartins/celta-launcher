package com.celta.launcher.ui.designsystem.molecules

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIconSize
import com.celta.launcher.ui.designsystem.atoms.AutomotiveTouchTarget
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

@Composable
fun DockItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    contentColor: Color = Color.White
) {
    val shape = RoundedCornerShape(if (compact) 14.dp else 18.dp)

    AutomotiveTouchTarget(
        onClick = onClick,
        modifier = modifier
            .clip(shape)
            .background(containerColor)
    ) {
        if (compact) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(AutomotiveSpacing.xs),
                contentAlignment = Alignment.Center
            ) {
                AutomotiveIcon(
                    imageVector = icon,
                    contentDescription = label,
                    size = AutomotiveIconSize.STANDARD,
                    tint = contentColor
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = AutomotiveSpacing.sm, vertical = AutomotiveSpacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AutomotiveIcon(
                    imageVector = icon,
                    contentDescription = label,
                    size = AutomotiveIconSize.STANDARD,
                    tint = contentColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = label,
                    style = AutomotiveTypography.DockLabel,
                    color = contentColor,
                    maxLines = 1
                )
            }
        }
    }
}
