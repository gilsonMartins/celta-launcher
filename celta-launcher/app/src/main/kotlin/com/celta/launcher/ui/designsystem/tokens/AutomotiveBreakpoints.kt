package com.celta.launcher.ui.designsystem.tokens

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class WindowProfile {
    WIDESCREEN,       // Multimídias 7"-10", Tablets (>= 840dp largura)
    COMPACT_LANDSCAPE,// Telas 800x480, celulares na horizontal (largura > altura e < 840dp)
    COMPACT_PORTRAIT  // Smartphones na vertical (< 600dp largura)
}

object AutomotiveBreakpoints {
    val WidescreenMinWidth = 840.dp
    val CompactMaxWidth = 600.dp

    fun resolveProfile(width: Dp, height: Dp): WindowProfile {
        return when {
            width >= WidescreenMinWidth -> WindowProfile.WIDESCREEN
            width > height -> WindowProfile.COMPACT_LANDSCAPE
            else -> WindowProfile.COMPACT_PORTRAIT
        }
    }
}
