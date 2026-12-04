package com.aicfo.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoScreenHeader
import com.aicfo.core.designsystem.component.CfoTopBar
import com.aicfo.core.designsystem.component.LocalHeaderAction
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The privacy toggle's place in the screen header, and its glyphs (UI audit 2026-12-03).
 *
 * Why:  the toggle used to float over the nav graph. Scrolled content slid under it, and it drew a
 *       magnifying glass that read as search. The fix moves it into the headers through
 *       [LocalHeaderAction] and gives it eye glyphs. These tests pin both: where the control
 *       appears, which action wins when a screen has its own, and that the two states differ.
 * What: [CfoScreenHeader] and [CfoTopBar] with and without a provided action; the toggle's label,
 *       state and callback; the two eye vectors.
 * Result: the toggle disappearing from headers, or overriding a screen's own action, fails here.
 * Changelog: 2026-12-03 — Created for the UI audit.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class HeaderActionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Result: a string from this module's resources. Input: [id]. Output: the resolved text. */
    private fun text(id: Int): String = compose.activity.getString(id)

    /** Input: none. Output: asserts the screen header renders the provided action beside its title. */
    @Test
    fun `the screen header shows the app-wide action`() {
        compose.setContent {
            CfoTheme {
                CompositionLocalProvider(LocalHeaderAction provides { Box(Modifier.testTag(ACTION)) }) {
                    CfoScreenHeader(title = "Home")
                }
            }
        }

        compose.onNodeWithText("Home").assertIsDisplayed()
        compose.onNodeWithTag(ACTION).assertExists()
    }

    /** Input: none. Output: asserts a header with nothing provided renders its title alone. */
    @Test
    fun `with nothing provided the header is the title alone`() {
        compose.setContent { CfoTheme { CfoScreenHeader(title = "Home", subtitle = "Today") } }

        compose.onNodeWithText("Home").assertIsDisplayed()
        compose.onNodeWithText("Today").assertIsDisplayed()
        compose.onNodeWithTag(ACTION).assertDoesNotExist()
    }

    /** Input: none. Output: asserts a top bar without an action of its own shows the provided one. */
    @Test
    fun `a top bar with no action shows the app-wide one`() {
        compose.setContent {
            CfoTheme {
                CompositionLocalProvider(LocalHeaderAction provides { Box(Modifier.testTag(ACTION)) }) {
                    CfoTopBar(title = "Your debts", onBack = {})
                }
            }
        }

        compose.onNodeWithTag(ACTION).assertExists()
    }

    /**
     * Input:  a top bar that passes its own action while one is also provided.
     * Output: asserts the screen's own action renders and the app-wide one does not.
     *
     * Why:    the chat screen uses that slot for its own control; the toggle must not take it over.
     */
    @Test
    fun `a screen's own top-bar action wins`() {
        compose.setContent {
            CfoTheme {
                CompositionLocalProvider(LocalHeaderAction provides { Box(Modifier.testTag(ACTION)) }) {
                    CfoTopBar(title = "Chat", onBack = {}, action = { Text("Own") })
                }
            }
        }

        compose.onNodeWithText("Own").assertIsDisplayed()
        compose.onNodeWithTag(ACTION).assertDoesNotExist()
    }

    /** Input: the toggle, amounts visible. Output: asserts its label, its "off" state, and the callback. */
    @Test
    fun `the toggle names itself, reports its state and flips it`() {
        val toggled = mutableListOf<Boolean>()
        compose.setContent { CfoTheme { CfoPrivacyBlurToggle(blurred = false, onToggle = { toggled += it }) } }

        compose.onNodeWithContentDescription(text(R.string.privacy_blur_toggle)).assertIsDisplayed()
        compose.onNode(stateIs(text(R.string.privacy_blur_state_off))).performClick()

        assertEquals(listOf(true), toggled)
    }

    /** Input: the toggle, amounts hidden. Output: asserts it reports "on" and a tap asks to unhide. */
    @Test
    fun `a blurred toggle reports on and asks to unhide`() {
        val toggled = mutableListOf<Boolean>()
        compose.setContent { CfoTheme { CfoPrivacyBlurToggle(blurred = true, onToggle = { toggled += it }) } }

        compose.onNode(stateIs(text(R.string.privacy_blur_state_on))).performClick()

        assertEquals(listOf(false), toggled)
    }

    /**
     * Input:  the two eye glyphs.
     * Output: asserts they are distinct 24dp vectors.
     *
     * Why:    the state must read in greyscale, so the two glyphs have to differ in shape, not colour.
     */
    @Test
    fun `the two eyes are different 24dp glyphs`() {
        val visible = CfoIcons.AmountsVisible
        val hidden = CfoIcons.AmountsHidden

        assertNotEquals(visible.root, hidden.root)
        assertEquals(24.dp, visible.defaultWidth)
        assertEquals(24.dp, hidden.defaultHeight)
    }

    /** Result: a matcher on a node's state description. Input: [state]. Output: the matcher. */
    private fun stateIs(state: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state)

    private companion object {
        const val ACTION = "header_action"
    }
}
