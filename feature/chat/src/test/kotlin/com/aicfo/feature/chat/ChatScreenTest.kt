package com.aicfo.feature.chat

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import com.aicfo.core.model.EngineProvenance
import com.aicfo.data.repository.ChatTurn
import com.aicfo.domain.engines.chat.ChatIntent
import com.aicfo.domain.engines.chat.ChatReply
import com.aicfo.domain.engines.chat.RefusalReason
import com.aicfo.domain.engines.chat.ReplyAuthor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * What §19's screen must actually put in front of a person (issue 10.5; P-02, P-03, P-07, §21.6).
 *
 * Why:  the pipeline is proven elsewhere. What only this layer can get wrong is what reaches the
 *       eye — and for an assistant that is most of the trust. A blocked reply must not be dressed
 *       as a polite "sorry" that hides what happened; a refusal must still offer a way forward; and
 *       a screen that answers questions about money must say, in words, that it never moves any.
 * What: an answered turn with its evidence, each refusal's own wording, the chips, and the promise.
 * Result: an assistant a user can check.
 * Changelog: 2026-09-26 — Created for issue 10.5.
 *            2026-12-27 — Waiting, failing and answering are shown and announced; Send on the keyboard asks.
 */
@RunWith(RobolectricTestRunner::class)
class ChatScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `an answer is shown with the model and the rules behind it`() {
        render(ChatUiState(turns = listOf(turn(text = "You have ₹9,823.00 available."))))

