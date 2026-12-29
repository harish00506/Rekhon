package com.aicfo.feature.chat

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.EngineProvenance
import com.aicfo.data.repository.ChatCard
import com.aicfo.data.repository.ChatCardChange
import com.aicfo.data.repository.ChatRepository
import com.aicfo.data.repository.ChatTurn
import com.aicfo.data.repository.ForgottenChat
import com.aicfo.domain.engines.chat.ChatIntent
import com.aicfo.domain.engines.chat.ChatReply
import com.aicfo.domain.engines.chat.RefusalReason
import com.aicfo.domain.engines.chat.ReplyAuthor
import com.aicfo.domain.engines.chat.ToolCall
import com.aicfo.domain.engines.chat.ToolName
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * What the assistant screen's state holder must get right (issue 10.5; ARC-004, CHT-003).
 *
 * Why:  it does no arithmetic, so the ways it can be wrong are about *when*: asking twice because a
 *       slow answer left the field full, sending a chip's words that differ from what a person
 *       would type (which would route differently), or leaving the screen looking broken while the
 *       pipeline runs.
 * What: the subscription, asking, the field clearing, the double-ask guard, chips and the clear.
 * Result: one question in, one turn out.
 * Changelog: 2026-09-26 — Created for issue 10.5.
 *            2026-12-27 — The new answer is named, and a failed ask is not silent.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repository = RecordingChatRepository()
    private val cards = FakeCards()

    /** Input: none. Output: the main dispatcher is the test one. */
    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    /** Input: none. Output: the main dispatcher is restored. */
    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the conversation arrives`() =
        runTest(dispatcher) {
            repository.turns.value = listOf(turn())

            assertEquals(1, viewModel().uiState.first().turns.size)
        }

    @Test
    fun `a typed question is asked and the field clears`() =
        runTest(dispatcher) {
            val model = viewModel()
            model.onEvent(ChatEvent.Typed("what is my balance?"))

            model.onEvent(ChatEvent.Ask)

            assertEquals(listOf("what is my balance?"), repository.asked)
            assertEquals("a field that does not clear invites the same question twice", "", model.uiState.first().typed)
        }

    @Test
    fun `an empty question is not asked`() =
        runTest(dispatcher) {
            viewModel().onEvent(ChatEvent.Ask)

            assertTrue(repository.asked.isEmpty())
        }

    @Test
    fun `a chip asks the words a person would have typed`() =
        runTest(dispatcher) {
            // The chip and the free-text path must reach the same planner, or a chip could route
            // somewhere typing never could.
            viewModel().onEvent(ChatEvent.AskChip(ChatIntent.HEALTH))

            assertEquals(listOf("how am i doing financially?"), repository.asked)
        }

    @Test
    fun `every chip has words behind it`() =
        runTest(dispatcher) {
            val model = viewModel()

            ChatIntent.entries.forEach { intent ->
                repository.asked.clear()
                model.onEvent(ChatEvent.AskChip(intent))

                assertTrue("$intent asks nothing", repository.asked.single().isNotBlank())
            }
        }

    @Test
    fun `the reply's own chips become the next suggestions`() =
        runTest(dispatcher) {
            repository.reply = turn(chips = listOf(ChatIntent.SPEND, ChatIntent.BUDGET))
            val model = viewModel()

            model.onEvent(ChatEvent.AskChip(ChatIntent.BALANCE))

            assertEquals(listOf(ChatIntent.SPEND, ChatIntent.BUDGET), model.uiState.first().chips)
        }

    @Test
    fun `a reply with no chips of its own falls back to the defaults`() =
        runTest(dispatcher) {
            val model = viewModel()

            model.onEvent(ChatEvent.AskChip(ChatIntent.BALANCE))

            assertEquals(ChatUiState.DEFAULT_CHIPS, model.uiState.first().chips)
        }

    @Test
    fun `the answer to the last question is named, and history read from the store is not`() =
        runTest(dispatcher) {
            repository.turns.value = listOf(turn())
            val model = viewModel()
            assertEquals(null, model.uiState.first().answeredId)

            model.onEvent(ChatEvent.AskChip(ChatIntent.BALANCE))

            assertEquals("chat:1", model.uiState.first().answeredId)
        }

    @Test
    fun `a failed ask says so until the next question`() =
        runTest(dispatcher) {
            repository.askFailure = AppError.Storage("test")
            val model = viewModel()

            model.onEvent(ChatEvent.AskChip(ChatIntent.BALANCE))
            assertTrue(model.uiState.first().hasAskFailed)
            assertFalse(model.uiState.first().isAsking)

            repository.askFailure = null
            model.onEvent(ChatEvent.AskChip(ChatIntent.BALANCE))
            assertFalse(model.uiState.first().hasAskFailed)
        }

    @Test
    fun `clearing is forwarded`() =
        runTest(dispatcher) {
            viewModel().onEvent(ChatEvent.Clear)

            assertTrue(repository.cleared)
        }

    @Test
    fun `a cleared conversation can be put back, once`() =
        runTest(dispatcher) {
            val model = viewModel()
            model.onEvent(ChatEvent.Clear)
            assertTrue(model.uiState.first().canUndoClear)

            model.onEvent(ChatEvent.UndoClear)
            model.onEvent(ChatEvent.UndoClear)

            assertEquals(1, repository.restores)
            assertFalse(model.uiState.first().canUndoClear)
        }

    @Test
    fun `a failed undo keeps the offer`() =
        runTest(dispatcher) {
            repository.restoreResult = Err(AppError.Storage("test"))
            val model = viewModel()
            model.onEvent(ChatEvent.Clear)

            model.onEvent(ChatEvent.UndoClear)

            assertTrue(model.uiState.first().canUndoClear)
            assertEquals("storage", model.uiState.first().errorCode)
        }

    @Test
    fun `the next question ends the offer, so nothing deleted lingers`() =
        runTest(dispatcher) {
            val model = viewModel()
            model.onEvent(ChatEvent.Clear)

            model.onEvent(ChatEvent.AskChip(ChatIntent.BALANCE))
            model.onEvent(ChatEvent.UndoClear)

            assertFalse(model.uiState.first().canUndoClear)
            assertEquals(0, repository.restores)
        }

    @Test
    fun `an answer brings its card and its link`() =
        runTest(dispatcher) {
            val model = answeredFund()

            val extras = model.uiState.first().extras.getValue("chat:1")
            assertEquals(cards.opened, extras.cards.single().card)
            assertEquals(ChatLink.EMERGENCY_FUND, extras.link)
        }

    @Test
    fun `a refusal gets the way to the missing data and no card`() =
        runTest(dispatcher) {
            val answered = turn(tool = ToolName.GET_EMERGENCY_FUND)
            repository.reply = answered.copy(reply = answered.reply.copy(refusal = RefusalReason.NO_DATA, text = ""))
            val model = viewModel()

            model.onEvent(ChatEvent.AskChip(ChatIntent.EMERGENCY_FUND))

            assertEquals(TurnExtras(link = ChatLink.EMERGENCY_FUND), model.uiState.first().extras["chat:1"])
        }

    @Test
    fun `a control moves at once and its answer follows`() =
        runTest(dispatcher) {
            val model = answeredFund()
            cards.gate = CompletableDeferred()

            model.onEvent(ChatEvent.MoveCard(KEY, ChatCardChange.CoverMonths(9)))
            assertEquals(9, model.fund().months)
            assertEquals("the answer is still the old one", cards.opened.answer, model.fund().answer)

            cards.gate?.complete(Unit)
            assertEquals(cards.answer, model.fund().answer)
            assertEquals("moving saves nothing", 0, cards.saves)
        }

    @Test
    fun `a slow answer never lands under a control that has moved on`() =
        runTest(dispatcher) {
            val model = answeredFund()
            val slow = CompletableDeferred<Unit>()
            cards.gate = slow
            model.onEvent(ChatEvent.MoveCard(KEY, ChatCardChange.CoverMonths(9)))
            cards.gate = null
            model.onEvent(ChatEvent.MoveCard(KEY, ChatCardChange.CoverMonths(4)))

            slow.complete(Unit)

            assertEquals(4, model.fund().months)
        }

    @Test
    fun `saving says so, and a failure keeps the card`() =
        runTest(dispatcher) {
            val model = answeredFund()

            model.onEvent(ChatEvent.SaveCard(KEY))
            assertEquals(1, cards.saves)
            assertTrue(model.live().isSaved)

            cards.failure = AppError.Storage("disk full")
            model.onEvent(ChatEvent.SaveCard(KEY))
            assertTrue(model.live().hasFailed)
            assertFalse(model.live().isSaved)
            assertEquals(cards.opened, model.fund())
        }

    @Test
    fun `forgetting the conversation forgets its cards, and a late event is ignored`() =
        runTest(dispatcher) {
            val model = answeredFund()

            model.onEvent(ChatEvent.Clear)
            model.onEvent(ChatEvent.MoveCard(KEY, ChatCardChange.CoverMonths(9)))
            model.onEvent(ChatEvent.SaveCard(KEY))

            assertTrue(model.uiState.first().extras.isEmpty())
            assertEquals(0, cards.saves)
        }

    @Test
    fun `a fund changed on its own screen reaches the open card, and a moved switch stays`() =
        runTest(dispatcher) {
            val model = answeredFund()
            model.onEvent(ChatEvent.MoveCard(KEY, ChatCardChange.CoverParts(EmergencyCoverChoice(wants = true))))

            cards.stored.emit(ChatCardFixtures.savedFund(EmergencyCoverChoice(investments = true)))

            assertEquals(EmergencyCoverChoice(investments = true), model.fund().plan.choice)
            assertEquals(EmergencyCoverChoice(wants = true, investments = true), model.fund().choice)
            assertEquals("following saves nothing", 0, cards.saves)
        }

    @Test
    fun `a stored state that changes nothing keeps the saved message and asks nothing`() =
        runTest(dispatcher) {
            val model = answeredFund()
            model.onEvent(ChatEvent.SaveCard(KEY))
            val asked = cards.recalculations

            cards.stored.emit(ChatCardFixtures.savedFund(EmergencyCoverChoice()))

            assertTrue(model.live().isSaved)
            assertEquals(asked, cards.recalculations)
        }

    @Test
    fun `one watch serves every card, and clearing ends it`() =
        runTest(dispatcher) {
            val model = answeredFund()
            model.onEvent(ChatEvent.AskChip(ChatIntent.EMERGENCY_FUND))
            assertEquals(1, cards.stored.subscriptionCount.value)

            model.onEvent(ChatEvent.Clear)

            assertEquals(0, cards.stored.subscriptionCount.value)
        }

    @Test
    fun `the first chips lead to a card with a control`() {
        assertTrue(ChatIntent.EMERGENCY_FUND in ChatUiState().chips)
        assertTrue(ChatIntent.SUBSCRIPTIONS in ChatUiState().chips)
    }

    private suspend fun ChatViewModel.live() = uiState.first().extras.getValue("chat:1").cards.single()

    private suspend fun ChatViewModel.fund() = live().card as ChatCard.EmergencyFund

    /** Result: a view model that has just answered the emergency-fund question. */
    private fun answeredFund(): ChatViewModel {
        repository.reply = turn(tool = ToolName.GET_EMERGENCY_FUND)
        return viewModel().also { it.onEvent(ChatEvent.AskChip(ChatIntent.EMERGENCY_FUND)) }
    }

    private fun viewModel() = ChatViewModel(repository, cards)

    private fun turn(
        chips: List<ChatIntent> = emptyList(),
        tool: ToolName? = null,
    ) = ChatTurn(
        id = "chat:1",
        question = "what is my balance?",
        reply =
            ChatReply(
                text = "You have ₹9,823.00 available.",
                figures = emptyList(),
                chips = chips,
                citations = listOf("RULE-STS"),
                refusal = null,
                verified = emptyList(),
                provenance = EngineProvenance("AI-CHAT", "1.0", NOW),
                calls = listOfNotNull(tool?.let { ToolCall(it) }),
            ),
        askedAtUtcMillis = NOW,
        wordedBy = ReplyAuthor.TEMPLATE,
    )

    /** Records what was asked, and answers with whatever the test set. */
    private inner class RecordingChatRepository : ChatRepository {
        val turns = MutableStateFlow(emptyList<ChatTurn>())
        val asked = mutableListOf<String>()
        var cleared = false
        var restores = 0
        var restoreResult: Result<Unit, AppError> = Ok(Unit)
        var reply: ChatTurn = turn()
        var askFailure: AppError? = null

        override fun observeConversation(): Flow<List<ChatTurn>> = turns

        override suspend fun ask(text: String): Result<ChatTurn, AppError> {
            asked += text
            return askFailure?.let { Err(it) } ?: Ok(reply)
        }

        override suspend fun clear(): Result<ForgottenChat, AppError> {
            cleared = true
            return Ok(
                ForgottenChat {
                    restores++
                    restoreResult
                },
            )
        }
    }

    private companion object {
        const val NOW = 1_790_000_000_000L
        val KEY = CardKey("chat:1", 0)
    }
}
