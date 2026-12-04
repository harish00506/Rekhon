package com.aicfo.feature.dashboard

import androidx.annotation.StringRes
import com.aicfo.domain.engines.healthscore.HealthBand
import com.aicfo.domain.engines.healthscore.Pillar
import com.aicfo.domain.engines.healthscore.Signal

/*
 * The health score's words: band, pillar and lever names (§14).
 *
 * Why:  moved out of HealthSection.kt when the UI audit (2026-12-03) split its lever from its notes
 *       and took the file to detekt's eleven-function limit. The seam is the one OrderOfOperationsLabels
 *       already draws for its screen: rendering in one file, enum-to-string mapping in another.
 * What: three exhaustive `when` mappings, unchanged except for `private` becoming `internal`.
 * Changelog: 2026-12-03 — Moved from HealthSection.kt for the UI audit.
 */

/** Result: the band's word. A `when`, so a new band fails to compile until it has one. */
@StringRes
internal fun HealthBand.label(): Int =
    when (this) {
        HealthBand.EXCELLENT -> R.string.dashboard_health_band_excellent
        HealthBand.GOOD -> R.string.dashboard_health_band_good
        HealthBand.FAIR -> R.string.dashboard_health_band_fair
        HealthBand.NEEDS_ATTENTION -> R.string.dashboard_health_band_attention
        HealthBand.AT_RISK -> R.string.dashboard_health_band_at_risk
    }

/** Result: the pillar's name. */
@StringRes
internal fun Pillar.label(): Int =
    when (this) {
        Pillar.LIQUIDITY -> R.string.dashboard_health_pillar_liquidity
        Pillar.DEBT -> R.string.dashboard_health_pillar_debt
        Pillar.DISCIPLINE -> R.string.dashboard_health_pillar_discipline
        Pillar.GOALS -> R.string.dashboard_health_pillar_goals
        Pillar.PROTECTION -> R.string.dashboard_health_pillar_protection
    }

/** Result: the signal as the lever line names it. */
@StringRes
internal fun Signal.leverName(): Int =
    when (this) {
        Signal.RUNWAY -> R.string.dashboard_health_lever_runway
        Signal.OBLIGATIONS -> R.string.dashboard_health_lever_obligations
        Signal.CARD_UTILISATION -> R.string.dashboard_health_lever_cards
        Signal.SAVINGS_RATE -> R.string.dashboard_health_lever_savings
        Signal.BUDGET_ADHERENCE -> R.string.dashboard_health_lever_budgets
        Signal.GOALS_ON_TRACK -> R.string.dashboard_health_lever_goals
    }
