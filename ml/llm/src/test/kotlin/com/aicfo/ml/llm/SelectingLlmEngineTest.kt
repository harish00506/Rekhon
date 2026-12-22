package com.aicfo.ml.llm

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.chat.ChatIntent
import com.aicfo.domain.engines.chat.FigureKind
import com.aicfo.domain.engines.chat.LlmEngine
import com.aicfo.domain.engines.chat.ToolFigure
import com.aicfo.domain.engines.chat.ToolName
import com.aicfo.domain.engines.chat.ToolResult
import com.aicfo.domain.engines.chat.VerbalisationDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Which model answers, and what happens when the better one cannot (ADR-0079; §19, P-02, P-04).
 *
 * Why:  adding a second model must not make the app worse on the phones that do not have it — which
 *       is most phones. So the rules are tested rather than assumed: no weights means the app
 *       behaves exactly as it did before, a neural failure costs the user nothing, a run of
 *       failures stops being retried, and the reply always says which model actually wrote it,
 *       because a provenance line that names a model that did not answer is a lie (P-02).
 * What: the five paths — absent, neural, fallback, non-English, and the failure run.
 * Result: a sentence every time.
 * Changelog: 2026-10-10 — Created for ADR-0079.
 *            2026-12-22 — ADR-0088: complexity routing and the cloud slot; the model-path tests
 *            now use a two-figure draft, since a one-figure English turn stays on the template.
 */
class SelectingLlmEngineTest {
    private val template = FakeEngine("template", Ok("The template answered."))

    @Test
    fun `with no weights installed the app answers exactly as it did before`() {
        val engine = SelectingLlmEngine(template, { null }, { "en" })

        assertEquals("The template answered.", engine.verbalise(draft()).expectOk())
        assertEquals("template", engine.id)
    }

    @Test
    fun `with weights installed the neural model answers, and is named`() {
        val neural = FakeEngine("on-device:test", Ok("The model answered."))
        val engine = SelectingLlmEngine(template, { neural }, { "en" })

        assertEquals("The model answered.", engine.verbalise(draft()).expectOk())
        assertEquals("on-device:test", engine.id)
    }

    @Test
    fun `a neural failure costs the user nothing but a plainer sentence`() {
        val neural = FakeEngine("on-device:test", Err(AppError.Validation("chat.draft.figure")))
        val engine = SelectingLlmEngine(template, { neural }, { "en" })

        assertEquals("The template answered.", engine.verbalise(draft()).expectOk())
        assertEquals("the reply must name the model that wrote it", "template", engine.id)
    }

    @Test
    fun `on a Hindi device with no cloud the translated template wins over an English-tuned model`() {
        val neural = FakeEngine("on-device:test", Ok("The model answered."))
        val engine = SelectingLlmEngine(template, { neural }, { "hi" })

        assertEquals("The template answered.", engine.verbalise(draft()).expectOk())
        assertEquals("the model must not even be built", 0, neural.calls)
    }

    @Test
    fun `after a run of failures the process stops paying for the model`() {
        val neural = FakeEngine("on-device:test", Err(AppError.Unexpected("TimeoutException")))
        val engine = SelectingLlmEngine(template, { neural }, { "en" })

        repeat(5) { engine.verbalise(draft()) }

        assertEquals("three strikes, then the template answers directly", 3, neural.calls)
    }

    @Test
    fun `a failure recovers — one bad reply does not disable the model for good`() {
        val neural = FakeEngine("on-device:test", Err(AppError.Validation("chat.draft.figure")))
        val engine = SelectingLlmEngine(template, { neural }, { "en" })

        engine.verbalise(draft())
        neural.reply = Ok("The model answered.")
        engine.verbalise(draft())
        neural.reply = Err(AppError.Validation("chat.draft.figure"))

        repeat(3) { engine.verbalise(draft()) }

        assertEquals("the counter resets on a good answer", 5, neural.calls)
    }

    @Test
    fun `a model that cannot even be built is not an error the user sees`() {
        val engine = SelectingLlmEngine(template, { error("no native library") }, { "en" })

        assertEquals("The template answered.", engine.verbalise(draft()).expectOk())
        assertEquals("template", engine.id)
    }

    @Test
    fun `a simple English turn is worded by the template even with weights installed`() {
        val neural = FakeEngine("on-device:test", Ok("The model answered."))
        val engine = SelectingLlmEngine(template, { neural }, { "en" })

        assertEquals("The template answered.", engine.verbalise(simpleDraft()).expectOk())
        assertEquals("a simple turn must not even build the model", 0, neural.calls)
    }

