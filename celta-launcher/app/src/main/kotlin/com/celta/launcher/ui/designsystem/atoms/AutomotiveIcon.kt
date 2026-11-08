package com.celta.launcher.ui.designsystem.atoms

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors

enum class AutomotiveIconSize(val dp: Dp) {
    COMPACT(20.dp),
    STANDARD(26.dp),
    LARGE(36.dp)
}

@Composable
fun AutomotiveIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: AutomotiveIconSize = AutomotiveIconSize.STANDARD,
    tint: Color = AutomotiveColors.TextPrimary
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size.dp)
    )
}

@Composable
fun AutomotiveIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    tint: Color = AutomotiveColors.TextPrimary
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size)
    )
}
