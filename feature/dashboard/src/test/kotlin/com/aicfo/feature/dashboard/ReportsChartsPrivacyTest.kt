package com.aicfo.feature.dashboard

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.aicfo.core.designsystem.component.LocalPrivacyBlur
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The Reports charts under Hide amounts (P-01; Laws of UX review 2026-12-03, open item 7).
 * Why:    a bar's length is a ratio of two amounts. With the blur on, the sentences show masks,
 *         so a chart that still drew "spent nearly all of it" would leak what the masks hide.
 * What:   the cash-flow bars and the needs/wants bar, drawn with the blur off and on.
 * Result: the charts exist with the blur off and are absent with it on.
 * Changelog: 2026-12-04 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class ReportsChartsPrivacyTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `cash-flow bars draw with the blur off`() {
        showCashFlow(blurred = false)

        compose.onNodeWithContentDescription("Received").assertExists()
    }

    @Test
    fun `cash-flow bars draw nothing with the blur on`() {
        showCashFlow(blurred = true)

        compose.onNodeWithContentDescription("Received").assertDoesNotExist()
        compose.onNodeWithContentDescription("Spent").assertDoesNotExist()
    }

    @Test
    fun `the needs and wants bar draws nothing with the blur on`() {
        showNeedsWants(blurred = true)

        compose.onNodeWithContentDescription(ACTUAL).assertDoesNotExist()
    }

    @Test
    fun `the needs and wants bar draws with the blur off`() {
        showNeedsWants(blurred = false)

        compose.onNodeWithContentDescription(ACTUAL).assertExists()
    }

    /** Input: [blurred] — the Hide amounts setting. Output: the cash-flow bars on screen. */
    private fun showCashFlow(blurred: Boolean) {
        compose.setContent {
            CfoTheme {
                CompositionLocalProvider(LocalPrivacyBlur provides blurred) {
                    CashFlowBars(income = Money(50_000_00L), expense = Money(42_000_00L))
                }
            }
        }
    }

    /** Input: [blurred] — the Hide amounts setting. Output: the needs/wants bar on screen. */
    private fun showNeedsWants(blurred: Boolean) {
        compose.setContent {
            CfoTheme {
                CompositionLocalProvider(LocalPrivacyBlur provides blurred) {
                    NeedsWantsBar(
                        needs = 20_000_00L,
                        wants = 15_000_00L,
                        third = 5_000_00L,
                        thirdLabel = R.string.reports_legend_kept,
                        description = R.string.reports_actual_chart_description,
                    )
                }
            }
        }
    }

    private companion object {
        const val ACTUAL = "How this month's spending splits between needs, wants and what you kept"
    }
}
