package com.aicfo.app.navigation

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.aicfo.app.R
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The Rekhon bottom bar and quick-actions sheet (ADR-0083; FR-TXN-002).
 *
 * Why:  the bar replaced the FAB on the five tab roots, so it now carries FR-TXN-002's promise —
 *       add-transaction one tap away — and the design's quick-actions sheet has to stay reachable
 *       for TalkBack users, for whom a long-press is invisible.
 * What: tab selection, the one-tap add, the long-press and the named accessibility action, and
 *       the sheet's navigation.
 * Result: a regression in any of them fails here.
 * Changelog: 2026-11-25 — Created.
 *            2026-12-24 — Every tab is named for a screen reader (screen review).
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1200dp")
class CfoBottomBarTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun text(id: Int): String = compose.activity.getString(id)

    /** Input: [selected] and recorders. Output: the bar under test. */
    private fun bar(
        selected: TopLevelTab = TopLevelTab.HOME,
        onTab: (TopLevelTab) -> Unit = {},
        onAdd: () -> Unit = {},
        onMore: () -> Unit = {},
    ) = compose.setContent {
        CfoTheme { CfoBottomBar(selected = selected, onTabSelected = onTab, onAdd = onAdd, onMoreActions = onMore) }
    }

    @Test
    fun `every tab is shown and the current one is selected`() {
        bar(selected = TopLevelTab.PLAN)

        TopLevelTab.entries.forEach { compose.onNodeWithText(text(it.labelRes)).assertExists() }
        compose.onNodeWithTag("${TAG_TAB_PREFIX}PLAN").assertIsSelected()
    }

    /**
     * Input:  the bar with Home selected.
     * Output: asserts each unselected tab's icon carries the tab's name, and the selected one does
     *         not repeat it. An unselected label is drawn at zero alpha, which Android leaves out of
     *         the accessibility tree, so without this three of the four tabs were unnamed buttons.
     */
    @Test
    fun `a tab without a visible label is still named for a screen reader`() {
        bar(selected = TopLevelTab.HOME)

        TopLevelTab.entries.filter { it != TopLevelTab.HOME }.forEach { tab ->
            compose.onNodeWithTag("$TAG_TAB_PREFIX${tab.name}").assertContentDescriptionEquals(text(tab.labelRes))
        }
        compose.onAllNodesWithContentDescription(text(TopLevelTab.HOME.labelRes)).assertCountEquals(0)
    }

    @Test
    fun `tapping a tab asks for that tab`() {
        var chosen: TopLevelTab? = null
        bar(onTab = { chosen = it })

        compose.onNodeWithText(text(R.string.tab_reports)).performClick()

        assertEquals(TopLevelTab.REPORTS, chosen)
    }

    @Test
    fun `one tap on add opens capture, keeping FR-TXN-002`() {
        var added = 0
        var more = 0
        bar(onAdd = { added++ }, onMore = { more++ })

        compose.onNodeWithTag(TAG_ADD).performClick()

        assertEquals(1, added)
        assertEquals("a tap must not open the sheet", 0, more)
    }

    @Test
    fun `a long press on add opens the quick actions`() {
        var more = 0
        bar(onMore = { more++ })

        compose.onNodeWithTag(TAG_ADD).performTouchInput { longClick() }

        assertEquals(1, more)
    }

    @Test
    fun `the quick actions are a named accessibility action`() {
        var more = 0
        bar(onMore = { more++ })

        val actions = compose.onNodeWithTag(TAG_ADD).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        val action = actions.single { it.label == text(R.string.quick_more_actions) }
        assertTrue(action.action())

        assertEquals(1, more)
    }

    @Test
    fun `the sheet navigates to each create flow`() {
        val visited = mutableListOf<CfoRoute>()
        compose.setContent { CfoTheme { QuickActionsSheet(onNavigate = { visited += it }, onDismiss = {}) } }

        compose.onNodeWithText(text(R.string.quick_scan_receipt)).performClick()
        compose.onNodeWithText(text(R.string.quick_bank_messages)).performClick()
        compose.onNodeWithText(text(R.string.quick_new_account)).performClick()
        compose.onNodeWithText(text(R.string.quick_set_goal)).performClick()
        compose.onNodeWithText(text(R.string.quick_ask_assistant)).performClick()

        assertEquals(
            listOf(CfoRoute.ReceiptReview, CfoRoute.SmsDrafts, CfoRoute.AccountEditor(), CfoRoute.Goals, CfoRoute.Chat),
            visited,
        )
    }
}
