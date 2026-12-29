package com.aicfo.domain.engines.recurring

import com.aicfo.core.model.Money

/**
 * Whether a recurring rule the user already decided about answers this proposal (FR-TXN-006).
 *
 * Why:    the detector must propose a series only once, and since 1.2 one payee can hold several:
 *         Jio's ₹299 and ₹719 plans share the name "Jio". So a rule answers a proposal when its name
 *         is the proposal's label **and**, for an automatic price tier, its amount is within the
 *         tier tolerance. A tagged plan's label already names the plan ("Jio · Unlimited 28d"), so
 *         the name alone decides, and a price rise inside the plan does not bring it back.
 *         A rule written before 1.2 carries the bare payee name and its amount, so it still hides
 *         the tier it was confirmed for, and only that tier.
 * Result: `true` when the rule answers this proposal.
 * Input:  the receiver — a proposal; [ruleName] — the rule's name, any case; [ruleAmount] — its
 *         signed paise; [rules] — the tier tolerance. Output: [Boolean].
 * Changelog: 2026-12-20 — Created.
 */
fun RecurringSeries.isAnsweredBy(
    ruleName: String,
    ruleAmount: Money,
    rules: RecurringRules = RecurringRules(),
): Boolean =
    ruleName.trim().lowercase() == label.trim().lowercase() &&
        (plan != null || medianAmount.sameTierAs(ruleAmount, rules))

/**
 * Whether two amounts are one price tier: within RULE-RECUR-DETECT's `amount_tolerance_pct` of
 * [reference] (2026-12-20).
 * Why:    the one definition of "the same price" — the detector splits tiers with it, and the
 *         repository uses it to find the rule a newly tagged plan replaces.
 * Result: `true` when the receiver is within the tolerance of [reference].
 * Input:  the receiver; [reference]; [rules]. Output: [Boolean].
 * Changelog: 2026-12-20 — Created.
 */
fun Money.sameTierAs(
    reference: Money,
    rules: RecurringRules = RecurringRules(),
): Boolean = within(reference, rules.amountTolerancePct)

/**
 * Whether a monthly credit is the salary the user typed at setup, seen in their transactions (ADR-0094).
 * Why:    a tenant's rent or a pension is a monthly credit too. Treating it as the salary hid the real
 *         one from the forecast and moved the rent to payday.
 * Result: `true` when the receiver is at least `salary_match.min_pct_of_declared` of [declared], with no
 *         upper limit: a raise is still the salary.
 * Input:  the receiver; [declared]; [rules]. Output: [Boolean]. Changelog: 2026-12-29 — Created.
 */
fun Money.isSameSalaryAs(
    declared: Money,
    rules: RecurringRules = RecurringRules(),
): Boolean = isAtLeast(rules.salaryMinPctOfDeclared, declared)
