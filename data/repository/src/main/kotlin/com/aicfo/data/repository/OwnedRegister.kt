package com.aicfo.data.repository

import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.ownership.CareRecord
import com.aicfo.domain.engines.ownership.ItemAssessment
import com.aicfo.domain.engines.ownership.RenewalAssessment

/**
 * Everything the "things you own" screen shows (ADR-0090; ARC-005).
 *
 * Input:  [items]; [renewals]; [yearlyRenewalCost] — AI-OWN's sum; [provenance] — AI-OWN's.
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class OwnedRegister(
    val items: List<OwnedEntry>,
    val renewals: List<RenewalAssessment>,
    val yearlyRenewalCost: Money,
    val provenance: EngineProvenance,
)

/**
 * One item, its history and its next service.
 * Input:  [assessment] — AI-OWN's; [care] — newest first, with the ids an edit needs; [service] —
 *         AI-APP's, or `null` for a kind that has no service schedule.
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class OwnedEntry(
    val assessment: ItemAssessment,
    val care: List<CareEntry> = emptyList(),
    val service: ServiceForecast? = null,
)

/**
 * One recorded service or repair.
 * Input:  [id]; [record]; [note]. Output: an immutable value.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class CareEntry(
    val id: String,
    val record: CareRecord,
    val note: String? = null,
)

/**
 * The next service AI-APP predicts, in this layer's own type (ADR-0070, ADR-0090).
 * Why:    the screen needs a date and a price range, not the whole appliance engine.
 * Input:  [dueIsoDate]; [needsAttention] — AI-APP raised a due or overdue alert; [low] and [high] —
 *         the usual price, `null` when none is known in the profile's currency;
 *         [expected] — the forecast's single figure, `null` once the date has
 *         passed; [provenance] — AI-APP's.
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 *         2026-12-26 — [low] and [high] may be absent (ADR-0093).
 */
data class ServiceForecast(
    val dueIsoDate: String,
    val needsAttention: Boolean,
    val low: Money?,
    val high: Money?,
    val expected: Money?,
    val provenance: EngineProvenance,
)

/**
 * A cost the register expects, dated, for the cash-flow forecast (§9).
 * Input:  [label]; [isoDate]; [amount] — positive paise. Output: an immutable value.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class OwnedOutflow(
    val label: String,
    val isoDate: String,
    val amount: Money,
)
