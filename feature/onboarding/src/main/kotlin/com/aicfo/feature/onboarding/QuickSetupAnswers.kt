package com.aicfo.feature.onboarding

import com.aicfo.domain.engines.quicksetup.QuickSetupInput

/**
 * The quick-setup figures that were typed but cannot be read.
 * Why:    such a figure was treated as left blank, so a rent vanished without a word and the budget
 *         was worked out as if there were none (P-02).
 * Result: empty when the step can be saved; blank means "not answered" and is fine.
 * Input:  the receiver. Output: the fields, first one first. Changelog: 2027-01-02 — Created.
 */
internal fun OnboardingUiState.findQuickSetupProblems(): Set<QuickSetupField> =
    mapOf(
        QuickSetupField.INCOME to monthlyIncomeText,
        QuickSetupField.RENT to rentOrEmiText,
        QuickSetupField.SAVINGS to typicalSavingsText,
    ).filterValues { !QuickSetupInput.canRead(it) }.keys

/**
 * Records one edit to a quick-setup figure.
 * Result: the state with the plan worked out again, and the mark gone from a figure that now reads.
 *         A mark is never added here, only by Next, so nobody is corrected mid-typing.
 * Input:  the receiver, already holding the new text; [setup]. Output: [OnboardingUiState].
 * Changelog: 2027-01-02 — Created.
 */
internal fun OnboardingUiState.withQuickSetupEdit(setup: FinancialSetupCoordinator): OnboardingUiState =
    withDerivedPlan(setup).copy(quickSetupProblems = quickSetupProblems intersect findQuickSetupProblems())
