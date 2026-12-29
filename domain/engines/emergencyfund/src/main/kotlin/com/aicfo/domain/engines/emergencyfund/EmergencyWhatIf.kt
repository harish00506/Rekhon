package com.aicfo.domain.engines.emergencyfund

import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Money
import java.time.LocalDate

/**
 * A change the user is trying out on their emergency fund (ADR-0094).
 * Why:  the chat's switches and sliders ask "what if?", and the answer must come from the engine that
 *       sized the real fund, not from the screen (P-03).
 * Input:  [plan] — the current assessment; [choice] — the parts to count; [months] — how many months
 *         to hold; [setAsideSteps] — how far along the monthly slider, 0 being nothing; [today] — in
 *         the profile's zone (TIM-001). Output: immutable. Changelog: 2026-12-28 — Created.
 */
data class EmergencyWhatIfInput(
    val plan: EmergencyFundPlan,
    val choice: EmergencyCoverChoice,
    val months: Int,
    val setAsideSteps: Int,
    val today: LocalDate,
)

/**
 * What the change would mean.
 * Input:  [lines] — every part, counted or not; [monthlyCover] — `null` when needs are not known;
 *         [target]; [shortfall]; [setAside] — what the slider's step is worth each month;
 *         [monthsToTarget] — whole months until the fund is full, 0 when it already is, `null` when
 *         nothing is set aside or needs are not known; [fullOnIsoDate] — that many months from today
 *         (TIM-002). Output: immutable. Changelog: 2026-12-28 — Created for ADR-0094.
 */
data class EmergencyWhatIf(
    val lines: List<CoverLine>,
    val monthlyCover: Money?,
    val target: Money,
    val shortfall: Money,
    val setAside: Money,
    val monthsToTarget: Int?,
    val fullOnIsoDate: String?,
)