        compose.onNodeWithText("You have ₹9,823.00 available.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("How is this worked out?").performScrollTo().performClick()
        compose.onNodeWithText("Worked out by the app: RULE-STS").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a blocked reply says what happened rather than apologising vaguely`() {
        // The user is entitled to know the app caught itself. "Sorry, something went wrong" would
        // be the same words a crash gets, and this is not a crash — it is the guardrail working.
        render(ChatUiState(turns = listOf(turn(refusal = RefusalReason.GUARDRAIL_BLOCKED))))

        compose
            .onNodeWithText(
                "I had an answer, but it contained a figure I could not verify, so I did not show it.",
            ).performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `an out-of-scope refusal offers what the assistant can do`() {
        render(
            ChatUiState(
                turns = listOf(turn(refusal = RefusalReason.OUT_OF_SCOPE)),
                chips = listOf(ChatIntent.HEALTH, ChatIntent.AFFORD),
            ),
        )

        compose
            .onNodeWithText(
                "I can't help with that one — no stock tips, tax filing or legal advice. Here is what I can do.",
            )
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("How am I doing?").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `an answer says who worded it`() {
        // ADR-0089: a cloud failure falls back silently, so this line is how a user can tell.
        mapOf(
            ReplyAuthor.TEMPLATE to "Worded on this phone",
            ReplyAuthor.ON_DEVICE_MODEL to "Worded by the AI on this phone",
            ReplyAuthor.CLOUD_MODEL to "Worded by Sarvam",
        ).forEach { (author, label) -> assertEquals(label, compose.activity.getString(authorLabel(author))) }

        render(ChatUiState(turns = listOf(turn(text = "You have ₹500.00.", wordedBy = ReplyAuthor.CLOUD_MODEL))))

        compose.onNodeWithText("Worded by Sarvam").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a refusal names no author, because nobody worded it`() {
        render(
            ChatUiState(turns = listOf(turn(refusal = RefusalReason.NEEDS_PRICE, wordedBy = ReplyAuthor.CLOUD_MODEL))),
        )

        compose.onNodeWithText("Worded by Sarvam").assertDoesNotExist()
    }

    @Test
    fun `a deleted conversation offers the way back`() {
        val events = mutableListOf<ChatEvent>()
        render(ChatUiState(canUndoClear = true)) { events += it }

        compose.onNodeWithText("Conversation deleted.").assertIsDisplayed()
        compose.onNodeWithText("Undo").performClick()

        assertEquals(listOf(ChatEvent.UndoClear), events)
    }

    @Test
    fun `every refusal has words of its own`() {
        // A reason with no wording would reach the user as a blank card.
        RefusalReason.entries.forEach { reason ->
            val label = compose.activity.getString(refusalLabel(reason))

            assertTrue("$reason has no wording", label.isNotBlank())
        }
    }

    @Test
    fun `every chip asks a question a person would type`() {
        ChatIntent.entries.forEach { intent ->
            val label = compose.activity.getString(chipLabel(intent))

            assertTrue("$intent has no chip wording", label.isNotBlank())
        }
    }

    @Test
    fun `a chip asks its question`() {
        val events = mutableListOf<ChatEvent>()
        render(ChatUiState(chips = listOf(ChatIntent.BALANCE)), onEvent = events::add)

        compose.onNodeWithText("What is my balance?").performScrollTo().performClick()

        assertEquals(listOf(ChatEvent.AskChip(ChatIntent.BALANCE)), events)
    }

    @Test
    fun `an empty conversation explains itself rather than looking broken`() {
        render(ChatUiState())

        compose.onNodeWithText("Nothing asked yet. Try one of these.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the screen says the assistant never moves money`() {
        render(ChatUiState())

        compose
            .onNodeWithText("The assistant reads and explains. It never moves money.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `nothing can be asked while an answer is in flight`() {
        val events = mutableListOf<ChatEvent>()
        render(ChatUiState(typed = "what is my balance?", isAsking = true), onEvent = events::add)

        compose.onNodeWithText("Ask").performScrollTo().performClick()

        assertTrue("a second question was sent while the first was running: $events", events.isEmpty())
    }

    @Test
    fun `waiting for an answer is shown and announced, and no question can be sent`() {
        render(ChatUiState(isAsking = true))

        compose.onNodeWithContentDescription("Working it out…").assert(isPoliteLiveRegion())
        compose.onNodeWithText("Nothing asked yet. Try one of these.").assertDoesNotExist()
        compose.onNodeWithText("What is my balance?").assertIsNotEnabled()
    }

    @Test
    fun `a question that got no answer says so`() {
        render(ChatUiState(hasAskFailed = true, errorCode = "storage"))

        compose
            .onNodeWithText("The assistant is not available right now, so I would rather say nothing than guess.")
            .performScrollTo()
            .assertIsDisplayed()
            .assert(isPoliteLiveRegion())
    }

    @Test
    fun `only the new answer is announced, not the history`() {
        val history = turn(text = "You have ₹500.00.").copy(id = "chat:0")
        render(ChatUiState(turns = listOf(history, turn(text = "You have ₹900.00.")), answeredId = "chat:1"))

        compose.onNodeWithText("You have ₹900.00.").assert(isPoliteLiveRegion())
        compose.onNodeWithText("You have ₹500.00.").assert(isPoliteLiveRegion().not())
    }

    @Test
    fun `a question says who asked it`() {
        render(ChatUiState(turns = listOf(turn(text = "You have ₹500.00."))))

        compose.onNodeWithContentDescription("You asked: what is my balance?").assertExists()
    }

    @Test
    fun `send on the keyboard asks the question`() {
        val events = mutableListOf<ChatEvent>()
        render(ChatUiState(typed = "what is my balance?"), onEvent = events::add)

        compose.onNode(hasSetTextAction()).performScrollTo().performImeAction()

        assertEquals(listOf<ChatEvent>(ChatEvent.Ask), events)
    }

    /** Output: asserts asking puts the keyboard away; it would cover the card that answers (ADR-0099). */
    @Test
    fun `asking lets go of the question box`() {
        render(ChatUiState(typed = "a bond at 5%"))
        val box = compose.onNode(hasSetTextAction()).performScrollTo()
        box.performClick().assertIsFocused()

        compose.onNodeWithText("Ask").performScrollTo().performClick()

        box.assertIsNotFocused()
    }

    /** Result: matches a node TalkBack reads out when it changes. Input: none. */
    private fun isPoliteLiveRegion() =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun turn(
        text: String = "",
        refusal: RefusalReason? = null,
        wordedBy: ReplyAuthor = ReplyAuthor.TEMPLATE,
    ) = ChatTurn(
        id = "chat:1",
        question = "what is my balance?",
        reply =
            ChatReply(
                text = text,
                figures = emptyList(),
                chips = emptyList(),
                citations = if (refusal == null) listOf("RULE-STS") else emptyList(),
                refusal = refusal,
                verified = emptyList(),
                provenance =
                    EngineProvenance(
                        engineId = "AI-CHAT",
                        engineVersion = "1.0",
                        computedAtUtcMillis = NOW,
                        inputWindow = "model=template, tools=1",
                    ),
            ),
        askedAtUtcMillis = NOW,
        wordedBy = wordedBy,
    )

    private fun render(
        uiState: ChatUiState,
        onEvent: (ChatEvent) -> Unit = {},
    ) {
        compose.setContent { ChatContent(uiState = uiState, onEvent = onEvent, onDone = {}) }
    }

    private companion object {
        const val NOW = 1_790_000_000_000L
    }
}
