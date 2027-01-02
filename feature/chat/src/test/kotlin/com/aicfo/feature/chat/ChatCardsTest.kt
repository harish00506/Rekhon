package com.aicfo.feature.chat

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Money
import com.aicfo.core.model.Payday
import com.aicfo.data.repository.ChatCard
import com.aicfo.data.repository.ChatCardChange
import com.aicfo.domain.engines.chat.ToolName
import com.aicfo.domain.engines.chat.ToolRegistry
import com.aicfo.domain.engines.emergencyfund.CoverPart
import com.aicfo.domain.engines.emergencyfund.CoverState
import com.aicfo.domain.engines.emergencyfund.MonthlyBill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * What each chat card puts in front of a person, and what a touch on it sends (ADR-0094; P-02, P-07).
 *
 * Why:  the figures are proven in the engines. Only here can a switch be wired to the wrong part, a
 *       slider hand back an amount, or a save button appear when there is nothing to save.
 * Changelog: 2026-12-28 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class ChatCardsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val changes = mutableListOf<ChatCardChange>()
    private var saves = 0

    @Test
    fun `the fund card shows the target and when it would be full`() {
        render(ChatCardFixtures.fund())

        // (41,999 + 260.35) × 6; no save button, because nothing differs from what is saved.
        shown("₹2,53,556.10")
        shown("Full in 8 months, around 28 Aug 2027")
        compose.onNodeWithText("Save these parts").assertDoesNotExist()
    }

    @Test
    fun `a switch sends the whole choice and a slider sends a step`() {
        render(ChatCardFixtures.fund())

        compose.onNodeWithText("Wants, ₹9,000.00 a month").performScrollTo().assertIsOff().performClick()
        slide("Months to hold", 9f)
        slide("Set aside each month", 12f)

        assertEquals(
            listOf(
                ChatCardChange.CoverParts(EmergencyCoverChoice(wants = true)),
                ChatCardChange.CoverMonths(9),
                ChatCardChange.SetAside(12),
            ),
            changes,
        )
    }

    @Test
    fun `a part not measured yet says so and has no switch`() {
        val fund = ChatCardFixtures.fund()
        val lines =
            fund.answer.lines.map {
                if (it.part == CoverPart.WANTS) it.copy(monthly = null, state = CoverState.NOT_MEASURED) else it
            }
        render(fund.copy(answer = fund.answer.copy(lines = lines)))

        shown("Wants: not known yet. This needs a few full months of records.")
    }

    @Test
    fun `a changed choice can be saved, and the button is the only thing that saves`() {
        render(ChatCardFixtures.fund(EmergencyCoverChoice(investments = true)))
        assertEquals(0, saves)

        compose.onNodeWithText("Save these parts").performScrollTo().performClick()

        assertEquals(1, saves)
    }

    @Test
    fun `switching a bill off asks what stopping it saves`() {
        render(ChatCardFixtures.bills(stopped = setOf("Claude")))

        shown("Stopping these saves")
        shown("₹1,999.00 a month, ₹23,988.00 a year")
        compose.onNodeWithText("Jio · 84 days, ₹260.35 a month").performScrollTo().performClick()

        assertEquals(listOf<ChatCardChange>(ChatCardChange.StopBill("Jio · 84 days", true)), changes)
    }

    @Test
    fun `two bills with one name have a switch each`() {
        val jio = listOf("a" to 299_00L, "b" to 100_00L).map { (id, a) -> MonthlyBill("Jio", Money(a), Money(a), id) }
        render(ChatCardFixtures.bills(stopped = setOf("a"), bills = jio))

        compose.onNodeWithText("Jio, ₹299.00 a month").performScrollTo().assertIsOff()
        compose.onNodeWithText("Jio, ₹100.00 a month").performScrollTo().assertIsOn().performClick()

        assertEquals(listOf<ChatCardChange>(ChatCardChange.StopBill("b", true)), changes)
    }

    @Test
    fun `bills that are not counted are named`() {
        render(ChatCardFixtures.bills(unconfirmed = 2))

        shown("2 more payments look recurring and are not counted. Confirm them in transactions.")
    }

    @Test
    fun `an old verdict is never shown under a new price`() {
        val moved = ChatCardFixtures.purchase(left = 5_00L).copy(price = Money(22_500_00L))
        render(moved)

        compose.onNodeWithText("A stretch").assertDoesNotExist()
        compose.onNodeWithText("Left after paying").assertDoesNotExist()
        shown("Checking this price.")
    }

    @Test
    fun `a price that could not be checked shows the error and no verdict`() {
        val moved = ChatCardFixtures.purchase(left = 5_00L).copy(price = Money(22_500_00L))
        render(moved, LiveCard(moved, hasFailed = true))

        compose.onNodeWithText("A stretch").assertDoesNotExist()
        compose.onNodeWithText("Checking this price.").assertDoesNotExist()
        shown("That did not work. Please try again.")
    }

    @Test
    fun `a verdict judged against an older fund is hidden while it is checked`() {
        val card = ChatCardFixtures.purchase(left = 5_00L)
        render(card, LiveCard(card, isOutdated = true))

        compose.onNodeWithText("A stretch").assertDoesNotExist()
        shown("Checking this price.")
    }

    @Test
    fun `an outdated verdict whose check failed leaves only the error`() {
        val card = ChatCardFixtures.purchase(left = 5_00L)
        render(card, LiveCard(card, hasFailed = true, isOutdated = true))

        compose.onNodeWithText("A stretch").assertDoesNotExist()
        compose.onNodeWithText("Checking this price.").assertDoesNotExist()
        shown("That did not work. Please try again.")
    }

    @Test
    fun `a new verdict is announced politely`() {
        render(ChatCardFixtures.purchase(left = 5_00L))
        val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

        compose.onNodeWithText("A stretch").assert(polite)
        compose.onNodeWithText("Left after paying").assert(polite)
    }

    @Test
    fun `a purchase that falls short says by how much and where it would be comfortable`() {
        render(ChatCardFixtures.purchase(left = -8_400_00L))

        shown("Not now")
        shown("Short by")
        shown("₹8,400.00")
        shown("₹18,000.00")
        slide("Price", 5f)
        assertEquals(listOf<ChatCardChange>(ChatCardChange.PriceStep(5)), changes)
    }

    @Test
    fun `the last working day is one tap, and saved by another`() {
        render(ChatCardFixtures.payday(Payday.DayOfMonth(1)))
        shown("Next payday: 1 Jan 2027")
        compose.onNodeWithText("Save this payday").assertDoesNotExist()

        compose.onNodeWithText("Last working day of the month").performScrollTo().performClick()

        assertEquals(listOf<ChatCardChange>(ChatCardChange.PickPayday(Payday.LastWorkingDay)), changes)
    }

    @Test
    fun `the payday card names the credit it took as the salary`() {
        val card = ChatCardFixtures.payday(Payday.DayOfMonth(1))
        render(card.copy(status = card.status.copy(salaryFrom = "Acme")))

        shown("Based on your monthly credit from Acme.")
    }

    @Test
    fun `a new payday offers its save button`() {
        render(ChatCardFixtures.payday(Payday.LastWorkingDay))

        compose.onNodeWithText("Save this payday").performScrollTo().performClick()

        assertEquals(1, saves)
    }

    @Test
    fun `budgets say what is left and what is over`() {
        render(ChatCardFixtures.budgets())

        shown("₹1,200.00 over")
        shown("₹3,000.00 left")
    }

    @Test
    fun `money carried over is counted once in the bar`() {
        render(ChatCardFixtures.carriedBudget())

        compose.onNodeWithContentDescription("Dining: ₹3,000.00 spent of ₹6,000.00").performScrollTo()
    }

    @Test
    fun `the safe-to-spend card shows the lines and their total`() {
        render(ChatCardFixtures.safeToSpend())

        shown("Already spent")
        shown("₹70,000.00")
    }

    @Test
    fun `a failed action and a saved one both say so`() {
        render(ChatCardFixtures.budgets(), LiveCard(ChatCardFixtures.budgets(), hasFailed = true, isSaved = true))

        shown("That did not work. Please try again.")
        shown("Saved.")
    }

    @Test
    fun `the link opens the screen behind the answer`() {
        val opened = mutableListOf<ChatLink>()
        compose.setContent {
            CfoTheme { TurnExtrasView("t", TurnExtras(link = ChatLink.EMERGENCY_FUND), {}, opened::add) }
        }

        compose.onNodeWithText("Open the emergency fund").performClick()

        assertEquals(listOf(ChatLink.EMERGENCY_FUND), opened)
    }

    @Test
    fun `every tool chat answers with leads somewhere`() {
        // The calculators are the exception: they have no screen of their own (ADR-0099).
        val answered = ToolRegistry.BUNDLED.intents.flatMap { it.tools } - ToolName.CALCULATE

        answered.forEach { assertTrue("$it has no screen", ChatLink.behind(it) != null) }
        assertEquals(null, ChatLink.behind(ToolName.CONVERT_CURRENCY))
    }

    private fun shown(text: String) {
        compose.onNodeWithText(text).performScrollTo().assertIsDisplayed()
    }

    /** Result: the slider is dragged to a position. Input: [label]; [position]. */
    private fun slide(
        label: String,
        position: Float,
    ) {
        compose.onNodeWithContentDescription(label).performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(position) }
    }

    private fun render(
        card: ChatCard,
        live: LiveCard = LiveCard(card),
    ) = compose.setContent {
        CfoTheme {
            Column(Modifier.verticalScroll(rememberScrollState())) { ChatCardView(live, changes::add) { saves++ } }
        }
    }
}
