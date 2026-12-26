package com.aicfo.feature.tax

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.AppCurrency
import com.aicfo.core.model.MoneyFormatter
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * What the tax screen shows (ADR-0084; ADR-0072 §2 and §5, P-02, P-07).
 *
 * Why:  ADR-0072 kept tax off every screen until one rendered what the estimate leaves out **as
 *       prominently as the figure**. That condition is what turned the flag on, so it is pinned
 *       here: the limitations appear, and they appear above the slab working. The rest is P-02 —
 *       the verdict with its margin, both totals, the break-even and the engine's evidence line.
 * What: the verdict and margin; the limitations' position; the engine's own limitation for a high
 *       income; the old-regime case; the evidence; the disabled button with no salary.
 * Result: every figure on screen comes with its limits and its source.
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 */
@RunWith(RobolectricTestRunner::class)
class TaxScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the verdict names the lower regime and what it saves`() {
        show(TaxUiState(estimate = FakeTaxRepository.TYPICAL))

        composeRule.onNodeWithText("The new regime is lower").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("by ${MoneyFormatter.format(FakeTaxRepository.TYPICAL.margin, AppCurrency.INR)}")
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `what the estimate leaves out sits above the slab working`() {
        show(TaxUiState(estimate = FakeTaxRepository.TYPICAL))

        val order = textsInOrder()
        val limits = order.indexOf("What this estimate leaves out")
        val working = order.indexOf("Gross salary")

        assertTrue("limitations ($limits) must come before the working ($working)", limits in 0 until working)
        composeRule.onNodeWithText(
            "Salary only. Interest, rent, business income and capital gains are not included.",
            substring = true,
        )
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "An estimate to help you choose, not filing advice. Your payroll team or a CA has the final word.",
            substring = true,
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `an income above the surcharge threshold says the real tax is higher`() {
        show(TaxUiState(estimate = FakeTaxRepository.HIGH_INCOME))

        composeRule.onNodeWithText(
            "Your income is above the surcharge threshold. Surcharge is not included, " +
                "so your real tax is higher than shown.",
            substring = true,
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `both totals are the engine's figures`() {
        val estimate = FakeTaxRepository.TYPICAL
        show(TaxUiState(estimate = estimate))

        // CfoStatTile draws its label in capitals.
        composeRule.onNodeWithText("Old regime total").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText(MoneyFormatter.format(estimate.old.totalTax, AppCurrency.INR))[0].assertExists()
        composeRule.onAllNodesWithText(MoneyFormatter.format(estimate.new.totalTax, AppCurrency.INR))[0].assertExists()
    }

    @Test
    fun `the break-even says how much more deduction the old regime needs`() {
        val estimate = FakeTaxRepository.TYPICAL
        val more = requireNotNull(estimate.breakEvenDeductions) { "the fixture must have a break-even" }
        show(TaxUiState(estimate = estimate))

        composeRule.onNodeWithText(
            "The old regime would only win with ${MoneyFormatter.format(
                more,
                AppCurrency.INR,
            )} more in deductions than you entered.",
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `when the old regime wins the screen says so`() {
        show(TaxUiState(estimate = FakeTaxRepository.OLD_WINS))

        composeRule.onNodeWithText("The old regime is lower").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("With the deductions you entered, the old regime is ahead.")
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the evidence line names the engine and the rules year`() {
        val estimate = FakeTaxRepository.TYPICAL
        show(TaxUiState(estimate = estimate))

        composeRule.onNodeWithText("How is this worked out?").performScrollTo().performClick()
        val expected =
            "From ${estimate.provenance.engineId} v${estimate.provenance.engineVersion}, " +
                "tax rules FY ${estimate.fyRulesVersion}"
        composeRule.onNodeWithText(expected).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `with no salary the compare button is dead and no figure is shown`() {
        show(TaxUiState())

        composeRule.onNodeWithText("Compare the regimes").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("What this estimate leaves out").assertDoesNotExist()
    }

    /**
     * Result: every text on screen, in composition order — the order a reader scrolls through.
     * Why:    off-screen nodes in a scrolling column report no useful bounds under Robolectric, but
     *         the semantics tree keeps them in the order they were laid out.
     */
    private fun textsInOrder(): List<String> {
        val out = mutableListOf<String>()

        fun walk(node: SemanticsNode) {
            node.config.getOrNull(SemanticsProperties.Text)?.forEach { out += it.text }
            node.children.forEach(::walk)
        }
        walk(composeRule.onRoot(useUnmergedTree = true).fetchSemanticsNode())
        return out
    }

    private fun show(uiState: TaxUiState) {
        composeRule.setContent { CfoTheme { TaxContent(uiState = uiState, onEvent = {}, onDone = {}) } }
    }
}
