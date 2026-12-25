package com.aicfo.feature.advisor

import com.aicfo.core.designsystem.component.CfoHeroTone
import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.domain.engines.purchase.Verdict
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A refusal does not look like a yes (screen review 2026-12-24).
 *
 * Why:  the three verdicts shared one cheerful card. The screenshots show the result; this pins the
 *       rule behind them, so a new verdict or a tidy-up cannot quietly bring the shared look back.
 * What: only COMFORTABLE takes the accent, and no two verdicts share a badge.
 * Result: the look follows the answer.
 * Changelog: 2026-12-24 — Created.
 */
class VerdictLookTest {
    @Test
    fun `only a comfortable verdict takes the accent card`() {
        val accented = Verdict.entries.filter { VerdictLook.of(it).hero == CfoHeroTone.ACCENT }

        assertEquals(listOf(Verdict.COMFORTABLE), accented)
    }

    @Test
    fun `each verdict has its own badge glyph and tone`() {
        val looks = Verdict.entries.map { VerdictLook.of(it) }

        assertEquals(looks.size, looks.map { it.icon }.distinct().size)
        assertEquals(looks.size, looks.map { it.badge }.distinct().size)
        assertEquals(CfoTone.NEGATIVE, VerdictLook.of(Verdict.NOT_NOW).badge)
    }
}
