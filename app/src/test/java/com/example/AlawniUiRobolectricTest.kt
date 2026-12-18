package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AlawniUiRobolectricTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `critical user journey onboarding to home preview panel and customization`() {
    composeRule.waitForIdle()

    // Welcome screen -> Permissions -> Home
    composeRule
      .onNodeWithTag("welcome_get_started_btn")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    composeRule.waitForIdle()

    composeRule
      .onNodeWithTag("permissions_continue_btn")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    composeRule.waitForIdle()

    // Home dashboard open preview panel and close
    composeRule
      .onNodeWithTag("home_preview_panel_btn")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("panel_close_btn").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    // Navigate to Profiles and Customization via bottom/rail nav
    composeRule.onNodeWithTag("nav_profiles").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("nav_customization").performClick()
    composeRule.waitForIdle()
    composeRule
      .onNodeWithTag("customization_list")
      .performScrollToNode(hasTestTag("handle_side_left"))
    composeRule.onNodeWithTag("handle_side_left").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
  }
}
