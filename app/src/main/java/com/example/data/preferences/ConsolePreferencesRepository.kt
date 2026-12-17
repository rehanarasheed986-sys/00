package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.PerformanceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.zayonDataStore: DataStore<Preferences> by preferencesDataStore(name = "zayon_prefs")

enum class ThemePreference(val label: String) {
  DARK("Obsidian Dark"),
  LIGHT("Tactical Light"),
  SYSTEM("System")
}

enum class CrosshairStyle(val label: String) {
  DOT("Precision Dot"),
  CROSS("Tactical Cross"),
  CIRCLE("Holo Circle"),
  BRACKETS("Cyber Brackets")
}

data class ConsolePreferences(
  val defaultPerformanceMode: PerformanceMode = PerformanceMode.BALANCED,
  val thermalAlertCelsius: Float = 42.0f,
  val useFahrenheit: Boolean = false,
  val autoDndOnLaunch: Boolean = true,
  val showOverlayDock: Boolean = true,
  val crosshairStyle: CrosshairStyle = CrosshairStyle.CROSS,
  val crosshairColorIndex: Int = 0,
  val crosshairSizeDp: Float = 28f,
  val aimAssistRingEnabled: Boolean = true,
  val dragShotSensitivity: Float = 1.35f,
  val ffMaxSuperSmoothEnabled: Boolean = true,
  val themePreference: ThemePreference = ThemePreference.DARK
)

class ConsolePreferencesRepository(private val context: Context) {
  private object Keys {
    val DEFAULT_MODE = stringPreferencesKey("default_mode")
    val THERMAL_ALERT_C = floatPreferencesKey("thermal_alert_c")
    val USE_FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
    val AUTO_DND = booleanPreferencesKey("auto_dnd")
    val SHOW_DOCK = booleanPreferencesKey("show_dock")
    val CROSSHAIR_STYLE = intPreferencesKey("crosshair_style")
    val CROSSHAIR_COLOR = intPreferencesKey("crosshair_color")
    val CROSSHAIR_SIZE = floatPreferencesKey("crosshair_size")
    val AIM_ASSIST_RING = booleanPreferencesKey("aim_assist_ring")
    val DRAG_SHOT_SENS = floatPreferencesKey("drag_shot_sens")
    val FFMAX_SUPER_SMOOTH = booleanPreferencesKey("ffmax_super_smooth")
    val THEME_PREF = stringPreferencesKey("theme_pref")
  }

  val preferences: Flow<ConsolePreferences> =
    context.zayonDataStore.data.map { prefs ->
      val modeName = prefs[Keys.DEFAULT_MODE] ?: PerformanceMode.BALANCED.name
      val themeName = prefs[Keys.THEME_PREF] ?: ThemePreference.DARK.name
      val styleIdx = (prefs[Keys.CROSSHAIR_STYLE] ?: 1).coerceIn(0, CrosshairStyle.entries.lastIndex)
      ConsolePreferences(
        defaultPerformanceMode =
          runCatching { PerformanceMode.valueOf(modeName) }.getOrDefault(PerformanceMode.BALANCED),
        thermalAlertCelsius = prefs[Keys.THERMAL_ALERT_C] ?: 42.0f,
        useFahrenheit = prefs[Keys.USE_FAHRENHEIT] ?: false,
        autoDndOnLaunch = prefs[Keys.AUTO_DND] ?: true,
        showOverlayDock = prefs[Keys.SHOW_DOCK] ?: true,
        crosshairStyle = CrosshairStyle.entries[styleIdx],
        crosshairColorIndex = prefs[Keys.CROSSHAIR_COLOR] ?: 0,
        crosshairSizeDp = prefs[Keys.CROSSHAIR_SIZE] ?: 28f,
        aimAssistRingEnabled = prefs[Keys.AIM_ASSIST_RING] ?: true,
        dragShotSensitivity = prefs[Keys.DRAG_SHOT_SENS] ?: 1.35f,
        ffMaxSuperSmoothEnabled = prefs[Keys.FFMAX_SUPER_SMOOTH] ?: true,
        themePreference =
          runCatching { ThemePreference.valueOf(themeName) }.getOrDefault(ThemePreference.DARK)
      )
    }

  suspend fun setDefaultPerformanceMode(mode: PerformanceMode) {
    context.zayonDataStore.edit { it[Keys.DEFAULT_MODE] = mode.name }
  }

  suspend fun setThermalAlertCelsius(tempC: Float) {
    context.zayonDataStore.edit { it[Keys.THERMAL_ALERT_C] = tempC }
  }

  suspend fun setUseFahrenheit(useFahrenheit: Boolean) {
    context.zayonDataStore.edit { it[Keys.USE_FAHRENHEIT] = useFahrenheit }
  }

  suspend fun setAutoDndOnLaunch(enabled: Boolean) {
    context.zayonDataStore.edit { it[Keys.AUTO_DND] = enabled }
  }

  suspend fun setShowOverlayDock(enabled: Boolean) {
    context.zayonDataStore.edit { it[Keys.SHOW_DOCK] = enabled }
  }

  suspend fun setCrosshairConfig(style: CrosshairStyle, colorIndex: Int, sizeDp: Float) {
    context.zayonDataStore.edit {
      it[Keys.CROSSHAIR_STYLE] = style.ordinal
      it[Keys.CROSSHAIR_COLOR] = colorIndex
      it[Keys.CROSSHAIR_SIZE] = sizeDp
    }
  }

  suspend fun setAimAssistConfig(ringEnabled: Boolean, dragSensitivity: Float) {
    context.zayonDataStore.edit {
      it[Keys.AIM_ASSIST_RING] = ringEnabled
      it[Keys.DRAG_SHOT_SENS] = dragSensitivity
    }
  }

  suspend fun setFfMaxSuperSmoothEnabled(enabled: Boolean) {
    context.zayonDataStore.edit { it[Keys.FFMAX_SUPER_SMOOTH] = enabled }
  }

  suspend fun setThemePreference(theme: ThemePreference) {
    context.zayonDataStore.edit { it[Keys.THEME_PREF] = theme.name }
  }
}
