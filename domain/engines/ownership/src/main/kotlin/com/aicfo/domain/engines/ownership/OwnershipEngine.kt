package com.aicfo.domain.engines.ownership

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Result
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.domain.engines.ownership.types.CareType
import com.aicfo.domain.engines.ownership.types.ItemKind
import com.aicfo.domain.engines.ownership.types.LifeStage
import com.aicfo.domain.engines.ownership.types.RenewalKind
import com.aicfo.domain.engines.ownership.types.RenewalStage
import com.aicfo.domain.engines.ownership.types.RepairAdvice

/**
 * AI-OWN: the things a household owns and its yearly renewals (ADR-0090; §12, P-02, P-03, P-07).
 *
 * Why:  replacing a phone, mending a headset and renewing a domain are all costs a person could
 *       have seen coming. The dates and the comparison are arithmetic, so they are worked out here
 *       and never by a model.
 * What: one question asked of the whole register.
 * Result: every item with its stage and, when a repair price was given, a suggestion; every renewal
 *       with its stage; and what the renewals cost a year.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
fun interface OwnershipEngine {
    /**
     * Assesses the register.
     * Result: `Ok(overview)`; `Err(Validation("ownership.<field>"))` for a date or figure that cannot be.
     * Input:  [input]. Output: `Result<OwnershipOverview, AppError>`.
     */
    fun assess(input: OwnershipInput): Result<OwnershipOverview, AppError>
}

/**
 * Builds the engine (ARC-003: the implementation stays internal).
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
object OwnershipEngineFactory {
    /** Result: the engine on the bundled knowledge. Input: none. Output: [OwnershipEngine]. */
    fun create(): OwnershipEngine = KbOwnershipEngine()
}

/**
 * Everything one assessment reads.
 * Input:  [todayIsoDate] — the profile's own today (TIM-001/002); [nowUtcMillis] — provenance only;
 *         [items]; [renewals].
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class OwnershipInput(
    val todayIsoDate: String,
    val nowUtcMillis: Long,
    val items: List<OwnedItem> = emptyList(),
    val renewals: List<YearlyRenewal> = emptyList(),
)

/**
 * One owned thing and what has been done to it.
 * Input:  [id]; [label] — the user's name for it; [kind]; [purchasedOnIsoDate] — ISO (TIM-002);
 *         [price] — what was paid, or `null` when not on file; [lifeMonths] — the user's own
 *         expectation, or `null` for the usual one; [warrantyMonths] — or `null` when unknown;
 *         [care] — services and repairs; [repairQuote] — the price of a repair being considered.
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class OwnedItem(
    val id: String,
    val label: String,
    val kind: ItemKind,
    val purchasedOnIsoDate: String,
    val price: Money? = null,
    val lifeMonths: Int? = null,
    val warrantyMonths: Int? = null,
    val care: List<CareRecord> = emptyList(),
    val repairQuote: Money? = null,
)

/**
 * One service or repair.
 * Input:  [onIsoDate]; [type]; [cost] — `null` when the bill is forgotten, never zero (P-03).
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class CareRecord(
    val onIsoDate: String,
    val type: CareType,
    val cost: Money? = null,
)

/**
 * Something paid for once a year, such as a website domain.
 * Input:  [id]; [label]; [kind]; [dueIsoDate] — the next renewal date; [cost] — or `null`.
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class YearlyRenewal(
    val id: String,
    val label: String,
    val kind: RenewalKind,
    val dueIsoDate: String,
    val cost: Money? = null,
)

/**
 * The register, assessed.
 * Input:  [items] — those needing a decision soonest first; [renewals] — soonest first;
 *         [yearlyRenewalCost] — the sum of the renewals that have a price; [provenance].
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class OwnershipOverview(
    val items: List<ItemAssessment>,
    val renewals: List<RenewalAssessment>,
    val yearlyRenewalCost: Money,
    val provenance: EngineProvenance,
)

/**
 * One item's answer.
 * Input:  [item]; [ageMonths] — whole months owned; [lifeMonths] and [lifeIsUsual] — the life used,
 *         and whether it is the knowledge base's rather than the user's; [endOfLifeIsoDate];
 *         [stage]; [warranty] — `null` when unknown; [careSpent] — every recorded cost;
 *         [setAsideMonthly] — what to put by each month to replace it at the price paid, only while
 *         [LifeStage.PLAN_AHEAD] and with a price; [repair] — only when a quote was given.
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class ItemAssessment(
    val item: OwnedItem,
    val ageMonths: Int,
    val lifeMonths: Int,
    val lifeIsUsual: Boolean,
    val endOfLifeIsoDate: String,
    val stage: LifeStage,
    val warranty: WarrantyStanding?,
    val careSpent: Money,
    val setAsideMonthly: Money?,
    val repair: RepairVerdict?,
)

/**
 * An item's warranty.
 * Input:  [endsOnIsoDate]; [isActive] — true on the last day too. Output: an immutable value.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class WarrantyStanding(
    val endsOnIsoDate: String,
    val isActive: Boolean,
)

/**
 * Repair or replace, with the figures compared (P-02).
 * Input:  [advice]; [spend] — the quote plus recent repairs; [limit] — the most worth spending, or
 *         `null` without a price. Output: an immutable value.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class RepairVerdict(
    val advice: RepairAdvice,
    val spend: Money,
    val limit: Money?,
)

/**
 * One renewal's answer.
 * Input:  [renewal]; [daysAway] — negative once passed; [stage]; [nextDueIsoDate] — the date to
 *         store when the user says it is renewed. Output: an immutable value.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
data class RenewalAssessment(
    val renewal: YearlyRenewal,
    val daysAway: Int,
    val stage: RenewalStage,
    val nextDueIsoDate: String,
)
