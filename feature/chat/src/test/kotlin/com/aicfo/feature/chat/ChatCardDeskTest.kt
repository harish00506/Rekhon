package com.aicfo.feature.chat

import com.aicfo.core.common.AppError
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.EngineProvenance
import com.aicfo.data.repository.ChatCard
import com.aicfo.data.repository.ChatCardChange
import com.aicfo.data.repository.ChatTurn
import com.aicfo.domain.engines.chat.ChatReply
import com.aicfo.domain.engines.chat.ReplyAuthor
import com.aicfo.domain.engines.chat.ToolCall
import com.aicfo.domain.engines.chat.ToolName
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What an open card does while something else is still happening (ADR-0094 review).
 * Why:  a save being written, a fund changed on another screen and a moving control can all meet on one
 *       card, and each order of events must leave it telling the truth.
 * Changelog: 2026-12-29 — Created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatCardDeskTest {
    private val cards = FakeCards()
    private val state = MutableStateFlow(ChatUiState())

    @Test
    fun `a card does not move while it is being saved, and moves again afterwards`() =
        runDeskTest(ToolName.GET_EMERGENCY_FUND) { desk ->
            desk.move(KEY, ChatCardChange.CoverParts(WANTS))
            cards.saveGate = CompletableDeferred()
            desk.save(KEY)

            desk.move(KEY, ChatCardChange.CoverParts(EmergencyCoverChoice()))
            assertEquals("the switch being saved stays", WANTS, fund().choice)

            cards.saveGate?.complete(Unit)
            assertTrue("the save's result is not lost", live().isSaved)

            desk.move(KEY, ChatCardChange.CoverParts(EmergencyCoverChoice()))
            assertEquals(EmergencyCoverChoice(), fund().choice)
            assertFalse(live().isSaved)
        }

    @Test
    fun `a card can be moved again after a save that failed`() =
        runDeskTest(ToolName.GET_EMERGENCY_FUND) { desk ->
            cards.failure = AppError.Storage("disk full")
            desk.save(KEY)
            cards.failure = null

            desk.move(KEY, ChatCardChange.CoverMonths(9))

            assertEquals(9, fund().months)
        }

    @Test
    fun `a newer stored fund waits for the save being written`() =
        runDeskTest(ToolName.GET_EMERGENCY_FUND) { desk ->
            cards.saveGate = CompletableDeferred()
            desk.save(KEY)

            store(INVESTMENTS)
            assertEquals("not under a save", EmergencyCoverChoice(), fund().plan.choice)

            cards.saveGate?.complete(Unit)
            assertEquals(1, cards.saves)
            assertEquals(INVESTMENTS, fund().plan.choice)
        }

    @Test
    fun `a changed fund has an open purchase judged again, once for a burst of changes`() =
        runDeskTest(ToolName.PURCHASE_CHECK) {
            store(EmergencyCoverChoice())
            assertFalse("the first fund is what it was judged against", live().isOutdated)

            store(INVESTMENTS)
            store(WANTS)
            assertTrue("the old verdict is hidden at once", live().isOutdated)

            advanceTimeBy(SETTLED)
            assertFalse(live().isOutdated)
            assertEquals(1, cards.recalculations)
        }

    @Test
    fun `an unchanged fund does not have a purchase judged again`() =
        runDeskTest(ToolName.PURCHASE_CHECK) {
            repeat(3) { store(WANTS) }
            advanceTimeBy(SETTLED)

            assertFalse(live().isOutdated)
            assertEquals(0, cards.recalculations)
        }

    @Test
    fun `an outdated verdict stays hidden after a failed check until a check works`() =
        runDeskTest(ToolName.PURCHASE_CHECK) { desk ->
            store(EmergencyCoverChoice())
            cards.failure = AppError.Storage("disk full")
            store(WANTS)
            advanceTimeBy(SETTLED)
            assertTrue(live().hasFailed)
            assertTrue(live().isOutdated)

            cards.failure = null
            cards.gate = CompletableDeferred()
            desk.move(KEY, ChatCardChange.PriceStep(11))
            assertTrue("still judged against the old fund", live().isOutdated)

            cards.gate?.complete(Unit)
            assertEquals(LiveCard(live().card), live())
        }

    @Test
    fun `a price moved while the fund settles is judged once, at the new price`() =
        runDeskTest(ToolName.PURCHASE_CHECK) { desk ->
            store(EmergencyCoverChoice())
            store(WANTS)

            desk.move(KEY, ChatCardChange.PriceStep(11))
            advanceTimeBy(SETTLED)

            val card = live().card as ChatCard.Purchase
            assertEquals(11, card.step)
            assertTrue(card.isJudged)
            assertEquals(1, cards.recalculations)
        }

    /** Result: [body] run over a desk with one open card. Input: [tool] — what answered; [body]. */
    private fun runDeskTest(
        tool: ToolName,
        body: suspend TestScope.(ChatCardDesk) -> Unit,
    ) = runTest(UnconfinedTestDispatcher()) {
        val desk = ChatCardDesk(cards, state, backgroundScope)
        desk.open(turn(tool))
        body(desk)
    }

    /** Result: the fund is stored with [choice], as another screen would. Input: [choice]. */
    private fun TestScope.store(choice: EmergencyCoverChoice) {
        launch { cards.stored.emit(ChatCardFixtures.savedFund(choice)) }
    }

    private fun live() = state.value.extras.getValue(KEY.turnId).cards.single()

    private fun fund() = live().card as ChatCard.EmergencyFund

    private fun turn(tool: ToolName) =
        ChatTurn(
            id = KEY.turnId,
            question = "a question",
            reply =
                ChatReply(
                    text = "An answer.",
                    figures = emptyList(),
                    chips = emptyList(),
                    citations = emptyList(),
                    refusal = null,
                    verified = emptyList(),
                    provenance = EngineProvenance("AI-CHAT", "1.3", 0L),
                    calls = listOf(ToolCall(tool)),
                ),
            askedAtUtcMillis = 0L,
            wordedBy = ReplyAuthor.TEMPLATE,
        )

    private companion object {
        val KEY = CardKey("chat:1", 0)
        val WANTS = EmergencyCoverChoice(wants = true)
        val INVESTMENTS = EmergencyCoverChoice(investments = true)

        /** Longer than the desk waits for the stored fund to be quiet. */
        const val SETTLED = 1_000L
    }
}
