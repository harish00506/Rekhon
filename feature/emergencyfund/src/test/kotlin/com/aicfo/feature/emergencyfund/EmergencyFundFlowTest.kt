package com.aicfo.feature.emergencyfund

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Money
import com.aicfo.data.repository.StoppedBill
import com.aicfo.domain.engines.emergencyfund.BillCycle
import com.aicfo.domain.engines.emergencyfund.CoverBill
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan
import com.aicfo.domain.engines.emergencyfund.EssentialsBasis
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Compose tests for the emergency-fund screen (issue 7.2; §21.5's "critical flows", §10.1).
 *
 * Why:  [EmergencyFundViewModelTest] proves what the state does; these prove the screen renders it.
 *       Five things only a rendered test catches:
 *
 *       - **the runway reaching the screen as a sentence a person can read.** It leaves the engine
 *         as `45000` basis points of a month, and "4.5 months of cover" is a conversion no state
 *         test can distinguish from a blank label;
 *       - **the evidence §10.1 requires** — which accounts counted as liquid, which categories as
 *         essential, and why M came out as it did. §10.1 says "every number in the explanation links
 *         to its evidence", and a card showing only "4.5 months" would not;
 *       - **the funded fund not being told to top up.** Issue 7.1 shipped a goal card reading "At
 *         ₹0.00 a month you get there 2026-08-30" — arithmetically true, and absurd. No assertion
 *         about a figure caught it. This one is about a sentence;
 *       - **the unknown state rendering an explanation rather than a zero**, which is the state
 *         every fresh install sees first;
 *       - **the screen existing at all.** Issue 6.7 found a whole market-data stack whose every
 *         layer shipped and whose editor field did not. A rendered test is what would have caught it.
 * What: the headline, the coach line, the evidence drawer, and both edge states.
 * Result: the screen is exercised on every `test` run, not only when a device is attached.
 * Changelog: 2026-09-02 — Created for issue 7.2.
 *            2026-12-29 — Stopping a bill, the bills waiting, and what an estimate may claim (ADR-0094).
 *
 * On the JVM via Robolectric, following `:feature:goals`' `GoalsFlowTest`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1600dp")
class EmergencyFundFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * ₹1,00,000 liquid against ₹40,000 of essentials is 2.5 months, and M is 6 on a steady income.
     * Output: asserts the headline, the target and the top-up all render as readable sentences.
     */
    @Test
    fun `the runway renders as months, not as basis points`() {
        setContent(FakeEmergencyFundRepository.plan())

        compose.onNodeWithText("2.5 months of cover").assertIsDisplayed()
        compose.onNodeWithText("Building up").assertIsDisplayed()
        // ₹2,40,000 target − ₹1,00,000 liquid = ₹1,40,000 over six months.
        compose.onNodeWithText("Target ₹2,40,000.00").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("₹23,333.34 a month closes it over 6 months").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("₹1,40,000.00 still to find").performScrollTo().assertIsDisplayed()
    }

    /**
     * Output: asserts §10.1's evidence is reachable and names all three of its parts.
     *
     * Collapsed first — the assertion that it is *not* shown before the tap is what makes the tap
     * meaningful rather than incidental.
     */
    @Test
    fun `the evidence drawer names the essentials, the multiplier and the accounts`() {
        setContent(FakeEmergencyFundRepository.plan())

        val essentialsLine =
            "A month of essentials: ₹40,000.00 — the middle month of what you actually spent on needs"
        compose.onNodeWithText(essentialsLine).assertDoesNotExistYet()

        compose.onNodeWithText("Show the working").performScrollTo().performClick()

        compose.onNodeWithText(essentialsLine).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(
            "Held for 6 months: 6 to start with, and nothing added — your income has been steady",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Counted as spendable today: HDFC Savings").performScrollTo().assertIsDisplayed()
        // The regression guard for a defect only the running app showed: this line rendered as
        // "Counted as essential: NEED", a domain token the user has met nowhere else in the app.
        compose.onNodeWithText("Counted as essential: everything you have categorised as a need")
            .performScrollTo().assertIsDisplayed()
        // The honest footnote for ADR-0034's deferral: a user with an FD is told why it is missing.
        compose.onNodeWithText(
            "Only savings and cash count for now. Deposits and investments are not included, so your " +
                "real cover may be longer than this.",
        ).performScrollTo().assertIsDisplayed()
    }

    /** Output: each part shows its amount, needs has no switch, and a tap sends the whole new choice. */
    @Test
    fun `each optional part of a month can be switched`() {
        val chosen = mutableListOf<EmergencyFundEvent>()
        setContent(FakeEmergencyFundRepository.plan(cover = FakeEmergencyFundRepository.COVER), chosen::add)

        // 719 × 365 ÷ 84 ÷ 12 is ₹260.35 a month, on top of ₹1,999.
        compose.onNodeWithText("Subscriptions and bills, ₹2,259.35 a month").performScrollTo().assertIsOn()
        compose.onNodeWithText("Needs besides bills").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Investments, ₹10,000.00 a month").performScrollTo().assertIsOff()
        compose.onNodeWithText("Wants, ₹9,000.00 a month").performScrollTo().performClick()

        assertEquals(listOf(EmergencyFundEvent.ChooseCover(EmergencyCoverChoice(wants = true))), chosen)
    }

    /** Output: bills beside an estimate are explained, not switchable, and not said to be typed by the user. */
    @Test
    fun `bills beside an estimate from income say they are not added yet`() {
        setContent(estimated(FakeEmergencyFundRepository.COVER.bills))

        compose.onNodeWithText("Wants: not known yet. This needs a few full months of records.")
            .performScrollTo().assertIsDisplayed()

        compose.onNodeWithText(
            "Needs are estimated from your income for now. Your bills, ₹2,259.35 a month, are not added on " +
                "top until there are three full months of records.",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Show the working").performScrollTo().performClick()
        compose.onNodeWithText("A month of essentials: ₹40,000.00 — an estimate from the income you entered")
            .performScrollTo().assertIsDisplayed()
    }

    /** Output: the working names the month the target is six of; with needs alone there is no such line. */
    @Test
    fun `the working adds up to the target when more than needs is counted`() {
        val plan = FakeEmergencyFundRepository.plan(cover = FakeEmergencyFundRepository.COVER)
        assertEquals(plan.target, plan.monthlyEssentials!! * plan.multiplierMonths)
        setContent(plan)

        compose.onNodeWithText("Show the working").performScrollTo().performClick()

        compose.onNodeWithText("One month of cover, with everything you count: ₹40,260.35")
            .performScrollTo().assertIsDisplayed()
    }

    /** Output: with an estimate and no bills there is no sentence about bills costing ₹0. */
    @Test
    fun `an estimate with no bills says nothing about them`() {
        setContent(estimated(emptyList()))

        compose.onNodeWithText("Needs are estimated from your income", substring = true).assertDoesNotExistYet()
        compose.onNodeWithText("No recurring bills are confirmed yet.", substring = true)
            .performScrollTo().assertIsDisplayed()
    }

    /** Output: each of two bills of one name has its own button, told apart by price. */
    @Test
    fun `two bills of one name are stopped by their own price`() {
        val chosen = mutableListOf<EmergencyFundEvent>()
        val twins =
            listOf(
                CoverBill("Netflix", Money(199_00L), BillCycle.Months(1), id = "rule:1"),
                CoverBill("Netflix", Money(649_00L), BillCycle.Months(1), id = "rule:2"),
            )
        val cover = FakeEmergencyFundRepository.COVER.copy(bills = twins)
        setContent(FakeEmergencyFundRepository.plan(cover = cover), chosen::add)

        compose.onNodeWithText("See each bill").performScrollTo().performClick()
        compose.onNodeWithContentDescription("No longer paying Netflix, ₹199.00 a month")
            .performScrollTo().performClick()

        assertEquals(listOf("rule:1"), chosen.map { (it as EmergencyFundEvent.StopBill).bill.id })
    }

    /** Output: folded until tapped; each of two bills of one name is told apart and resumed by its own id. */
    @Test
    fun `bills stopped earlier are listed and can be counted again`() {
        val chosen = mutableListOf<EmergencyFundEvent>()
        val plan = FakeEmergencyFundRepository.plan(cover = FakeEmergencyFundRepository.COVER)
        setContent(plan, chosen::add, EmergencyFundUiState(stoppedBills = STOPPED))
        compose.onNodeWithText("Netflix, ₹649.00 each time, stopped on 10 Nov 2026.").assertDoesNotExistYet()

        compose.onNodeWithText("Stopped bills").performScrollTo().performClick()
        compose.onNodeWithText("Netflix, ₹649.00 each time, stopped on 10 Nov 2026.")
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Count Netflix, ₹199.00 each time, again")
            .performScrollTo().performClick()

        assertEquals(listOf<EmergencyFundEvent>(EmergencyFundEvent.ResumeBill("rule:1")), chosen)
    }

    /** Output: right after a stop the way back is on screen without another tap; with none, no empty list. */
    @Test
    fun `a stop opens the stopped list`() {
        val plan = FakeEmergencyFundRepository.plan(cover = FakeEmergencyFundRepository.COVER)
        var state by mutableStateOf(EmergencyFundUiState(plan = plan, isLoading = false))
        compose.setContent {
            CfoTheme { EmergencyFundContent(state, onEvent = {}, onDone = {}, onOpenTransactions = {}) }
        }
        compose.onNodeWithText("Stopped bills").assertDoesNotExistYet()

        // One stopped long ago: folded. Then a stop on this visit opens the same list.
        state = state.copy(stoppedBills = STOPPED.take(1))
        compose.onNodeWithText("Stopped bills").performScrollTo().assertIsDisplayed()
        state = state.copy(stoppedBills = STOPPED, stopsMade = 1)

        compose.onNodeWithContentDescription("Count Netflix, ₹649.00 each time, again")
            .performScrollTo().assertIsDisplayed()
    }

    /** Output: bills waiting are mentioned beside confirmed ones, with a way to them, and without the old hint. */
    @Test
    fun `payments waiting to be confirmed are mentioned even when other bills are counted`() {
        val plan = FakeEmergencyFundRepository.plan(cover = FakeEmergencyFundRepository.COVER)
        var opened = 0
        setContent(plan, state = EmergencyFundUiState(billsWaiting = 2), onOpenTransactions = { opened++ })

        compose.onNodeWithText(
            "2 payments look recurring and are not counted yet. Confirm them under Transactions.",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("No recurring bills are confirmed yet.", substring = true).assertDoesNotExistYet()
        compose.onNodeWithText("Open Transactions").performScrollTo().performClick()

        assertEquals(1, opened)
    }

    /** Output: while needs are an estimate, confirming is not said to add the bill now. */
    @Test
    fun `beside an estimate a waiting payment is promised only for later`() {
        setContent(estimated(emptyList()), state = EmergencyFundUiState(billsWaiting = 1))

        compose.onNodeWithText(
            "1 payment looks recurring. If you confirm it under Transactions, it is counted once there are " +
                "three full months of records.",
        ).performScrollTo().assertIsDisplayed()
    }

    /**
     * Input:  a fund that covers its target exactly.
     * Output: asserts it says there is nothing more to put aside — **not** "₹0.00 a month closes it
     *         over 6 months", which is what a single top-up line would have produced.
     *
     * This is issue 7.1's defect, written down as a test before it could happen again.
     */
    @Test
    fun `a funded fund is not told to top up zero rupees a month`() {
        setContent(FakeEmergencyFundRepository.plan(liquid = Money(2_40_000_00L)))

        compose.onNodeWithText("Fully funded").assertIsDisplayed()
        compose.onNodeWithText("Nothing more to put aside").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("₹0.00 a month closes it over 6 months").assertDoesNotExistYet()
        compose.onNodeWithText("₹0.00 still to find").assertDoesNotExistYet()
    }

    /**
     * Input:  a profile the app has never watched spend.
     * Output: asserts an explanation, not a zero target and not an error.
     *
     * The first state every install is in. Rendering "Target ₹0.00" here would tell somebody with
     * nothing saved that their emergency fund is complete.
     */
    @Test
    fun `an unsizeable fund explains itself rather than showing a zero target`() {
        setContent(FakeEmergencyFundRepository.plan(essentials = null))

        compose.onNodeWithText("The app cannot work out your cover yet").assertIsDisplayed()
        compose.onNodeWithText("Not enough to go on yet").assertIsDisplayed()
        compose.onNodeWithText(
            "Record a few months of spending, or add your monthly income in Settings, and the app can " +
                "size this for you.",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Target ₹0.00").assertDoesNotExistYet()
        // Nor a measured "0% ready": the fake profile has money saved, and no target to divide it by.
        compose.onNodeWithText("0%").assertDoesNotExistYet()
    }

    /**
     * Output: asserts the rule citation and the disclaimer are both on the screen.
     *
     * P-02 forbids a black-box verdict and §11.1 requires the advisory framing; both are one line
     * each, and both are the kind of line that quietly disappears in a refactor.
     */
    @Test
    fun `the screen names its rules and frames itself as advice`() {
        setContent(FakeEmergencyFundRepository.plan())

        // The rules sit inside the working since the UI audit (2026-12-03): one tap shows them.
        compose.onNodeWithText("Show the working").performScrollTo().performClick()
        compose.onNodeWithText(RULES_LINE).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Worked out from what you have recorded. A guide, not advice about a product.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    /** Result: a fund whose needs are the estimate from income. Input: [bills]. Output: [EmergencyFundPlan]. */
    private fun estimated(bills: List<CoverBill>): EmergencyFundPlan =
        FakeEmergencyFundRepository.plan(
            basis = EssentialsBasis.DECLARED_ENVELOPE,
            cover =
                FakeEmergencyFundRepository.COVER.copy(
                    needsBesidesBills = null,
                    bills = bills,
                    wants = null,
                    wantsBesidesBills = null,
                ),
        )

    /**
     * Result: renders the screen's body around [plan].
     * Input:  [plan]; [onOther] — gets every event but the toggle; [state] — the rest of the state;
     *         [onOpenTransactions]. Output: none.
     */
    private fun setContent(
        plan: EmergencyFundPlan,
        onOther: (EmergencyFundEvent) -> Unit = {},
        state: EmergencyFundUiState = EmergencyFundUiState(),
        onOpenTransactions: () -> Unit = {},
    ) {
        compose.setContent {
            CfoTheme {
                var isOpen by rememberSaveable { mutableStateOf(false) }
                EmergencyFundContent(
                    uiState = state.copy(plan = plan, isEvidenceOpen = isOpen, isLoading = false),
                    onEvent = { if (it is EmergencyFundEvent.ToggleEvidence) isOpen = !isOpen else onOther(it) },
                    onDone = {},
                    onOpenTransactions = onOpenTransactions,
                )
            }
        }
    }

    /**
     * Asserts a node is absent.
     * Why:    named rather than inlined because three tests below assert an absence, and an absence
     *         asserted the wrong way — `assertIsNotDisplayed` on a node that does not exist — throws
     *         instead of passing.
     * Result: none. Input: the receiver. Output: none.
     */
    private fun SemanticsNodeInteraction.assertDoesNotExistYet() {
        assertDoesNotExist()
    }

    private companion object {
        /** Two bills of one name, newest first. */
        val STOPPED =
            listOf(
                StoppedBill("rule:2", "Netflix", Money(649_00L), "2026-11-10"),
                StoppedBill("rule:1", "Netflix", Money(199_00L), "2026-08-02"),
            )

        /** The rules the screen says shaped the figure (P-02). */
        const val RULES_LINE = "Rules RULE-EMF-MULT v1.0, RULE-EMF-COACH v1.0, RULE-EMF-COVER v1.0"
    }
}
