package com.aicfo.data.repository

import com.aicfo.core.database.entity.RecurringRuleEntity
import com.aicfo.core.model.Money
import com.aicfo.core.model.Payday
import com.aicfo.domain.engines.quicksetup.RecurringKind
import com.aicfo.domain.engines.recurring.Cadence
import com.aicfo.domain.engines.recurring.CadenceCode
import com.aicfo.domain.engines.recurring.isSameSalaryAs
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

/*
 * Reading and writing a payday on a `recurring_rule` row (ADR-0094).
 * Why:  the goals screen, the forecast and the payday setting all need "when is the salary due?" from
 *       the same rows; three readings of one column would drift.
 * Changelog: 2026-12-28 — Created for ADR-0094.
 *            2026-12-29 — One selector, [salary], for all three.
 */

/** Whether this is the salary quick setup wrote. Input: the receiver. Output: [Boolean]. */
internal fun RecurringRuleEntity.isDeclaredSalary(): Boolean = seedKind == RecurringKind.INCOME.storedValue

/**
 * Whether this is a monthly credit the user confirmed from their own transactions. [salary] decides
 * whether it is the salary.
 * Result: `true` for a confirmed, live, monthly inflow that quick setup did not write.
 * Input:  the receiver. Output: [Boolean].
 */
internal fun RecurringRuleEntity.isDetectedSalary(): Boolean =
    isConfirmed &&
        dismissedAtUtcMillis == null &&
        deletedAtUtcMillis == null &&
        seedKind == null &&
        amountMinor > 0L &&
        CadenceCode.decode(cadence)?.first in MONTHLY_CADENCES

/**
 * The payday a rule's cadence and due date describe.
 * Result: the payday, or `null` for a cadence that is not monthly or a date that will not parse.
 * Input:  the receiver. Output: [Payday]?.
 */
internal fun RecurringRuleEntity.payday(): Payday? =
    when (CadenceCode.decode(cadence)?.first) {
        Cadence.MONTHLY_LAST_WORKING_DAY -> Payday.LastWorkingDay
        Cadence.MONTHLY ->
            runCatching { LocalDate.parse(nextDueIsoDate).dayOfMonth }.getOrNull()?.let(Payday::DayOfMonth)
        else -> null
    }

/**
 * The rule moved to another payday.
 * Why:    the forecast counts a monthly rule from its anchor date, so a payday on the 31st anchored in
 *         February would stay on the 28th for ever. The anchor is therefore the most recent month
 *         that really has the day; the forecast rolls it forward.
 * Result: the rule with its cadence and anchor changed. Input: the receiver; [payday]; [today];
 *         [nowUtcMillis] — the injected clock's instant (TIM-001). Output: [RecurringRuleEntity].
 */
internal fun RecurringRuleEntity.movedTo(
    payday: Payday,
    today: LocalDate,
    nowUtcMillis: Long,
): RecurringRuleEntity {
    val (cadence, anchor) =
        when (payday) {
            Payday.LastWorkingDay -> Cadence.MONTHLY_LAST_WORKING_DAY to payday.nextOnOrAfter(today)
            is Payday.DayOfMonth -> Cadence.MONTHLY to anchorFor(payday, today)
        }
    return copy(
        cadence = CadenceCode.encode(cadence, everyDays = null),
        nextDueIsoDate = anchor.toString(),
        updatedAtUtcMillis = nowUtcMillis,
    )
}

/**
 * The one salary among a profile's rules (ADR-0094).
 * Why:    Settings, the forecast and the goals anchor each asked "which rule is the salary?" in their
 *         own way, so a tenant's rent could be the salary to one and not to another.
 * Input:  [declared] — typed at quick setup; [detected] — the same salary confirmed from transactions,
 *         or, with nothing declared, the largest confirmed monthly credit.
 * Output: an immutable value. Changelog: 2026-12-29 — Created.
 */
internal data class Salary(
    val declared: RecurringRuleEntity?,
    val detected: RecurringRuleEntity?,
) {
    /** The rule that answers: the measured one first. */
    val rule: RecurringRuleEntity? get() = detected ?: declared

    /** The payday, or `null` while it is only quick setup's unconfirmed "the 1st" (P-03). */
    val payday: Payday? get() = rule?.takeIf { it.isConfirmed }?.payday()
}

/**
 * Picks the salary out of the rules.
 * Why:    with a declared salary, a monthly credit is that salary when it is at least half of it
 *         (`salary_match`). Any other credit is separate income: never moved, never hiding the salary.
 * Result: the declared rule and the credit closest to it; the larger one on a tie.
 * Input:  the receiver — a profile's live rules. Output: [Salary]. Changelog: 2026-12-29 — Created.
 */
internal fun List<RecurringRuleEntity>.salary(): Salary {
    val declared = firstOrNull { it.isDeclaredSalary() }
    val credits = filter { it.isDetectedSalary() }
    val detected =
        if (declared == null) {
            credits.maxByOrNull { it.amountMinor }
        } else {
            credits
                .filter { Money(it.amountMinor).isSameSalaryAs(Money(declared.amountMinor)) }
                .minWithOrNull(compareBy({ abs(it.amountMinor - declared.amountMinor) }, { -it.amountMinor }))
        }
    return Salary(declared, detected)
}

/**
 * The salary-credit day of the month `RULE-PAY-FIRST` anchors on (issue 7.4).
 * Why:    the profile already answered it, at onboarding or in Settings. For a last-working-day salary
 *         the day changes every month, so it is worked out for the next one.
 * Result: the day, or `null` when Settings shows no payday either; the screen then says nothing rather
 *         than inventing one (P-03).
 * Input:  the receiver — the profile's live rules; [today]. Output: `Int?`.
 * Changelog: 2026-12-28 — Moved from `GoalRepository`; knows the last working day.
 *            2026-12-29 — Reads the same [salary] Settings does.
 */
internal fun List<RecurringRuleEntity>.paydayAnchor(today: LocalDate): Int? =
    salary().payday?.let { if (it is Payday.DayOfMonth) it.day else it.nextOnOrAfter(today).dayOfMonth }

/**
 * The rules a forecast may project, without counting one salary twice (ADR-0094).
 * Why:    a user can both declare a payday in Settings and confirm the same salary from their
 *         transactions. The confirmed one is measured, so it wins. Other income is left alone.
 * Result: the receiver, minus the declared salary when the same one was detected. Output: the rules.
 * Changelog: 2026-12-29 — Only when the amounts can be one salary (`salary_match`).
 */
internal fun List<RecurringRuleEntity>.withOneSalary(): List<RecurringRuleEntity> =
    if (salary().detected != null) filterNot { it.isDeclaredSalary() } else this

/** The most recent date with [payday]'s own day number, on or before [today]'s next one. */
private fun anchorFor(
    payday: Payday.DayOfMonth,
    today: LocalDate,
): LocalDate =
    generateSequence(YearMonth.from(payday.nextOnOrAfter(today))) { it.minusMonths(1) }
        .first { it.lengthOfMonth() >= payday.day }
        .atDay(payday.day)

/** The two cadences a monthly salary can have. */
private val MONTHLY_CADENCES = setOf(Cadence.MONTHLY, Cadence.MONTHLY_LAST_WORKING_DAY)
