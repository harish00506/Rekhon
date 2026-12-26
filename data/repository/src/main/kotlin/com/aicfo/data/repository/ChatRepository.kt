package com.aicfo.data.repository

import androidx.room.withTransaction
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.Err
import com.aicfo.core.common.IdGenerator
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.flatMap
import com.aicfo.core.common.runCatchingToResult
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.database.entity.ChatMessageEntity
import com.aicfo.core.model.AppCurrency
import com.aicfo.domain.engines.chat.ChatComposition
import com.aicfo.domain.engines.chat.ChatEngine
import com.aicfo.domain.engines.chat.ChatPlan
import com.aicfo.domain.engines.chat.ChatReply
import com.aicfo.domain.engines.chat.ChatRequest
import com.aicfo.domain.engines.chat.LlmEngine
import com.aicfo.domain.engines.chat.RefusalReason
import com.aicfo.domain.engines.chat.ReplyAuthor
import com.aicfo.domain.engines.chat.ToolCall
import com.aicfo.domain.engines.chat.ToolResult
import com.aicfo.domain.engines.chat.VerbalisationDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * The chat pipeline over the household's own data (issue 10.5; §19, AI-ARC-001, ARC-005).
 *
 * Why:  AI-CHAT is pure: it decides *which* tools to call but cannot call them, because a tool is a
 *       read of this household's data and only a repository may do that (ARC-005). This class is
 *       the executor — and it is deliberately the narrow waist of the whole feature: **the tools
 *       here are the complete list of what chat can ever see**. Adding a capability means adding an
 *       executor here, which is a reviewable act, rather than the model finding its own way in.
 * What: plan → run the tools → hand the results to the model → compose through the guardrail →
 *       keep the turn.
 * Result: a [ChatTurn] a screen can render. **Nothing is written to the ledger** (P-07): the only
 *         writes are the conversation's own messages.
 * Changelog: 2026-09-26 — Created for issue 10.5.
 */
interface ChatRepository {
    /**
     * The conversation, oldest first.
     * Result: re-emits on every turn and on a clear. Input: none. Output: `Flow<List<ChatTurn>>`.
     */
    fun observeConversation(): Flow<List<ChatTurn>>

    /**
     * Answers one question.
     * Why:    the whole pipeline is one call because the steps are only meaningful together — a
     *         plan nobody executed, or a draft nobody checked, is not an answer.
     * Result: `Ok(ChatTurn)` — answered or refused, both of which are kept. `Err` only when the
     *         question itself is unusable.
     * Input:  [text] — as typed. Output: `Result<ChatTurn, AppError>`.
     */
    suspend fun ask(text: String): Result<ChatTurn, AppError>

    /**
     * Forgets the conversation (CHT-004).
     * Result: a **hard** delete — a conversation the user asked to forget must not sit in the table
     *         behind a tombstone. The rows survive only in the returned handle, in memory.
     * Input:  none. Output: `Result<ForgottenChat, AppError>`.
     * Changelog: 2026-12-24 — Returns the handle that can put it back (ADR-0091).
     */
    suspend fun clear(): Result<ForgottenChat, AppError>
}

/**
 * A conversation that has just been deleted, and the one way back (ADR-0091, CHT-004).
 * Why:    one tap on a bin wiped everything at once. Delaying the delete would break §19's promise
 *         if the app closed first, so the rows go immediately and are held here instead: drop the
 *         handle, or close the app, and they are gone for good.
 * Result: [restore] writes the turns back exactly as they were.
 * Changelog: 2026-12-24 — Created.
 */
fun interface ForgottenChat {
    /** Result: the conversation is back. Input: none. Output: `Result<Unit, AppError>`. */
    suspend fun restore(): Result<Unit, AppError>
}

/**
 * One exchange: what was asked, and what the app said back.
 * Input:  [id]; [question]; [reply] — the checked reply, or the refusal; [askedAtUtcMillis];
 *         [wordedBy] — who wrote the words, so the screen can say (P-02, ADR-0089).
 * Output: an immutable value.
 * Changelog: 2026-09-26 — Created for issue 10.5.
 */
data class ChatTurn(
    val id: String,
    val question: String,
    val reply: ChatReply,
    val askedAtUtcMillis: Long,
    val wordedBy: ReplyAuthor,
)

/**
 * [ChatRepository] over the engines and repositories already in the app (issue 10.5).
 *
 * Input:  [database]; [engine] — AI-CHAT; [llm] — the model port; [tools] — the executor;
 *         [clock]; [dispatchers]; [activeProfileId]; [idGenerator]; [cloudCalls] — records any
 *         cloud-model call made while wording a turn (CHT-005).
 * Output: the repository.
 * Changelog: 2026-09-26 — Created for issue 10.5.
 *            2026-12-22 — ADR-0088: flushes the cloud call log after each verbalisation.
 *            2026-12-22 — ADR-0089: turns name their author; the executor moved to its own file.
 */
