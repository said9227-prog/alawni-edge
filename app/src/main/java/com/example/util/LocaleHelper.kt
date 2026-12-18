package com.example.util

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.unit.LayoutDirection
import com.example.domain.model.AppLanguage
import com.example.domain.model.EdgeGestureAction
import com.example.domain.model.EdgeGestureType
import com.example.domain.model.EdgePanelSection
import com.example.domain.model.EdgeProfile
import com.example.domain.model.QuickToolType
import java.util.Locale

object LocaleHelper {

  fun localizedContext(base: Context, language: AppLanguage): Context {
    val locale =
      when (language) {
        AppLanguage.SYSTEM -> return base
        AppLanguage.EN -> Locale("en")
        AppLanguage.AR -> Locale("ar")
      }
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    config.setLayoutDirection(locale)
    return base.createConfigurationContext(config)
  }

  fun layoutDirectionFor(base: Context, language: AppLanguage): LayoutDirection {
    val isRtl =
      when (language) {
        AppLanguage.AR -> true
        AppLanguage.EN -> false
        AppLanguage.SYSTEM ->
          base.resources.configuration.locales[0]?.language == "ar"
      }
    return if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  }

  fun isArabic(base: Context, language: AppLanguage): Boolean =
    layoutDirectionFor(base, language) == LayoutDirection.Rtl

  fun profileDisplayName(profile: EdgeProfile, isArabic: Boolean): String =
    if (isArabic && profile.nameAr.isNotBlank()) profile.nameAr else profile.name

  fun sectionLabel(section: EdgePanelSection, isArabic: Boolean): String =
    if (isArabic) {
      when (section) {
        EdgePanelSection.APPS -> "التطبيقات"
        EdgePanelSection.RECENT -> "الأخيرة"
        EdgePanelSection.FAVORITES -> "المفضلة"
        EdgePanelSection.TOOLS -> "الأدوات"
        EdgePanelSection.CONTACTS -> "جهات الاتصال"
        EdgePanelSection.CLIPBOARD -> "الحافظة"
        EdgePanelSection.SHORTCUTS -> "الاختصارات"
      }
    } else {
      when (section) {
        EdgePanelSection.APPS -> "Apps"
        EdgePanelSection.RECENT -> "Recent"
        EdgePanelSection.FAVORITES -> "Favorites"
        EdgePanelSection.TOOLS -> "Tools"
        EdgePanelSection.CONTACTS -> "Contacts"
        EdgePanelSection.CLIPBOARD -> "Clipboard"
        EdgePanelSection.SHORTCUTS -> "Shortcuts"
      }
    }

  fun toolLabel(tool: QuickToolType, isArabic: Boolean): String =
    if (isArabic) {
      when (tool) {
        QuickToolType.FLASHLIGHT -> "الكشاف"
        QuickToolType.CALCULATOR -> "الآلة الحاسبة"
        QuickToolType.CAMERA -> "الكاميرا"
        QuickToolType.VOICE_RECORDER -> "مسجل الصوت"
        QuickToolType.SCREENSHOT -> "لقطة شاشة"
        QuickToolType.TIMER -> "المؤقت"
        QuickToolType.NOTES -> "الملاحظات"
        QuickToolType.VOLUME_SETTINGS -> "الصوت"
        QuickToolType.WIFI_SETTINGS -> "Wi-Fi"
        QuickToolType.BLUETOOTH_SETTINGS -> "Bluetooth"
        QuickToolType.SYSTEM_SETTINGS -> "الإعدادات"
      }
    } else {
      when (tool) {
        QuickToolType.FLASHLIGHT -> "Flashlight"
        QuickToolType.CALCULATOR -> "Calculator"
        QuickToolType.CAMERA -> "Camera"
        QuickToolType.VOICE_RECORDER -> "Recorder"
        QuickToolType.SCREENSHOT -> "Screenshot"
        QuickToolType.TIMER -> "Timer"
        QuickToolType.NOTES -> "Notes"
        QuickToolType.VOLUME_SETTINGS -> "Volume"
        QuickToolType.WIFI_SETTINGS -> "Wi-Fi"
        QuickToolType.BLUETOOTH_SETTINGS -> "Bluetooth"
        QuickToolType.SYSTEM_SETTINGS -> "Settings"
      }
    }

  fun gestureLabel(gesture: EdgeGestureType, isArabic: Boolean): String =
    if (isArabic) {
      when (gesture) {
        EdgeGestureType.SWIPE_IN -> "السحب للداخل"
        EdgeGestureType.SWIPE_OUT -> "السحب للخارج"
        EdgeGestureType.TAP -> "ضغطة واحدة"
        EdgeGestureType.LONG_PRESS -> "الضغط المطوّل"
        EdgeGestureType.DOUBLE_TAP -> "النقر المزدوج"
        EdgeGestureType.SWIPE_DOWN -> "السحب للأسفل"
        EdgeGestureType.SWIPE_UP -> "السحب للأعلى"
      }
    } else {
      when (gesture) {
        EdgeGestureType.SWIPE_IN -> "Swipe In"
        EdgeGestureType.SWIPE_OUT -> "Swipe Out"
        EdgeGestureType.TAP -> "Tap"
        EdgeGestureType.LONG_PRESS -> "Long Press"
        EdgeGestureType.DOUBLE_TAP -> "Double Tap"
        EdgeGestureType.SWIPE_DOWN -> "Swipe Down"
        EdgeGestureType.SWIPE_UP -> "Swipe Up"
      }
    }

  fun gestureActionLabel(action: EdgeGestureAction, isArabic: Boolean): String =
    if (isArabic) {
      when (action) {
        EdgeGestureAction.OPEN_PANEL -> "فتح اللوحة"
        EdgeGestureAction.CLOSE_PANEL -> "إغلاق اللوحة"
        EdgeGestureAction.OPEN_FAVORITES -> "فتح المفضلة"
        EdgeGestureAction.OPEN_TOOLS -> "فتح الأدوات"
        EdgeGestureAction.OPEN_APPS -> "فتح التطبيقات"
        EdgeGestureAction.OPEN_RECENT -> "فتح الأخيرة"
        EdgeGestureAction.OPEN_CLIPBOARD -> "فتح الحافظة"
        EdgeGestureAction.LAUNCH_LAST_APP -> "فتح آخر تطبيق"
        EdgeGestureAction.TOGGLE_FLASHLIGHT -> "تبديل الكشاف"
        EdgeGestureAction.TAKE_SCREENSHOT -> "لقطة شاشة"
        EdgeGestureAction.NONE -> "بلا إجراء"
      }
    } else {
      when (action) {
        EdgeGestureAction.OPEN_PANEL -> "Open Panel"
        EdgeGestureAction.CLOSE_PANEL -> "Close Panel"
        EdgeGestureAction.OPEN_FAVORITES -> "Open Favorites"
        EdgeGestureAction.OPEN_TOOLS -> "Open Tools"
        EdgeGestureAction.OPEN_APPS -> "Open Apps"
        EdgeGestureAction.OPEN_RECENT -> "Open Recent"
        EdgeGestureAction.OPEN_CLIPBOARD -> "Open Clipboard"
        EdgeGestureAction.LAUNCH_LAST_APP -> "Launch Last App"
        EdgeGestureAction.TOGGLE_FLASHLIGHT -> "Toggle Flashlight"
        EdgeGestureAction.TAKE_SCREENSHOT -> "Take Screenshot"
        EdgeGestureAction.NONE -> "None"
      }
    }
}
