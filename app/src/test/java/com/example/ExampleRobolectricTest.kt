package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches ALAWNI EDGE in English and Arabic`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("ALAWNI EDGE", context.getString(R.string.app_name))

    val arConfig =
      Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag("ar")) }
    val arContext = context.createConfigurationContext(arConfig)
    assertEquals("العوني إيدج", arContext.getString(R.string.app_name))
  }
}
