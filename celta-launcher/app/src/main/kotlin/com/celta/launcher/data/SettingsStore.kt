package com.celta.launcher.data

import android.content.Context
import android.content.SharedPreferences
import com.celta.launcher.model.Car3DConfiguration
import com.celta.launcher.model.CarBodyPreset
import com.celta.launcher.ui.components.NeonViewTheme

/**
 * Persiste as configurações do app (aba ativa, modo da telemetria e visual 3D)
 * para que sobrevivam a desligamentos do carro / reinício do aplicativo.
 */
class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("celta_settings_prefs", Context.MODE_PRIVATE)

    var activeTabName: String?
        get() = prefs.getString("active_tab", null)
        set(value) = prefs.edit().putString("active_tab", value).apply()

    var sourceModeName: String?
        get() = prefs.getString("source_mode", null)
        set(value) = prefs.edit().putString("source_mode", value).apply()

    fun saveCar3DConfig(c: Car3DConfiguration) {
        prefs.edit()
            .putString("c3d_preset", c.preset.name)
            .putString("c3d_paint", c.paintHex)
            .putFloat("c3d_rim_scale", c.rimScale)
            .putFloat("c3d_susp_y", c.suspY)
            .putInt("c3d_studio", c.studioThemeIdx)
            .putFloat("c3d_susp_mm", c.suspensionMm)
            .putFloat("c3d_rim_in", c.wheelRimInches)
            .putFloat("c3d_width", c.bodyWidthScale)
            .putBoolean("c3d_spoiler", c.hasSpoiler)
            .putBoolean("c3d_underglow", c.hasUnderglow)
            .putBoolean("c3d_hood", c.hoodOpen)
            .putBoolean("c3d_doors", c.doorsOpen)
            .putBoolean("c3d_rotate", c.autoRotate)
            .putString("c3d_theme", c.theme.name)
            .putLong("c3d_neon", c.neonColorHex)
            .putLong("c3d_body", c.bodyColorHex)
            .apply()
    }

    fun loadCar3DConfig(): Car3DConfiguration {
        val d = Car3DConfiguration()
        if (!prefs.contains("c3d_preset")) return d
        val preset = runCatching { CarBodyPreset.valueOf(prefs.getString("c3d_preset", "")!!) }
            .getOrDefault(d.preset)
        val theme = runCatching { NeonViewTheme.valueOf(prefs.getString("c3d_theme", "")!!) }
            .getOrDefault(d.theme)
        return d.copy(
            preset = preset,
            profileNodes = Car3DConfiguration.getPresetNodes(preset),
            paintHex = prefs.getString("c3d_paint", d.paintHex) ?: d.paintHex,
            rimScale = prefs.getFloat("c3d_rim_scale", d.rimScale),
            suspY = prefs.getFloat("c3d_susp_y", d.suspY),
            studioThemeIdx = prefs.getInt("c3d_studio", d.studioThemeIdx),
            suspensionMm = prefs.getFloat("c3d_susp_mm", d.suspensionMm),
            wheelRimInches = prefs.getFloat("c3d_rim_in", d.wheelRimInches),
            bodyWidthScale = prefs.getFloat("c3d_width", d.bodyWidthScale),
            hasSpoiler = prefs.getBoolean("c3d_spoiler", d.hasSpoiler),
            hasUnderglow = prefs.getBoolean("c3d_underglow", d.hasUnderglow),
            hoodOpen = prefs.getBoolean("c3d_hood", d.hoodOpen),
            doorsOpen = prefs.getBoolean("c3d_doors", d.doorsOpen),
            autoRotate = prefs.getBoolean("c3d_rotate", d.autoRotate),
            theme = theme,
            neonColorHex = prefs.getLong("c3d_neon", d.neonColorHex),
            bodyColorHex = prefs.getLong("c3d_body", d.bodyColorHex)
        )
    }
}
