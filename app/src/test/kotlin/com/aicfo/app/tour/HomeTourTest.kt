package com.aicfo.app.tour

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.aicfo.app.CfoYouButton
import com.aicfo.app.R
import com.aicfo.app.navigation.CfoBottomBar
import com.aicfo.app.navigation.TopLevelTab
import com.aicfo.core.designsystem.component.CfoTourTarget
import com.aicfo.core.designsystem.component.cfoTourTarget
import com.aicfo.core.designsystem.theme.CfoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The Home tour, driven over the real bottom bar and You button.
 *
 * Why:  the targets are marked in other files. If a mark is lost the step silently disappears, so the
 *       count of steps is asserted against the real controls.
 * What: walking forward and back, every way out, a missing target, and leaving Home.
 * Result: a tour that skips a control, traps the user or outlives Home fails here.
 * Changelog: 2026-12-31 — Created for the Home tour.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class HomeTourTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var isActive by mutableStateOf(true)
    private var hasLedger by mutableStateOf(true)
    private var finished = 0
    private var added = 0

    /** Result: a string from this module. Input: [id]; [args]. Output: the resolved text. */
    private fun text(
        id: Int,
        vararg args: Any,
    ): String = compose.activity.getString(id, *args)

    /** Draws a stand-in Home: the real You button and bar, and a ledger header below the fold. */
    private fun home() {
        compose.setContent {
            CfoTheme {
                TourStage(isActive = isActive, onFinish = { finished++ }) {
                    Column(Modifier.fillMaxSize()) {
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                            CfoYouButton(onClick = {}, modifier = Modifier.cfoTourTarget(CfoTourTarget.SETTINGS))
                            Spacer(Modifier.height(1_500.dp))
                            if (hasLedger) Text(LEDGER, Modifier.cfoTourTarget(CfoTourTarget.SEARCH))
                        }
                        CfoBottomBar(TopLevelTab.HOME, onTabSelected = {}, onAdd = { added++ }, onMoreActions = {})
                    }
                }
            }
        }
    }

    /** Asserts [step] is showing as number [number] of [count]. */
    private fun assertStep(
        step: TourStep,
        number: Int,
        count: Int,
    ) {
        compose.onNodeWithText(text(step.titleRes)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.tour_progress, number, count)).assertIsDisplayed()
    }

    private fun tap(id: Int) = compose.onNodeWithText(text(id)).performClick()

    @Test
    fun `it walks every step in order and Done ends it`() {
        home()

        TourStep.entries.forEachIndexed { index, step ->
            assertStep(step, index + 1, TourStep.entries.size)
            if (step != TourStep.entries.last()) tap(R.string.tour_next)
        }
        compose.onNodeWithText(text(R.string.tour_skip)).assertDoesNotExist()
        tap(R.string.tour_done)

        assertEquals(1, finished)
    }

    @Test
    fun `Back returns to the step before, and the first step has none`() {
        home()
        compose.onNodeWithText(text(R.string.tour_back)).assertDoesNotExist()

        tap(R.string.tour_next)
        tap(R.string.tour_back)

        assertStep(TourStep.CREATE, 1, 4)
    }

    @Test
    fun `Skip ends it from the first step`() {
        home()
        tap(R.string.tour_skip)
        assertEquals(1, finished)
    }

    @Test
    fun `the system Back button ends it`() {
        home()
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        assertEquals(1, finished)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `Escape ends it`() {
        home()
        compose.onNodeWithText(text(R.string.tour_next)).requestFocus()
        compose.onNodeWithText(text(R.string.tour_next)).performKeyInput { pressKey(Key.Escape) }
        assertEquals(1, finished)
    }

    @Test
    fun `with no transactions the search step is left out`() {
        hasLedger = false
        home()

        assertStep(TourStep.CREATE, 1, 3)
        tap(R.string.tour_next)
        assertStep(TourStep.REPORTS, 2, 3)
    }

    @Test
    fun `a target that goes away mid-step moves on to the next`() {
        home()
        tap(R.string.tour_next)
        assertStep(TourStep.SEARCH, 2, 4)

        hasLedger = false

        assertStep(TourStep.REPORTS, 2, 3)
    }

    @Test
    fun `leaving Home takes the mask away without ending the tour`() {
        home()
        isActive = false

        compose.onNodeWithTag(TAG_TOUR_BUBBLE).assertDoesNotExist()
        compose.onNodeWithText(LEDGER).assertExists()
        assertEquals(0, finished)
    }

    @Test
    fun `nothing to point at means no mask`() {
        compose.setContent { CfoTheme { TourStage(isActive = true, onFinish = {}) { Text(LEDGER) } } }

        compose.onNodeWithTag(TAG_TOUR_BUBBLE).assertDoesNotExist()
        compose.onNodeWithText(LEDGER).assertIsDisplayed()
    }

    @Test
    fun `the screen behind takes no taps and is hidden from a screen reader`() {
        home()

        compose.onNodeWithText(LEDGER).assertDoesNotExist()
        compose.onRoot().performTouchInput { click(Offset(centerX, bottom - 40)) }

        assertEquals(0, added)
        assertEquals(0, finished)
    }

    private companion object {
        const val LEDGER = "Recent activity"
    }
}
