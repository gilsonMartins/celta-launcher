package com.celta.launcher.ui.designsystem.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
object AutomotiveColors {
    val Background = Color(0xFF0E1216)
    val Surface = Color(0xFF171C21)
    val SurfaceVariant = Color(0xFF252D34)
    val SurfaceSubtle = Color(0xFF1E252B)

    // Acentos e Semântica
    val Mint = Color(0xFF78EDBD)
    val Amber = Color(0xFFFFB74D)
    val Red = Color(0xFFFF5252)
    val Blue = Color(0xFF4FC3F7)
    val Purple = Color(0xFFAB47BC)

    // Aliases Semânticos Automotivos
    val Success = Mint
    val Warning = Amber
    val Error = Red
    val CyanAccent = Blue
    val CardBorder = Color(0x33B9C1C8)
    val BackgroundSecondary = Surface

    // Textos
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB9C1C8)
    val TextDisabled = Color(0xFF5A6570)

    // Bordas e Divisores
    val BorderSubtle = Color(0x33B9C1C8)
    val FocusRing = Color(0xFF78EDBD)
}
