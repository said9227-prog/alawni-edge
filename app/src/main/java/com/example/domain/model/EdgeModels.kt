package com.example.domain.model

enum class HandleSide {
  LEFT,
  RIGHT,
}

enum class HandleShape {
  PILL,
  CAPSULE,
  TAB,
}

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

enum class AppLanguage {
  SYSTEM,
  EN,
  AR,
}

enum class PanelBackgroundStyle {
  GLASS_DARK,
  GLASS_LIGHT,
  SOLID_SURFACE,
  ACCENT_TINT,
}

enum class EdgePanelSection {
  APPS,
  RECENT,
  FAVORITES,
  TOOLS,
  CONTACTS,
  CLIPBOARD,
  SHORTCUTS,
}

enum class EdgeGestureType {
  SWIPE_IN,
  SWIPE_OUT,
  TAP,
  LONG_PRESS,
  DOUBLE_TAP,
  SWIPE_DOWN,
  SWIPE_UP,
}

enum class EdgeGestureAction {
  OPEN_PANEL,
  CLOSE_PANEL,
  OPEN_FAVORITES,
  OPEN_TOOLS,
  OPEN_APPS,
  OPEN_RECENT,
  OPEN_CLIPBOARD,
  LAUNCH_LAST_APP,
  TOGGLE_FLASHLIGHT,
  TAKE_SCREENSHOT,
  NONE,
}

data class EdgeSettings(
  val onboardingCompleted: Boolean = false,
  val handleSide: HandleSide = HandleSide.RIGHT,
  val handleVerticalPosition: Float = 0.42f,
  val handleWidthDp: Int = 10,
  val handleHeightDp: Int = 96,
  val handleOpacity: Float = 0.85f,
  val handleColorArgb: Long = 0xFF38BDF8L,
  val handleShape: HandleShape = HandleShape.PILL,
  val handleTemporarilyHidden: Boolean = false,
  val panelWidthDp: Int = 264,
  val panelHeightFraction: Float = 0.72f,
  val panelColumns: Int = 3,
  val panelIconSizeDp: Int = 44,
  val panelItemSpacingDp: Int = 10,
  val panelOpacity: Float = 0.94f,
  val panelBackgroundStyle: PanelBackgroundStyle = PanelBackgroundStyle.GLASS_DARK,
  val themeMode: ThemeMode = ThemeMode.DARK,
  val appLanguage: AppLanguage = AppLanguage.SYSTEM,
  val accentColorArgb: Long = 0xFF38BDF8L,
  val hapticFeedbackEnabled: Boolean = true,
  val animationsEnabled: Boolean = true,
  val lowPowerMode: Boolean = false,
  val startOnBoot: Boolean = false,
  val activeProfileId: String = "personal",
  val clipboardMaxItems: Int = 25,
  val swipeInAction: EdgeGestureAction = EdgeGestureAction.OPEN_PANEL,
  val swipeOutAction: EdgeGestureAction = EdgeGestureAction.CLOSE_PANEL,
  val tapAction: EdgeGestureAction = EdgeGestureAction.OPEN_PANEL,
  val longPressAction: EdgeGestureAction = EdgeGestureAction.OPEN_FAVORITES,
  val doubleTapAction: EdgeGestureAction = EdgeGestureAction.LAUNCH_LAST_APP,
  val swipeDownAction: EdgeGestureAction = EdgeGestureAction.OPEN_TOOLS,
  val swipeUpAction: EdgeGestureAction = EdgeGestureAction.OPEN_APPS,
) {
  fun actionFor(gesture: EdgeGestureType): EdgeGestureAction =
    when (gesture) {
      EdgeGestureType.SWIPE_IN -> swipeInAction
      EdgeGestureType.SWIPE_OUT -> swipeOutAction
      EdgeGestureType.TAP -> tapAction
      EdgeGestureType.LONG_PRESS -> longPressAction
      EdgeGestureType.DOUBLE_TAP -> doubleTapAction
      EdgeGestureType.SWIPE_DOWN -> swipeDownAction
      EdgeGestureType.SWIPE_UP -> swipeUpAction
    }
}
