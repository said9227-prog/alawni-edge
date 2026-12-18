package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.navigation.AlawniAppShell
import com.example.ui.theme.AlawniEdgeTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.util.LocaleHelper

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val settings by viewModel.settings.collectAsStateWithLifecycle()
      val baseContext = LocalContext.current
      val localizedContext =
        remember(baseContext, settings.appLanguage) {
          LocaleHelper.localizedContext(baseContext, settings.appLanguage)
        }
      val layoutDirection =
        remember(baseContext, settings.appLanguage) {
          LocaleHelper.layoutDirectionFor(baseContext, settings.appLanguage)
        }

      AlawniEdgeTheme(
        themeMode = settings.themeMode,
        accentColorArgb = settings.accentColorArgb,
      ) {
        CompositionLocalProvider(
          LocalContext provides localizedContext,
          LocalLayoutDirection provides layoutDirection,
        ) {
          AlawniAppShell(viewModel = viewModel)
        }
      }
    }
  }
}
