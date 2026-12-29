package com.aicfo.domain.engines.emergencyfund

import com.aicfo.core.model.Money

/**
 * Answers "what if?" about a fund that was already worked out (ADR-0094; P-07).
 *
 * Why:  the same lines and target the assessment would give, for a choice nobody has saved. Kept apart
 *       from [DefaultEmergencyFundEngine] because that one says what is and this one what could be.
 * Changelog: 2026-12-28 — Created.
 *
 * Input:  [rules] — the clamp on months and the slider's steps. Output: the trial.
 */
internal class CoverTrial(private val rules: EmergencyFundRules) {
    /**
     * Result: the target for that choice and that many months, and how long the set-aside takes to get
     *         there. The months stay within `RULE-RUNWAY-M`'s clamp.
     * Input:  [input] — the plan, and what to change. Output: [EmergencyWhatIf].
     */
    fun answer(input: EmergencyWhatIfInput): EmergencyWhatIf {
        val cover = CoverMath(rules)
        val lines = cover.lines(input.plan.needs, input.plan.cover, input.choice)
        val monthly = cover.total(lines)
        val target = monthly?.times(input.months.coerceIn(rules.runwayMinMonths, rules.runwayMaxMonths))
        val shortfall = maxOf(Money.ZERO, (target ?: Money.ZERO) - input.plan.liquidFunds)
        val setAside = setAsideStep(input.plan.target) * input.setAsideSteps.coerceIn(0, rules.whatIfSteps)
        val months = if (target == null) null else monthsToFill(shortfall, setAside)
        return EmergencyWhatIf(
            lines = lines,
            monthlyCover = monthly,
            target = target ?: Money.ZERO,
            shortfall = shortfall,
            setAside = setAside,
            monthsToTarget = months,
            fullOnIsoDate = months?.let { input.today.plusMonths(it.toLong()).toString() },
        )
    }

    /**
     * What one step of the set-aside slider is worth.
     * Why:    sized from the **saved** target, so the step does not change under the user's thumb while
     *         they flip switches; rounded up to a figure a person would actually put aside.
     * Result: the step, at least one rounding unit. Input: [target]. Output: [Money].
     */
    private fun setAsideStep(target: Money): Money {
        val exact = target.minor / (rules.whatIfFastestMonths.toLong() * rules.whatIfSteps)
        val units = Math.floorDiv(exact, rules.whatIfRoundToMinor) + 1
        return Money(Math.multiplyExact(units, rules.whatIfRoundToMinor))
    }

    /**
     * Whole months until the gap is closed.
     * Result: 0 for no gap, `null` when nothing is set aside; a part month counts as one.
     * Input:  [shortfall]; [setAside]. Output: `Int?`.
     */
    private fun monthsToFill(
        shortfall: Money,
        setAside: Money,
    ): Int? =
        when {
            shortfall == Money.ZERO -> 0
            setAside == Money.ZERO -> null
            else -> Math.toIntExact((shortfall.minor - 1) / setAside.minor + 1)
        }
}
