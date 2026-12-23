package com.aicfo.feature.dashboard

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Money
import com.aicfo.data.repository.FeedInsight
import com.aicfo.domain.engines.insight.InsightType
import com.aicfo.domain.engines.insight.Severity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The insight feed, rendered (issue 9.5; §7.2, FR-HOME-001, FR-AI-002).
 *
 * Why:  FR-AI-002 is a promise about every card: a finding, the evidence behind it, and at most one
 *       recommended action. Only a rendered test can show that each of the six kinds of card says
 *       something a person can act on, that the engine behind it is named, and that both ways of
 *       putting a card away reach the caller with the right row.
 * What: the crunch, budget, fund and lever cards; the evidence line; the two verdicts; the silence
 *       of an empty feed.
 * Result: the feed's copy is checked on every `unitTests` run.
 * Changelog: 2026-09-20 — Created for issue 9.5.
 *            2026-12-19 — Whole rupees, severity pills, verdicts behind the ⋮ (ADR-0085 fourth pass).
 */
@RunWith(RobolectricTestRunner::class)
class InsightFeedSectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val dismissed = mutableListOf<String>()
    private val snoozed = mutableListOf<String>()

    @Test
    fun `a crunch day leads with the day, what is left and the buffer`() {
        render(fixtureFeed())

        compose.onNodeWithText(
            compose.activity.resources.getQuantityString(
                R.plurals.dashboard_insights_crunch,
                3,
                3,
                // Indian order since 2026-12-04, whatever the phone region.
                "11 Oct 2026",
                // Whole rupees inside a sentence since 2026-12-19 (ADR-0085 rule G).
                "₹1,200",
                "₹5,000",
            ),
        ).assertIsDisplayed()
    }

    @Test
    fun `each card names its figure, and the engine and rule behind it`() {
        render(fixtureFeed())

        compose.onNodeWithText(text(R.string.dashboard_insights_budget, "Dining", "₹1,250")).assertExists()
        compose.onNodeWithText(text(R.string.dashboard_insights_emergency, "₹1,20,000", "₹6,500")).assertExists()
        compose.onNodeWithText(text(R.string.dashboard_insights_evidence, "AI-FCT", "1.1", "RULE-FCT-CRUNCH v1.0"))
            .assertIsDisplayed()
        compose.onNodeWithText(text(R.string.dashboard_insights_evidence, "AI-EMF", "1.0", "RULE-EMF-COACH v1.0"))
            .assertExists()
    }

    @Test
    fun `every card carries exactly one recommended action`() {
        render(fixtureFeed())

        compose.onNodeWithText(text(R.string.dashboard_insights_action_crunch)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.dashboard_insights_action_budget)).assertExists()
        compose.onNodeWithText(text(R.string.dashboard_insights_action_emergency)).assertExists()
        compose.onNodeWithText(text(R.string.dashboard_insights_action_lever)).assertExists()
    }

    @Test
    fun `the health lever borrows the health card's own words for the signal`() {
        render(fixtureFeed())

        compose.onNodeWithText(
            compose.activity.resources.getQuantityString(
                R.plurals.dashboard_insights_lever,
                42,
                42,
                text(R.string.dashboard_health_lever_savings),
            ),
        ).assertExists()
    }

    @Test
    fun `both ways of putting a card away reach the caller with that card's row`() {
        render(fixtureFeed().take(1))

        // Both sit behind the card's ⋮ since 2026-12-19 (rule D); each choice closes the menu.
        compose.onNodeWithContentDescription(text(R.string.dashboard_insights_more)).performClick()
        compose.onNodeWithText(text(R.string.dashboard_insights_later)).performClick()
        compose.onNodeWithContentDescription(text(R.string.dashboard_insights_more)).performClick()
        compose.onNodeWithText(text(R.string.dashboard_insights_dismiss)).performClick()

        assertEquals(listOf("i-crunch"), snoozed)
        assertEquals(listOf("i-crunch"), dismissed)
    }

    /**
     * Input:  the fixture feed — one CRITICAL card and the rest WARNING or INFO.
     * Output: each card's severity is a word in a pill (rule D, P-02: never colour alone), and
     *         Later/Dismiss are not on the card face until its ⋮ is opened.
     */
    @Test
    fun `each card names its severity in words and keeps its verdicts in the menu`() {
        val feed = fixtureFeed()
        render(feed)

        feed.map { it.insight.severity }.toSet().forEach { severity ->
            val count = feed.count { it.insight.severity == severity }
            assertEquals(
                "pill for $severity",
                count,
                compose.onAllNodes(hasText(text(severity.label()))).fetchSemanticsNodes().size,
            )
        }
        assertEquals(0, compose.onAllNodes(hasText(text(R.string.dashboard_insights_later))).fetchSemanticsNodes().size)
        assertEquals(feed.size, menuButtons())
    }

    /** Input: each severity. Output: its pill tone — the colour only backs up the word. */
    @Test
    fun `severity tones run negative, warning, neutral`() {
        assertEquals(CfoTone.NEGATIVE, Severity.CRITICAL.tone())
        assertEquals(CfoTone.WARNING, Severity.WARNING.tone())
        assertEquals(CfoTone.NEUTRAL, Severity.INFO.tone())
    }

    @Test
    fun `owned things are asked about, and a renewal without a price names none`() {
        val price = Money(1_199_00L)
        render(
            listOf(
                ownedCard(InsightType.RENEWAL_DUE, "one.in") { it.copy(amount = price) },
                ownedCard(InsightType.RENEWAL_DUE, "two.in"),
                ownedCard(InsightType.RENEWAL_DUE, "late.in") { it.copy(amount = price, quantity = 3) },
                ownedCard(InsightType.ITEM_SERVICE_DUE, "AC") { it.copy(amount = price, secondary = Money(2_000_00L)) },
                ownedCard(InsightType.ITEM_PAST_LIFE, "Headset"),
            ),
        )

        listOf(
            "The yearly renewal of one.in falls on 13 Jan 2027: ₹1,199.",
            "The yearly renewal of two.in falls on 13 Jan 2027.",
            "The yearly renewal of late.in was due on 13 Jan 2027.",
            "AC is due a service on 13 Jan 2027. Expect ₹1,199 to ₹2,000.",
            "Headset passed its expected life on 13 Jan 2027. Repair it or replace it?",
        ).forEach { compose.onNodeWithText(it).assertExists() }
    }

    @Test
    fun `an empty feed says nothing at all`() {
        render(emptyList())

        assertEquals(0, menuButtons())
        Severity.entries.forEach {
            assertEquals(0, compose.onAllNodes(hasText(text(it.label()))).fetchSemanticsNodes().size)
        }
    }

    private fun render(insights: List<FeedInsight>) {
        compose.setContent {
            CfoTheme {
                Column {
                    InsightFeedSection(
                        insights = insights,
                        onDismiss = { dismissed += it },
                        onSnooze = { snoozed += it },
                    )
                }
            }
        }
        openWorking()
    }

    /** Result: how many ⋮ menu buttons are on screen. Output: [Int]. Changelog: 2026-12-19 — Created. */
    private fun menuButtons(): Int =
        compose.onAllNodesWithContentDescription(text(R.string.dashboard_insights_more)).fetchSemanticsNodes().size

    private fun text(
        id: Int,
        vararg args: Any,
    ): String = if (args.isEmpty()) compose.activity.getString(id) else compose.activity.getString(id, *args)

    /**
     * Opens every "How is this worked out?" fold on screen.
     * Why:    the working is folded behind a tap since the UI audit (2026-12-03); these tests check
     *         what the working says, so they open it first. Each tap renames that button, so the
     *         first match is always the next closed one.
     * Result: every fold open. Input: none. Output: none.
     */
    private fun openWorking() {
        repeat(compose.onAllNodesWithText(SHOW_WORKING).fetchSemanticsNodes().size) {
            compose.onAllNodesWithText(SHOW_WORKING)[0].performClick()
        }
    }
}

private const val SHOW_WORKING = "How is this worked out?"
