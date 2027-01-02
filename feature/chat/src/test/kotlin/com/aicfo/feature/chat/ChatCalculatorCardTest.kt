package com.aicfo.feature.chat

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.CalculatorKind
import com.aicfo.data.repository.ChatCard
import com.aicfo.data.repository.ChatCardChange
import com.aicfo.data.repository.ChatCardChange.Calculation
import com.aicfo.data.repository.moved
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * What a calculator puts in front of a person, and what a touch on it sends (ADR-0099; P-02, P-03).
 * Changelog: 2027-01-02 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class ChatCalculatorCardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val changes = mutableListOf<ChatCardChange>()

    @Test
    fun `a bond leads with what comes back and shows its price today`() {
        render(ChatCardFixtures.bond())

        shown("₹1,25,000")
        shown("Price if sold today")
        shown("₹91,683.39")
    }

    @Test
    fun `typing sends the text and sliders send a stop`() {
        render(ChatCardFixtures.bond())

        compose.onNodeWithText("Amount in the bond").performScrollTo().performTextReplacement("2,50,000")
        slide("Interest it pays", 30f)
        slide("What new bonds pay now", 40f)
        slide("For how long", 4f)

        assertEquals(
            listOf(
                Calculation.Amount("250000"),
                Calculation.Rate(30),
                Calculation.MarketRate(40),
                Calculation.Time(4),
            ),
            changes,
        )
    }

    @Test
    fun `an old answer is never shown under new numbers`() {
        render(ChatCardFixtures.bond().moved(Calculation.Rate(40)))

        compose.onNodeWithText("You get back").assertDoesNotExist()
        shown("10% a year")
    }

    @Test
    fun `an amount that cannot be used says what can`() {
        render(ChatCardFixtures.bond().moved(Calculation.Amount("")))

        shown("Enter an amount from ₹1 to ₹1,00,00,00,000.")
        compose.onNodeWithText("You get back").assertDoesNotExist()
    }

    @Test
    fun `clearing the amount does not move the field being typed in`() {
        var card: ChatCard by mutableStateOf(ChatCardFixtures.bond())
        compose.setContent { CfoTheme { Column { ChatCardView(LiveCard(card), {}) {} } } }

        fun top() = compose.onNodeWithText("Amount in the bond").getUnclippedBoundsInRoot().top
        val before = top()
        card = card.moved(Calculation.Amount(""))

        assertEquals(before, top())
    }

    @Test
    fun `only a goal asks what is saved already`() {
        render(ChatCardFixtures.calculator(CalculatorKind.SAVINGS_GOAL))

        compose.onNodeWithText("Already saved").performScrollTo().performTextReplacement("50000")
        compose.onNodeWithText("What new bonds pay now").assertDoesNotExist()
        assertEquals(listOf(Calculation.Saved("50000")), changes)
    }

    @Test
    fun `the method, the years and the other calculators are one tap away`() {
        render(ChatCardFixtures.calculator(CalculatorKind.DEPOSIT))

        compose.onNodeWithText("Interest is added every three months.").assertDoesNotExist()
        compose.onNodeWithText("How is this worked out?").performScrollTo().performClick()
        shown("Interest is added every three months.")
        shown("Source: CALC-KB.method, version 1.0")
        compose.onNodeWithText("Year by year").performScrollTo().performClick()
        shown("3 years")
        compose.onNodeWithText("Other calculators").performScrollTo().performClick()
        compose.onNodeWithText("Loan EMI").performScrollTo().performClick()

        assertEquals(listOf(Calculation.Kind(CalculatorKind.LOAN_EMI)), changes)
    }

    private fun shown(text: String) {
        compose.onNodeWithText(text).performScrollTo().assertIsDisplayed()
    }

    private fun slide(
        label: String,
        position: Float,
    ) {
        compose.onNodeWithContentDescription(label).performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(position) }
    }

    private fun render(card: ChatCard) =
        compose.setContent {
            CfoTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ChatCardView(LiveCard(card), changes::add) {}
                }
            }
        }
}
