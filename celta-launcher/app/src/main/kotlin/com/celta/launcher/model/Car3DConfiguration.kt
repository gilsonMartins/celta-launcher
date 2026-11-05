package com.celta.launcher.model

import androidx.compose.ui.graphics.Color
import com.celta.launcher.ui.components.NeonViewTheme

data class ProfileNode2D(
    val id: String,
    val label: String,
    val z: Float,
    val y: Float
)

enum class CarBodyPreset(val label: String) {
    STOCK_2010("Original 2010"),
    TRACK_GT("Track GT"),
    COUPE_LOW("Coupe Sport")
}

data class Car3DConfiguration(
    val preset: CarBodyPreset = CarBodyPreset.STOCK_2010,
    val profileNodes: List<ProfileNode2D> = emptyList(),
    val paintHex: String = "#cbd5e1",    // Pintura PBR (Prata Polaris padrão)
    val rimScale: Float = 1.12f,         // Escala do Aro (1.0 = 14", 1.12 = 16", 1.24 = 18")
    val suspY: Float = 0f,               // Altura da suspensão (-0.17f a 0f)
    val studioThemeIdx: Int = 0,         // 0 = Escuro, 1 = Claro, 2 = Cyber
    val suspensionMm: Float = 0f,
    val wheelRimInches: Float = 16f,
    val bodyWidthScale: Float = 1.0f,
    val hasSpoiler: Boolean = true,
    val hasUnderglow: Boolean = true,
    val hoodOpen: Boolean = false,
    val doorsOpen: Boolean = false,
    val autoRotate: Boolean = true,
    val theme: NeonViewTheme = NeonViewTheme.NEON,
    val neonColorHex: Long = 0xFF00E5FF,
    val bodyColorHex: Long = 0xFF182234
) {
    val neonColor: Color get() = Color(neonColorHex)
    val bodyColor: Color get() = Color(bodyColorHex)

    companion object {
        fun getPresetNodes(preset: CarBodyPreset): List<ProfileNode2D> = emptyList()
    }
}
