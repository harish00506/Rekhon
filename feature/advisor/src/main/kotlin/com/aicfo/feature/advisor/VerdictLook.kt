package com.aicfo.feature.advisor

import androidx.compose.ui.graphics.vector.ImageVector
import com.aicfo.core.designsystem.component.CfoHeroTone
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.domain.engines.purchase.Verdict

/**
 * How each verdict looks on the hero card (screen review 2026-12-24; P-02).
 *
 * Why:  all three verdicts led with the same accent card, so "Not now" looked as cheerful as
 *       "Comfortable" until the words were read. The accent is kept for the good answer; the other
 *       two use the quieter ink hero, told apart by their badge. The verdict's words are always
 *       there, so no colour carries the meaning alone.
 * What: the card's tone, and the badge's glyph and tone, per verdict.
 * Result: read by [VerdictCard].
 * Changelog: 2026-12-24 — Created for the screen review.
 *
 * Input:  [hero] — the card's fill; [icon] and [badge] — the glyph and its colours.
 * Output: an immutable value.
 */
internal data class VerdictLook(
    val hero: CfoHeroTone,
    val icon: ImageVector,
    val badge: CfoTone,
) {
    companion object {
        /** Result: the look for [verdict]. Input: [verdict]. Output: [VerdictLook]. */
        fun of(verdict: Verdict): VerdictLook =
            when (verdict) {
                Verdict.COMFORTABLE -> VerdictLook(CfoHeroTone.ACCENT, CfoIcons.Check, CfoTone.ACCENT)
                Verdict.STRETCH -> VerdictLook(CfoHeroTone.INK, CfoIcons.Caution, CfoTone.WARNING)
                Verdict.NOT_NOW -> VerdictLook(CfoHeroTone.INK, CfoIcons.Close, CfoTone.NEGATIVE)
            }
    }
}
