package com.aicfo.feature.owned

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * What the "things you own" screen says and sends (ADR-0090; P-02, P-07).
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
@RunWith(RobolectricTestRunner::class)
class OwnedScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<OwnedEvent>()

    @Test
    fun `it leads with how many need a decision and what renewals cost`() {
        render(LOADED)

        compose.onNodeWithText("3 things need a decision").assertIsDisplayed()
        compose.onNodeWithText("Yearly renewals add up to ₹1,199.").assertIsDisplayed()
    }

    @Test
    fun `the headset shows when it was bought, its age and its price`() {
        render(LOADED)

        shows("Headphones · bought 2 Nov 2023 for ₹4,999")
        shows("3 years 1 month old. Things like this usually last 3 years.")
        shows("Warranty ended on 2 Nov 2024.")
    }

    @Test
    fun `the domain says when it renews and what marking it will do`() {
        render(LOADED)

        shows("Renews on 13 Jan 2027, in 21 days.")
        compose.onNodeWithText("I renewed it, next is 13 Jan 2028").performScrollTo().performClick()
        assertEquals(listOf<OwnedEvent>(OwnedEvent.MarkRenewed(OwnedFixtures.DOMAIN_ID)), events)
    }

    @Test
    fun `a repair over the limit shows both figures`() {
        render(
            LOADED.copy(
                form = OwnedForm.Quote(OwnedFixtures.HEADSET_ID, "1500"),
                verdict = OwnedFixtures.verdict(Money(1_500_00L)),
            ),
        )

        shows("Better to replace it. Repairs would come to ₹2,400, over the ₹1,250 limit for this item.")
    }

    @Test
    fun `putting a new one on the buy list is the user's tap`() {
        render(LOADED)

        compose.onNodeWithText("Put a new one on my buy list").performScrollTo().performClick()

        assertEquals(listOf<OwnedEvent>(OwnedEvent.PutOnBuyList(OwnedFixtures.HEADSET_ID)), events)
    }

    @Test
    fun `nothing is removed without a yes`() {
        render(LOADED)

        compose.onNodeWithContentDescription("More actions for example.in").performScrollTo().performClick()
        compose.onNodeWithText("Remove").performClick()
        assertTrue(events.isEmpty())
        compose.onNodeWithText("Remove example.in?").assertIsDisplayed()

        compose.onNodeWithText("Remove").performClick()
        assertEquals(listOf<OwnedEvent>(OwnedEvent.RemoveRenewal(OwnedFixtures.DOMAIN_ID)), events)
    }

    @Test
    fun `the history and the rules are one tap away`() {
        render(LOADED)

        compose.onAllNodesWithText("How is this worked out?").onFirst().performScrollTo().performClick()

        shows("Repair · ₹900 · New cable")
        shows("From AI-OWN v1.0, OWN-LIFE, OWN-RENEWAL")
    }

    @Test
    fun `the add form asks for a name and a date before it saves, and keeps only digits of a price`() {
        render(LOADED.copy(form = OwnedForm.Item()))

        compose.onNodeWithText("Save").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Price paid in ₹ (optional)").performScrollTo().performTextInput("4,999.x")
        assertEquals(listOf<OwnedEvent>(OwnedEvent.Change(OwnedForm.Item(price = "4999"))), events)
    }

    @Test
    fun `the date field reads the chosen day aloud`() {
        render(LOADED.copy(form = OwnedForm.Item(purchasedOn = "2023-11-02")))

        compose.onNodeWithContentDescription("Bought on")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "2 Nov 2023"))
    }

    @Test
    fun `an empty list explains itself, and the screen always says nothing was done`() {
        render(OwnedUiState(OwnedFixtures.emptyRegister()))

        shows(
            "Nothing here yet. Add a headset, a fridge or a website domain, and the app tells you when it is time " +
                "to act.",
        )
        shows("Nothing has been bought, booked or renewed. These are suggestions.")
    }

    private fun shows(text: String) {
        compose.onNodeWithText(text).performScrollTo().assertIsDisplayed()
    }

    private fun render(uiState: OwnedUiState) {
        compose.activity.setContent {
            CfoTheme { OwnedContent(uiState, events::add, onDone = {}, onOpenBuyList = {}) }
        }
    }

    private companion object {
        val LOADED = OwnedUiState(OwnedFixtures.register())
    }
}
