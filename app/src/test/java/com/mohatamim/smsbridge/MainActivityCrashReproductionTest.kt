package com.mohatamim.smsbridge

import android.os.Looper
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityCrashReproductionTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private fun drainUi() {
        composeTestRule.waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `launch MainActivity and navigate every primary and secondary screen without crashing`() {
        drainUi()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("onboarding_skip_button").fetchSemanticsNodes().isNotEmpty() ||
                composeTestRule.onAllNodesWithTag("nav_home").fetchSemanticsNodes().isNotEmpty()
        }
        drainUi()

        if (composeTestRule.onAllNodesWithTag("onboarding_skip_button").fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onNodeWithTag("onboarding_skip_button").performClick()
            drainUi()
            composeTestRule.onNodeWithTag("onboarding_finish_button").performClick()
            drainUi()
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("nav_queue").fetchSemanticsNodes().isNotEmpty()
        }
        drainUi()

        composeTestRule.onNodeWithTag("nav_queue").performClick()
        drainUi()

        composeTestRule.onNodeWithTag("nav_logs").performClick()
        drainUi()

        composeTestRule.onNodeWithTag("nav_settings").performClick()
        drainUi()

        composeTestRule.onNodeWithTag("settings_webhook_row").performClick()
        drainUi()
        composeTestRule.onNodeWithTag("webhook_guide_button").performClick()
        drainUi()
        composeTestRule.onNodeWithTag("guide_back_button").performClick()
        drainUi()
        composeTestRule.onNodeWithTag("webhook_back_button").performClick()
        drainUi()

        composeTestRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("settings_inbox_row"))
        composeTestRule.onNodeWithTag("settings_inbox_row").performClick()
        drainUi()
        composeTestRule.onNodeWithTag("inbox_back_button").performClick()
        drainUi()

        composeTestRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("settings_filters_row"))
        composeTestRule.onNodeWithTag("settings_filters_row").performClick()
        drainUi()
        composeTestRule.onNodeWithTag("filters_back_button").performClick()
        drainUi()

        composeTestRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("settings_about_row"))
        composeTestRule.onNodeWithTag("settings_about_row").performClick()
        drainUi()
        composeTestRule.onNodeWithTag("about_back_button").performClick()
        drainUi()
    }
}