    @Test
    fun `a complex turn goes to the cloud first when it is ready`() {
        val neural = FakeEngine("on-device:test", Ok("The model answered."))
        val cloud = FakeEngine("sarvam-105b-conversations", Ok("Sarvam answered."))
        val engine = SelectingLlmEngine(template, { neural }, { "en" }, cloud = { cloud })

        assertEquals("Sarvam answered.", engine.verbalise(draft()).expectOk())
        assertEquals("sarvam-105b-conversations", engine.id)
        assertEquals(0, neural.calls)
    }

    @Test
    fun `with no consent or key the cloud is skipped and the phone's model answers`() {
        val neural = FakeEngine("on-device:test", Ok("The model answered."))
        val engine = SelectingLlmEngine(template, { neural }, { "en" }, cloud = { null })

        assertEquals("The model answered.", engine.verbalise(draft()).expectOk())
    }

    @Test
    fun `a cloud failure falls back to the phone's model, then the template`() {
        val neural = FakeEngine("on-device:test", Err(AppError.Unexpected("x")))
        val cloud = FakeEngine("sarvam", Err(AppError.Network(retryable = true)))
        val engine = SelectingLlmEngine(template, { neural }, { "en" }, cloud = { cloud })

        assertEquals("The template answered.", engine.verbalise(draft()).expectOk())
        assertEquals(1, cloud.calls)
        assertEquals(1, neural.calls)
        assertEquals("template", engine.id)
    }

    @Test
    fun `a Hindi question goes to the cloud even with one figure`() {
        val cloud = FakeEngine("sarvam", Ok("Sarvam answered."))
        val engine = SelectingLlmEngine(template, { null }, { "hi" }, cloud = { cloud })

        assertEquals("Sarvam answered.", engine.verbalise(simpleDraft()).expectOk())
    }

    @Test
    fun `a simple English turn never reaches the cloud`() {
        val cloud = FakeEngine("sarvam", Ok("Sarvam answered."))
        val engine = SelectingLlmEngine(template, { null }, { "en" }, cloud = { cloud })

        engine.verbalise(simpleDraft())

        assertEquals("nothing leaves the phone for a one-figure answer", 0, cloud.calls)
    }

    @Test
    fun `the cloud is tried again after a run of offline failures`() {
        val cloud = FakeEngine("sarvam", Err(AppError.Network(retryable = true)))
        val engine = SelectingLlmEngine(template, { null }, { "en" }, cloud = { cloud })

        repeat(5) { engine.verbalise(draft()) }
        cloud.reply = Ok("Sarvam answered.")

        assertEquals("back online, Sarvam answers again", "Sarvam answered.", engine.verbalise(draft()).expectOk())
        assertEquals(6, cloud.calls)
    }

    @Test
    fun `consent withdrawn between two questions stops the next cloud call`() {
        val cloud = FakeEngine("sarvam", Ok("Sarvam answered."))
        var allowed = true
        val engine = SelectingLlmEngine(template, { null }, { "en" }, cloud = { cloud.takeIf { allowed } })

        engine.verbalise(draft())
        allowed = false
        engine.verbalise(draft())

        assertEquals(1, cloud.calls)
        assertEquals("template", engine.id)
    }

    @Test
    fun `a cloud engine that throws while being built is not an error the user sees`() {
        val engine = SelectingLlmEngine(template, { null }, { "en" }, cloud = { error("no gate") })

        assertEquals("The template answered.", engine.verbalise(draft()).expectOk())
    }

    /** A complex turn: two figures, so RULE-CHT-ROUTE sends it to a model (ADR-0088). */
    private fun draft() =
        VerbalisationDraft(
            ChatIntent.SPEND,
            listOf(
                ToolResult(
                    ToolName.QUERY_SPEND,
                    listOf(
                        ToolFigure("total", FigureKind.AMOUNT, amount = Money(61_427_00L)),
                        ToolFigure("count", FigureKind.COUNT, number = 23),
                    ),
                ),
            ),
        )

    /** A simple turn: one figure, so RULE-CHT-ROUTE keeps it on the template (ADR-0088). */
    private fun simpleDraft() =
        VerbalisationDraft(
            ChatIntent.BALANCE,
            listOf(
                ToolResult(
                    ToolName.GET_BALANCE,
                    listOf(ToolFigure("liquid", FigureKind.AMOUNT, amount = Money(9_823_00L))),
                ),
            ),
        )

    private fun Result<String, AppError>.expectOk(): String {
        assertTrue("expected Ok but was $this", this is Ok)
        return (this as Ok).value
    }

    /**
     * An [LlmEngine] that returns what the test set, and counts how often it was asked.
     * Input:  [id]; [reply] — what `verbalise` returns. Output: a fake engine.
     */
    private class FakeEngine(
        override val id: String,
        var reply: Result<String, AppError>,
    ) : LlmEngine {
        var calls: Int = 0

        override fun verbalise(draft: VerbalisationDraft): Result<String, AppError> {
            calls++
            return reply
        }
    }
}
