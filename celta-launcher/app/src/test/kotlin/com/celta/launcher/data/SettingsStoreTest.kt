package com.celta.launcher.data

import android.content.Context
import android.content.SharedPreferences
import com.celta.launcher.model.Car3DConfiguration
import com.celta.launcher.model.CarBodyPreset
import com.celta.launcher.model.NeonViewTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import junit.framework.TestCase.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsStoreTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var context: Context
    private lateinit var prefs: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor
    private lateinit var settingsStore: SettingsStore

    @Before
    fun setUp() {
        editor = mockk(relaxed = true) {
            every { putString(any(), any()) } returns this
            every { putFloat(any(), any()) } returns this
            every { putInt(any(), any()) } returns this
            every { putBoolean(any(), any()) } returns this
            every { putLong(any(), any()) } returns this
        }
        prefs = mockk(relaxed = true) {
            every { edit() } returns editor
        }
        context = mockk(relaxed = true) {
            every { getSharedPreferences("celta_settings_prefs", Context.MODE_PRIVATE) } returns prefs
        }
        settingsStore = SettingsStore(context = context, ioDispatcher = testDispatcher)
    }

    @Test
    fun `saveActiveTabName e saveSourceModeName persistem strings no SharedPreferences Editor`() =
        runTest(testDispatcher) {
            // Arrange
            every { prefs.getString("active_tab", null) } returns "DIAGNOSTICS"
            every { prefs.getString("source_mode", null) } returns "USB_SERIAL"

            // Act
            settingsStore.saveActiveTabName("DIAGNOSTICS")
            settingsStore.saveSourceModeName("USB_SERIAL")

            // Assert
            verify(exactly = 1) { editor.putString("active_tab", "DIAGNOSTICS") }
            verify(exactly = 1) { editor.putString("source_mode", "USB_SERIAL") }
            verify(exactly = 2) { editor.apply() }
            assertEquals("DIAGNOSTICS", settingsStore.loadActiveTabName())
            assertEquals("USB_SERIAL", settingsStore.loadSourceModeName())
        }

    @Test
    fun `saveCar3DConfig grava todas as propriedades da configuracao 3D no Editor`() =
        runTest(testDispatcher) {
            // Arrange
            val config = Car3DConfiguration(
                preset = CarBodyPreset.TRACK_GT,
                paintHex = "#ef4444",
                rimScale = 1.24f,
                suspY = -0.10f,
                studioThemeIdx = 2,
                suspensionMm = -25f,
                wheelRimInches = 18f,
                bodyWidthScale = 1.08f,
                hasSpoiler = false,
                hasUnderglow = true,
                hoodOpen = true,
                doorsOpen = false,
                autoRotate = false,
                theme = NeonViewTheme.THERMAL,
                neonColorHex = 0xFFFF0055,
                bodyColorHex = 0xFF101820
            )

            // Act
            settingsStore.saveCar3DConfig(config)

            // Assert
            verify(exactly = 1) { editor.putString("c3d_preset", "TRACK_GT") }
            verify(exactly = 1) { editor.putString("c3d_paint", "#ef4444") }
            verify(exactly = 1) { editor.putFloat("c3d_rim_scale", 1.24f) }
            verify(exactly = 1) { editor.putFloat("c3d_susp_y", -0.10f) }
            verify(exactly = 1) { editor.putInt("c3d_studio", 2) }
            verify(exactly = 1) { editor.putFloat("c3d_susp_mm", -25f) }
            verify(exactly = 1) { editor.putFloat("c3d_rim_in", 18f) }
            verify(exactly = 1) { editor.putFloat("c3d_width", 1.08f) }
            verify(exactly = 1) { editor.putBoolean("c3d_spoiler", false) }
            verify(exactly = 1) { editor.putBoolean("c3d_underglow", true) }
            verify(exactly = 1) { editor.putBoolean("c3d_hood", true) }
            verify(exactly = 1) { editor.putBoolean("c3d_doors", false) }
            verify(exactly = 1) { editor.putBoolean("c3d_rotate", false) }
            verify(exactly = 1) { editor.putString("c3d_theme", "THERMAL") }
            verify(exactly = 1) { editor.putLong("c3d_neon", 0xFFFF0055) }
            verify(exactly = 1) { editor.putLong("c3d_body", 0xFF101820) }
            verify(exactly = 1) { editor.apply() }
        }

    @Test
    fun `loadCar3DConfig reconstroi valores salvos e faz fallback seguro quando enum salvo esta corrompido`() {
        // Arrange: Caso feliz com enums válidos
        val defaults = Car3DConfiguration()
        every { prefs.contains("c3d_preset") } returns true
        every { prefs.getString("c3d_preset", "") } returns "COUPE_LOW"
        every { prefs.getString("c3d_theme", "") } returns "BLUEPRINT"
        every { prefs.getString("c3d_paint", defaults.paintHex) } returns "#112233"
        every { prefs.getFloat("c3d_rim_scale", defaults.rimScale) } returns 1.18f
        every { prefs.getFloat("c3d_susp_y", defaults.suspY) } returns -0.05f
        every { prefs.getInt("c3d_studio", defaults.studioThemeIdx) } returns 1
        every { prefs.getFloat("c3d_susp_mm", defaults.suspensionMm) } returns -15f
        every { prefs.getFloat("c3d_rim_in", defaults.wheelRimInches) } returns 17f
        every { prefs.getFloat("c3d_width", defaults.bodyWidthScale) } returns 1.05f
        every { prefs.getBoolean("c3d_spoiler", defaults.hasSpoiler) } returns true
        every { prefs.getBoolean("c3d_underglow", defaults.hasUnderglow) } returns false
        every { prefs.getBoolean("c3d_hood", defaults.hoodOpen) } returns false
        every { prefs.getBoolean("c3d_doors", defaults.doorsOpen) } returns true
        every { prefs.getBoolean("c3d_rotate", defaults.autoRotate) } returns false
        every { prefs.getLong("c3d_neon", defaults.neonColorHex) } returns 0xFF00FFAA
        every { prefs.getLong("c3d_body", defaults.bodyColorHex) } returns 0xFF223344

        // Act 1: Carregamento com valores válidos
        val loadedValid = settingsStore.loadCar3DConfig()

        // Assert 1
        assertEquals(CarBodyPreset.COUPE_LOW, loadedValid.preset)
        assertEquals(NeonViewTheme.BLUEPRINT, loadedValid.theme)
        assertEquals("#112233", loadedValid.paintHex)
        assertEquals(17f, loadedValid.wheelRimInches, 0.001f)
        assertEquals(true, loadedValid.doorsOpen)

        // Arrange 2: Caso de borda (Art. III.2) — Enums corrompidos/inválidos no banco local
        every { prefs.getString("c3d_preset", "") } returns "PRESET_CORROMPIDO_INVALIDO"
        every { prefs.getString("c3d_theme", "") } returns "TEMA_INEXISTENTE"

        // Act 2: Carregamento resiliente com fallback
        val loadedFallback = settingsStore.loadCar3DConfig()

        // Assert 2: Deve aplicar fallback seguro para os defaults sem lançar exceção
        assertEquals(CarBodyPreset.STOCK_2010, loadedFallback.preset)
        assertEquals(NeonViewTheme.NEON, loadedFallback.theme)
        assertEquals("#112233", loadedFallback.paintHex)
    }
}
