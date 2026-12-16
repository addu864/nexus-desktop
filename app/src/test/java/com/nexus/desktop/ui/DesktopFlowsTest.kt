package com.nexus.desktop.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.geometry.Offset
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nexus.desktop.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Whole-app flows on Robolectric (JVM): Start menu, Nexus windows, switcher, settings. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-land")
class DesktopFlowsTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun openFromStart(title: String) {
        rule.onNodeWithContentDescription("Start").performClick()
        rule.onNodeWithText("Search apps", substring = true).performTextInput(title)
        rule.onAllNodes(hasText(title) and !hasSetTextAction())[0].performClick()
        rule.waitForIdle()
    }

    @Test fun startMenuOpensAndSearches() {
        rule.onNodeWithContentDescription("Start").performClick()
        rule.onNodeWithText("Search apps", substring = true).assertExists()
        rule.onNodeWithText("Search apps", substring = true).performTextInput("Files")
        rule.onNode(hasText("File Explorer") and !hasSetTextAction()).assertExists()
    }

    @Test fun openMinimizeRestoreAndCloseWindow() {
        openFromStart("Notes")
        rule.onAllNodes(hasContentDescription("Notes window", substring = true)).assertCountEquals(2) // window + taskbar entry
        rule.onNodeWithContentDescription("Minimize").performClick()
        rule.onAllNodes(hasContentDescription("Notes window", substring = true)).assertCountEquals(1) // taskbar entry only
        rule.onAllNodes(hasContentDescription("Notes window", substring = true))[0].performClick() // taskbar entry restores
        rule.onAllNodes(hasContentDescription("Notes window", substring = true)).assertCountEquals(2)
        rule.onNodeWithContentDescription("Close").performClick()
        rule.onAllNodes(hasContentDescription("Notes window", substring = true)).assertCountEquals(0)
    }

    @Test fun switcherListsNexusWindows() {
        openFromStart("System info")
        rule.onNodeWithContentDescription("Task View").performClick()
        rule.onNodeWithContentDescription("Close System info").assertExists()
        rule.onNodeWithContentDescription("Switch to System info").performClick()
        rule.onAllNodes(hasContentDescription("System info window", substring = true)).assertCountEquals(2)
    }

    @Test fun settingsWindowShowsSections() {
        openFromStart("Settings")
        rule.onNodeWithText("Power & battery").assertExists()
        rule.onNodeWithContentDescription("Personalization").performClick()
        rule.onNodeWithText("Accent color").assertExists()
        rule.onNodeWithText("Ice").assertExists()
        rule.onNodeWithContentDescription("Privacy & security").performScrollTo().performClick()
        rule.onNodeWithText("Notification access").assertExists()
    }

    @Test fun quickSettingsFlyout() {
        rule.onNodeWithContentDescription("Quick settings", substring = true).performClick()
        rule.onNodeWithText("Quick settings").assertExists()
        rule.onNodeWithText("All settings").assertExists()
    }

    @Test fun desktopMenuOpensInWindowAndCloses() {
        rule.onRoot().performTouchInput { longClick(Offset(300f, 300f)) }
        rule.waitForIdle()
        rule.onNodeWithText("Refresh").assertExists()
        rule.onNodeWithText("Sort by name").assertExists()
        rule.onNodeWithText("Refresh").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Refresh").assertDoesNotExist()
    }

    @Test fun animeThemesPageSwitchesThemeLive() {
        openFromStart("Settings")
        rule.onNodeWithContentDescription("Anime Themes").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Jujutsu Kaisen-inspired, coming soon", substring = true).performScrollTo().assertExists()
        rule.onNodeWithContentDescription("One Piece-inspired", substring = true).performScrollTo().performClick()
        rule.waitForIdle()
        rule.waitUntil(5_000) { rule.onAllNodes(hasContentDescription("One Piece-inspired, in use", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Switch back to standard Nexus")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Switch back to standard Nexus").performScrollTo().performClick()
        rule.waitForIdle()
        rule.waitUntil(5_000) { rule.onAllNodes(hasContentDescription("Nexus (standard), in use", substring = true)).fetchSemanticsNodes().isNotEmpty() }
    }
}
