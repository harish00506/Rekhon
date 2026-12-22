package com.aicfo.ml.llm

import android.content.Context
import com.aicfo.domain.engines.chat.ToolVerdict

/**
 * The Purchase Advisor's verdict in the app's language (ADR-0089; §21.6).
 *
 * Why:  the same three labels the advisor screen shows, so chat and that screen never seem to
 *       disagree about one purchase.
 * Result: one lookup. Changelog: 2026-12-22 — Created for ADR-0089.
 * Input:  [context] — for the string resources only. Output: a [VerdictWords].
 */
internal class VerdictWords(
    private val context: Context,
) {
    /** Result: e.g. "Not now". Input: [verdict]. Output: [String]. Changelog: 2026-12-22 — Created. */
    fun of(verdict: ToolVerdict): String =
        context.getString(
            when (verdict) {
                ToolVerdict.COMFORTABLE -> R.string.llm_verdict_comfortable
                ToolVerdict.STRETCH -> R.string.llm_verdict_stretch
                ToolVerdict.NOT_NOW -> R.string.llm_verdict_not_now
            },
        )
}