@Suppress("LongParameterList") // the database, two engines, the executor and four seams
internal class PipelineChatRepository(
    private val database: CfoDatabase,
    private val engine: ChatEngine,
    private val llm: LlmEngine,
    private val tools: ChatToolExecutor,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
    private val activeProfileId: Flow<String>,
    private val idGenerator: IdGenerator,
    private val cloudCalls: CloudCallLog = CloudCallLog.NONE,
    /** The active profile's currency: rupee reference amounts apply to rupee profiles only (ADR-0093). */
    private val activeCurrency: Flow<AppCurrency> = flowOf(AppCurrency.DEFAULT),
) : ChatRepository {
    override fun observeConversation(): Flow<List<ChatTurn>> =
        activeProfileId.flatMapLatest { profileId ->
            database.chatDao().observeMessages(profileId).map { rows -> rows.map(::turnOf) }
        }

    override suspend fun ask(text: String): Result<ChatTurn, AppError> =
        withContext(dispatchers.io) {
            val request = ChatRequest(text = text, nowUtcMillis = clock.nowUtcMillis())
            engine.plan(request).flatMap { plan ->
                runCatchingToResult { answer(request, plan) }
            }
        }

    override suspend fun clear(): Result<ForgottenChat, AppError> =
        withContext(dispatchers.io) {
            runCatchingToResult {
                val profileId = activeProfileId.first()
                val rows =
                    database.withTransaction {
                        // The row count is not a question with a consequence; that the rows are gone is.
                        database.chatDao().observeMessages(profileId).first().also {
                            database.chatDao().deleteAll(profileId)
                        }
                    }
                ForgottenChat { restore(rows) }
            }
        }

    /**
     * Writes deleted turns back, into the profile they came from.
     * Result: all of them, or none. Input: [rows] — as they were stored. Output: `Result<Unit, AppError>`.
     * Changelog: 2026-12-24 — Created.
     */
    private suspend fun restore(rows: List<ChatMessageEntity>): Result<Unit, AppError> =
        withContext(dispatchers.io) {
            runCatchingToResult { database.withTransaction { rows.forEach { database.chatDao().upsert(it) } } }
        }

    /**
     * Runs the plan and keeps the turn.
     * Why:    the model is asked **after** the tools have answered and is handed only their
     *         results (§19.4, P-01). A refused plan skips the tools and the model entirely, so an
     *         out-of-scope question reads nothing at all.
     * Result: the stored turn. Input: [request]; [plan]. Output: [ChatTurn].
     */
    private suspend fun answer(
        request: ChatRequest,
        plan: ChatPlan,
    ): ChatTurn {
        val results = if (plan.refusal == null) plan.calls.map { execute(it) } else emptyList()
        val currency = activeCurrency.first()
        val draft =
            if (plan.refusal != null || results.any { it.failed }) {
                null
            } else {
                val spoken = llm.verbalise(VerbalisationDraft(plan.intent, results, currency = currency))
                // CHT-005: any prompt that went to the cloud model during that call is logged now,
                // whether or not its reply was used. A failed write is retried next turn.
                cloudCalls.flush()
                when (spoken) {
                    is Ok -> spoken.value
                    is Err -> null
                }
            }
        val reply =
            engine.compose(
                ChatComposition(
                    request = request,
                    plan = plan,
                    results = results,
                    draft = draft,
                    modelId = llm.id,
                    currency = currency,
                ),
            )
        val value =
            when (reply) {
                is Ok -> reply.value
                is Err -> error("compose refused: ${reply.error}")
            }
        return store(request, value)
    }

    /**
     * Result: one tool's result, or a failed one when it could not answer.
     * Input:  [call]. Output: [ToolResult].
     */
    private suspend fun execute(call: ToolCall): ToolResult = tools.run(call)

    /** Result: the turn, written to the conversation. Input: [request]; [reply]. Output: the turn. */
    private suspend fun store(
        request: ChatRequest,
        reply: ChatReply,
    ): ChatTurn {
        val turn =
            ChatTurn(
                id = idGenerator.newId("chat"),
                question = request.text,
                reply = reply,
                askedAtUtcMillis = request.nowUtcMillis,
                wordedBy = ReplyAuthor.of(llm.id),
            )
        database.chatDao().upsert(
            ChatMessageEntity(
                id = turn.id,
                profileId = activeProfileId.first(),
                question = turn.question,
                answer = reply.text,
                intent = reply.chipsIntent(),
                refusal = reply.refusal?.name,
                modelId = llm.id,
                citations = reply.citations.joinToString(","),
                askedAtUtcMillis = turn.askedAtUtcMillis,
                createdAtUtcMillis = turn.askedAtUtcMillis,
                updatedAtUtcMillis = turn.askedAtUtcMillis,
            ),
        )
        return turn
    }

    /**
     * Rebuilds a turn from its row.
     * Why:    a stored turn keeps the **words and the refusal**, not the figures. The figures were
     *         checked when the reply was composed; re-showing them from a row would be asserting
     *         them again without a guardrail, months later, against data that has since changed.
     * Result: the turn as it can honestly be re-shown. Input: [row]. Output: [ChatTurn].
     */
    private fun turnOf(row: ChatMessageEntity): ChatTurn =
        ChatTurn(
            id = row.id,
            question = row.question,
            reply =
                ChatReply(
                    text = row.answer,
                    figures = emptyList(),
                    chips = emptyList(),
                    citations = row.citations.split(",").filter { it.isNotBlank() },
                    refusal = row.refusal?.let { name -> RefusalReason.entries.firstOrNull { it.name == name } },
                    verified = emptyList(),
                    provenance =
                        com.aicfo.core.model.EngineProvenance(
                            engineId = "AI-CHAT",
                            engineVersion = "1.0",
                            computedAtUtcMillis = row.askedAtUtcMillis,
                            inputWindow = "model=${row.modelId}",
                        ),
                ),
            askedAtUtcMillis = row.askedAtUtcMillis,
            wordedBy = ReplyAuthor.of(row.modelId),
        )

    /** Result: the intent to store, as a name. Input: the receiver. Output: `String?`. */
    private fun ChatReply.chipsIntent(): String? = chips.firstOrNull()?.name
}
