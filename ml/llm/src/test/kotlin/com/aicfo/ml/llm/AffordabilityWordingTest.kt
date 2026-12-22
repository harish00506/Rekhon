package com.aicfo.ml.llm

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.chat.ChatIntent
import com.aicfo.domain.engines.chat.FigureKind
import com.aicfo.domain.engines.chat.ToolFigure
import com.aicfo.domain.engines.chat.ToolName
import com.aicfo.domain.engines.chat.ToolResult
import com.aicfo.domain.engines.chat.ToolVerdict
import com.aicfo.domain.engines.chat.VerbalisationDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * AI-PA's verdict in the app's own words (ADR-0089; P-03, §13.1).
 *
 * Why:  AI-GRD verifies figures only. "You can afford it" with correct amounts would pass it over a
 *       purchase the engine refused, so these answers are the template's alone.
 * Changelog: 2026-12-22 — Created for ADR-0089.
 */
@RunWith(RobolectricTestRunner::class)
class AffordabilityWordingTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val template = TemplateLlmEngine(context)

    @Test
    fun `the template leads with the verdict`() {
        assertEquals(
            "Comfortable: paying ₹5,000.00 in cash would leave you with ₹3,36,600.00.",
            template.verbalise(draft(ToolVerdict.COMFORTABLE, "leftAfter", 3_36_600_00L, price = 5_000_00L)).ok(),
        )
        assertEquals(
            "Not now: paying ₹4,50,000.00 in cash would leave you short by ₹1,08,400.00.",
            template.verbalise(draft(ToolVerdict.NOT_NOW, "shortBy", 1_08_400_00L)).ok(),
        )
    }

    @Test
    fun `every verdict has words`() {
        ToolVerdict.entries.forEach { assertTrue("$it", VerdictWords(context).of(it).isNotBlank()) }
    }

    @Test
    fun `a missing figure claims nothing`() {
        val draft =
            VerbalisationDraft(
                ChatIntent.AFFORD,
                listOf(ToolResult(ToolName.PURCHASE_CHECK, verdict = ToolVerdict.NOT_NOW)),
            )

        assertEquals("I could not find anything to answer that with yet.", template.verbalise(draft).ok())
    }

    @Test
    fun `affordability never reaches a model, in any language`() {
        // Measured live on 2026-12-22: Sarvam wrote "short by" for money left over. Every figure was
        // right, so AI-GRD would have passed it. The routing rule is what stops it.
        val draft = draft(ToolVerdict.NOT_NOW, "shortBy", 1_08_400_00L)

        listOf(
            "en",
            "hi",
            "kn",
            "ta",
        ).forEach { assertEquals(it, LlmRoute.TEMPLATE, LlmRouting.BUNDLED.route(draft, it)) }
    }

    @Test
    fun `budget and debt say both sides of the figure`() {
        val budget = listOf(amount("spent", 12_000_00L), amount("budgeted", 20_000_00L))
        assertEquals(
            "You have spent ₹12,000.00 of the ₹20,000.00 you budgeted this month.",
            template.verbalise(plain(ChatIntent.BUDGET, budget)).ok(),
        )
        val debt = listOf(amount("totalOwed", 50_000_00L), amount("interestIfOnlyMinimumsPaid", 9_000_00L))
        val months = ToolFigure("monthsIfOnlyMinimumsPaid", FigureKind.COUNT, number = 14)
        assertEquals(
            "You owe ₹50,000.00, and paying only the minimums would cost ₹9,000.00 in interest over 14 months.",
            template.verbalise(plain(ChatIntent.DEBT, debt + months)).ok(),
        )
    }

    private fun draft(
        verdict: ToolVerdict,
        key: String,
        paise: Long,
        price: Long = 4_50_000_00L,
    ) = VerbalisationDraft(
        ChatIntent.AFFORD,
        listOf(
            ToolResult(ToolName.PURCHASE_CHECK, listOf(amount("price", price), amount(key, paise)), verdict = verdict),
        ),
    )

    private fun plain(
        intent: ChatIntent,
        figures: List<ToolFigure>,
    ) = VerbalisationDraft(intent, listOf(ToolResult(ToolName.SIMULATE, figures)))

    private fun amount(
        key: String,
        paise: Long,
    ) = ToolFigure(key, FigureKind.AMOUNT, amount = Money(paise))

    private fun Result<String, AppError>.ok(): String = (this as Ok).value
}
