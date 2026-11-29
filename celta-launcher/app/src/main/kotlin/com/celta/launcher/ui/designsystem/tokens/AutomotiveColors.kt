package com.celta.launcher.ui.designsystem.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
object AutomotiveColors {
    val Background = Color(0xFF090D10)
    val Surface = Color(0xFF12171B)
    val SurfaceVariant = Color(0xFF242C32)
    val SurfaceSubtle = Color(0xFF1A2025)

    // Acentos e Semântica
    val Mint = Color(0xFF96DEFA)
    val Amber = Color(0xFFFFB74D)
    val Red = Color(0xFFFF5252)
    val Blue = Color(0xFF4FC3F7)
    val Purple = Color(0xFFAB47BC)

    // Aliases Semânticos Automotivos
    val Success = Mint
    val Warning = Amber
    val Error = Red
    val CyanAccent = Blue
    val CardBorder = Color(0x554F5A62)
    val BackgroundSecondary = Surface

    // Textos
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB9C1C8)
    val TextDisabled = Color(0xFF5A6570)

    // Bordas e Divisores
    val BorderSubtle = Color(0x33B9C1C8)
    val FocusRing = Color(0xFF96DEFA)
}
