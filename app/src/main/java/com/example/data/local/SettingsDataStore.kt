package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.EdgeGestureAction
import com.example.domain.model.EdgeSettings
import com.example.domain.model.HandleShape
import com.example.domain.model.HandleSide
import com.example.domain.model.PanelBackgroundStyle
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.edgeSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "alawni_edge_settings"
)

class SettingsDataStore(private val context: Context) {

  private object Keys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val HANDLE_SIDE = stringPreferencesKey("handle_side")
    val HANDLE_VERTICAL_POS = floatPreferencesKey("handle_vertical_pos")
    val HANDLE_WIDTH_DP = intPreferencesKey("handle_width_dp")
    val HANDLE_HEIGHT_DP = intPreferencesKey("handle_height_dp")
    val HANDLE_OPACITY = floatPreferencesKey("handle_opacity")
    val HANDLE_COLOR_ARGB = longPreferencesKey("handle_color_argb")
    val HANDLE_SHAPE = stringPreferencesKey("handle_shape")
    val HANDLE_TEMP_HIDDEN = booleanPreferencesKey("handle_temp_hidden")
    val PANEL_WIDTH_DP = intPreferencesKey("panel_width_dp")
    val PANEL_HEIGHT_FRACTION = floatPreferencesKey("panel_height_fraction")
    val PANEL_COLUMNS = intPreferencesKey("panel_columns")
    val PANEL_ICON_SIZE_DP = intPreferencesKey("panel_icon_size_dp")
    val PANEL_ITEM_SPACING_DP = intPreferencesKey("panel_item_spacing_dp")
    val PANEL_OPACITY = floatPreferencesKey("panel_opacity")
    val PANEL_BG_STYLE = stringPreferencesKey("panel_bg_style")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val APP_LANGUAGE = stringPreferencesKey("app_language")
    val ACCENT_COLOR_ARGB = longPreferencesKey("accent_color_argb")
    val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
    val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
    val LOW_POWER_MODE = booleanPreferencesKey("low_power_mode")
    val START_ON_BOOT = booleanPreferencesKey("start_on_boot")
    val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
    val CLIPBOARD_MAX_ITEMS = intPreferencesKey("clipboard_max_items")
    val GESTURE_SWIPE_IN = stringPreferencesKey("gesture_swipe_in")
    val GESTURE_SWIPE_OUT = stringPreferencesKey("gesture_swipe_out")
    val GESTURE_TAP = stringPreferencesKey("gesture_tap")
    val GESTURE_LONG_PRESS = stringPreferencesKey("gesture_long_press")
    val GESTURE_DOUBLE_TAP = stringPreferencesKey("gesture_double_tap")
    val GESTURE_SWIPE_DOWN = stringPreferencesKey("gesture_swipe_down")
    val GESTURE_SWIPE_UP = stringPreferencesKey("gesture_swipe_up")
  }

  val settingsFlow: Flow<EdgeSettings> =
    context.edgeSettingsDataStore.data.map { prefs ->
      EdgeSettings(
        onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        handleSide = enumOrDefault(prefs[Keys.HANDLE_SIDE], HandleSide.RIGHT),
        handleVerticalPosition = (prefs[Keys.HANDLE_VERTICAL_POS] ?: 0.42f).coerceIn(0.1f, 0.9f),
        handleWidthDp = (prefs[Keys.HANDLE_WIDTH_DP] ?: 10).coerceIn(6, 20),
        handleHeightDp = (prefs[Keys.HANDLE_HEIGHT_DP] ?: 96).coerceIn(56, 180),
        handleOpacity = (prefs[Keys.HANDLE_OPACITY] ?: 0.85f).coerceIn(0.25f, 1f),
        handleColorArgb = prefs[Keys.HANDLE_COLOR_ARGB] ?: 0xFF38BDF8L,
        handleShape = enumOrDefault(prefs[Keys.HANDLE_SHAPE], HandleShape.PILL),
        handleTemporarilyHidden = prefs[Keys.HANDLE_TEMP_HIDDEN] ?: false,
        panelWidthDp = (prefs[Keys.PANEL_WIDTH_DP] ?: 264).coerceIn(200, 340),
        panelHeightFraction = (prefs[Keys.PANEL_HEIGHT_FRACTION] ?: 0.72f).coerceIn(0.45f, 0.92f),
        panelColumns = (prefs[Keys.PANEL_COLUMNS] ?: 3).coerceIn(2, 4),
        panelIconSizeDp = (prefs[Keys.PANEL_ICON_SIZE_DP] ?: 44).coerceIn(32, 60),
        panelItemSpacingDp = (prefs[Keys.PANEL_ITEM_SPACING_DP] ?: 10).coerceIn(4, 20),
        panelOpacity = (prefs[Keys.PANEL_OPACITY] ?: 0.94f).coerceIn(0.55f, 1f),
        panelBackgroundStyle =
          enumOrDefault(prefs[Keys.PANEL_BG_STYLE], PanelBackgroundStyle.GLASS_DARK),
        themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.DARK),
        appLanguage = enumOrDefault(prefs[Keys.APP_LANGUAGE], AppLanguage.SYSTEM),
        accentColorArgb = prefs[Keys.ACCENT_COLOR_ARGB] ?: 0xFF38BDF8L,
        hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
        animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
        lowPowerMode = prefs[Keys.LOW_POWER_MODE] ?: false,
        startOnBoot = prefs[Keys.START_ON_BOOT] ?: false,
        activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "personal",
        clipboardMaxItems = (prefs[Keys.CLIPBOARD_MAX_ITEMS] ?: 25).coerceIn(5, 100),
        swipeInAction = enumOrDefault(prefs[Keys.GESTURE_SWIPE_IN], EdgeGestureAction.OPEN_PANEL),
        swipeOutAction =
          enumOrDefault(prefs[Keys.GESTURE_SWIPE_OUT], EdgeGestureAction.CLOSE_PANEL),
        tapAction = enumOrDefault(prefs[Keys.GESTURE_TAP], EdgeGestureAction.OPEN_PANEL),
        longPressAction =
          enumOrDefault(prefs[Keys.GESTURE_LONG_PRESS], EdgeGestureAction.OPEN_FAVORITES),
        doubleTapAction =
          enumOrDefault(prefs[Keys.GESTURE_DOUBLE_TAP], EdgeGestureAction.LAUNCH_LAST_APP),
        swipeDownAction =
          enumOrDefault(prefs[Keys.GESTURE_SWIPE_DOWN], EdgeGestureAction.OPEN_TOOLS),
        swipeUpAction = enumOrDefault(prefs[Keys.GESTURE_SWIPE_UP], EdgeGestureAction.OPEN_APPS),
      )
    }

  suspend fun update(transform: (EdgeSettings) -> EdgeSettings) {
    context.edgeSettingsDataStore.edit { prefs ->
      val current =
        EdgeSettings(
          onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
          handleSide = enumOrDefault(prefs[Keys.HANDLE_SIDE], HandleSide.RIGHT),
          handleVerticalPosition = prefs[Keys.HANDLE_VERTICAL_POS] ?: 0.42f,
          handleWidthDp = prefs[Keys.HANDLE_WIDTH_DP] ?: 10,
          handleHeightDp = prefs[Keys.HANDLE_HEIGHT_DP] ?: 96,
          handleOpacity = prefs[Keys.HANDLE_OPACITY] ?: 0.85f,
          handleColorArgb = prefs[Keys.HANDLE_COLOR_ARGB] ?: 0xFF38BDF8L,
          handleShape = enumOrDefault(prefs[Keys.HANDLE_SHAPE], HandleShape.PILL),
          handleTemporarilyHidden = prefs[Keys.HANDLE_TEMP_HIDDEN] ?: false,
          panelWidthDp = prefs[Keys.PANEL_WIDTH_DP] ?: 264,
          panelHeightFraction = prefs[Keys.PANEL_HEIGHT_FRACTION] ?: 0.72f,
          panelColumns = prefs[Keys.PANEL_COLUMNS] ?: 3,
          panelIconSizeDp = prefs[Keys.PANEL_ICON_SIZE_DP] ?: 44,
          panelItemSpacingDp = prefs[Keys.PANEL_ITEM_SPACING_DP] ?: 10,
          panelOpacity = prefs[Keys.PANEL_OPACITY] ?: 0.94f,
          panelBackgroundStyle =
            enumOrDefault(prefs[Keys.PANEL_BG_STYLE], PanelBackgroundStyle.GLASS_DARK),
          themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.DARK),
          appLanguage = enumOrDefault(prefs[Keys.APP_LANGUAGE], AppLanguage.SYSTEM),
          accentColorArgb = prefs[Keys.ACCENT_COLOR_ARGB] ?: 0xFF38BDF8L,
          hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
          animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
          lowPowerMode = prefs[Keys.LOW_POWER_MODE] ?: false,
          startOnBoot = prefs[Keys.START_ON_BOOT] ?: false,
          activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "personal",
          clipboardMaxItems = prefs[Keys.CLIPBOARD_MAX_ITEMS] ?: 25,
          swipeInAction = enumOrDefault(prefs[Keys.GESTURE_SWIPE_IN], EdgeGestureAction.OPEN_PANEL),
          swipeOutAction =
            enumOrDefault(prefs[Keys.GESTURE_SWIPE_OUT], EdgeGestureAction.CLOSE_PANEL),
          tapAction = enumOrDefault(prefs[Keys.GESTURE_TAP], EdgeGestureAction.OPEN_PANEL),
          longPressAction =
            enumOrDefault(prefs[Keys.GESTURE_LONG_PRESS], EdgeGestureAction.OPEN_FAVORITES),
          doubleTapAction =
            enumOrDefault(prefs[Keys.GESTURE_DOUBLE_TAP], EdgeGestureAction.LAUNCH_LAST_APP),
          swipeDownAction =
            enumOrDefault(prefs[Keys.GESTURE_SWIPE_DOWN], EdgeGestureAction.OPEN_TOOLS),
          swipeUpAction = enumOrDefault(prefs[Keys.GESTURE_SWIPE_UP], EdgeGestureAction.OPEN_APPS),
        )
      val next = transform(current)
      prefs[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
      prefs[Keys.HANDLE_SIDE] = next.handleSide.name
      prefs[Keys.HANDLE_VERTICAL_POS] = next.handleVerticalPosition.coerceIn(0.1f, 0.9f)
      prefs[Keys.HANDLE_WIDTH_DP] = next.handleWidthDp.coerceIn(6, 20)
      prefs[Keys.HANDLE_HEIGHT_DP] = next.handleHeightDp.coerceIn(56, 180)
      prefs[Keys.HANDLE_OPACITY] = next.handleOpacity.coerceIn(0.25f, 1f)
      prefs[Keys.HANDLE_COLOR_ARGB] = next.handleColorArgb
      prefs[Keys.HANDLE_SHAPE] = next.handleShape.name
      prefs[Keys.HANDLE_TEMP_HIDDEN] = next.handleTemporarilyHidden
      prefs[Keys.PANEL_WIDTH_DP] = next.panelWidthDp.coerceIn(200, 340)
      prefs[Keys.PANEL_HEIGHT_FRACTION] = next.panelHeightFraction.coerceIn(0.45f, 0.92f)
      prefs[Keys.PANEL_COLUMNS] = next.panelColumns.coerceIn(2, 4)
      prefs[Keys.PANEL_ICON_SIZE_DP] = next.panelIconSizeDp.coerceIn(32, 60)
      prefs[Keys.PANEL_ITEM_SPACING_DP] = next.panelItemSpacingDp.coerceIn(4, 20)
      prefs[Keys.PANEL_OPACITY] = next.panelOpacity.coerceIn(0.55f, 1f)
      prefs[Keys.PANEL_BG_STYLE] = next.panelBackgroundStyle.name
      prefs[Keys.THEME_MODE] = next.themeMode.name
      prefs[Keys.APP_LANGUAGE] = next.appLanguage.name
      prefs[Keys.ACCENT_COLOR_ARGB] = next.accentColorArgb
      prefs[Keys.HAPTIC_ENABLED] = next.hapticFeedbackEnabled
      prefs[Keys.ANIMATIONS_ENABLED] = next.animationsEnabled
      prefs[Keys.LOW_POWER_MODE] = next.lowPowerMode
      prefs[Keys.START_ON_BOOT] = next.startOnBoot
      prefs[Keys.ACTIVE_PROFILE_ID] = next.activeProfileId
      prefs[Keys.CLIPBOARD_MAX_ITEMS] = next.clipboardMaxItems.coerceIn(5, 100)
      prefs[Keys.GESTURE_SWIPE_IN] = next.swipeInAction.name
      prefs[Keys.GESTURE_SWIPE_OUT] = next.swipeOutAction.name
      prefs[Keys.GESTURE_TAP] = next.tapAction.name
      prefs[Keys.GESTURE_LONG_PRESS] = next.longPressAction.name
      prefs[Keys.GESTURE_DOUBLE_TAP] = next.doubleTapAction.name
      prefs[Keys.GESTURE_SWIPE_DOWN] = next.swipeDownAction.name
      prefs[Keys.GESTURE_SWIPE_UP] = next.swipeUpAction.name
    }
  }

  private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T =
    if (raw == null) default else runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
}
