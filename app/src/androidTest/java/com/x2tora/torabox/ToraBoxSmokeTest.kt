package com.x2tora.torabox

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ToraBoxSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun str(resId: Int): String = composeRule.activity.getString(resId)

    private fun waitForHomeReady() {
        val settingsCd = str(R.string.cd_settings_backup)
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            composeRule.onAllNodesWithContentDescription(settingsCd)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    @Test
    fun startup_showsHomeAndPrimaryControls() {
        waitForHomeReady()
        assertTrue(composeRule.onAllNodesWithText(str(R.string.nav_shipments)).fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText(str(R.string.nav_detect)).fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText(str(R.string.nav_archive)).fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText(str(R.string.nav_report)).fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithContentDescription(str(R.string.cd_register_waybill)).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun navigatePrimaryTabs_switchesScreensCleanly() {
        waitForHomeReady()

        composeRule.onNodeWithText(str(R.string.nav_detect)).performClick()
        val detectSubtitle = str(R.string.header_detect_subtitle)
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText(detectSubtitle).fetchSemanticsNodes().isNotEmpty()
        }

        val archiveLabel = str(R.string.nav_archive)
        composeRule.onNodeWithText(archiveLabel).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText(archiveLabel).fetchSemanticsNodes().size >= 2
        }

        composeRule.onNodeWithText(str(R.string.nav_report)).performClick()
        val reportSubtitle = str(R.string.header_report_subtitle)
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText(reportSubtitle).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText(str(R.string.nav_shipments)).performClick()
        val appName = str(R.string.app_name)
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText(appName).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithContentDescription(str(R.string.cd_register_waybill)).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun openQuickAddAndSettings_renderWithoutCrashing() {
        waitForHomeReady()

        composeRule.onNodeWithContentDescription(str(R.string.cd_register_waybill)).performClick()
        val quickAddTitle = str(R.string.quick_add_title)
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText(quickAddTitle).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithText(str(R.string.quick_add_submit)).fetchSemanticsNodes().isNotEmpty())

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText(quickAddTitle).fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithContentDescription(str(R.string.cd_settings_backup)).performClick()
        val settingsTitle = str(R.string.settings_title)
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText(settingsTitle).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText(settingsTitle).onFirst().assertExists()
    }
}
