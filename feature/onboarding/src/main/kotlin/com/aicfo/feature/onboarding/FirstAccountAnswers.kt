package com.aicfo.feature.onboarding

import androidx.annotation.StringRes
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.MoneyFormatter

/**
 * The first-account step, as typed.
 * Input:  [name] — blank means skipped; [type]; [balanceText] — blank means zero, and what is owed for
 *         a card; [balanceIsoDate] — the day that balance is from (TIM-002); [currencyCode].
 * Changelog: 2026-12-25 — Created, for the coordinator's sixth argument.
 */
data class FirstAccountAnswers(
    val name: String,
    val type: AccountType,
    val balanceText: String,
    val balanceIsoDate: String,
    val currencyCode: String,
)

/**
 * What can stop the first account being saved, in the order the fields appear.
 * Input:  [message] — the sentence that says how to fix it. Changelog: 2026-12-25 — Created.
 */
enum class AccountStepProblem(
    @StringRes val message: Int,
) {
    /** A balance was typed for an account with no name. */
    NAME_MISSING(R.string.onboarding_account_name_missing),

    /** The balance is not an amount the app can hold exactly. */
    BALANCE_UNREADABLE(R.string.onboarding_account_balance_unreadable),
}

/** Result: the step's answers as one value. Input: the receiver. Output: [FirstAccountAnswers]. */
internal fun OnboardingUiState.toFirstAccount(): FirstAccountAnswers =
    FirstAccountAnswers(
        name = accountName.trim(),
        type = accountType,
        balanceText = accountOpeningBalanceText,
        balanceIsoDate = accountBalanceIsoDate,
        currencyCode = currencyCode,
    )

/**
 * What is wrong with the first-account step.
 * Why:    a balance with no name used to be dropped without a word, and an unreadable one said "try
 *         again", which could never work (UX review 2026-12-25).
 * Result: empty when the step can be saved, including when both fields are blank: that is a skip.
 * Input:  the receiver. Output: the problems, first field first. Changelog: 2026-12-25 — Created.
 */
internal fun OnboardingUiState.findAccountProblems(): Set<AccountStepProblem> =
    buildSet {
        val typed = accountOpeningBalanceText
        if (typed.isBlank()) return@buildSet
        if (accountName.isBlank()) add(AccountStepProblem.NAME_MISSING)
        if (MoneyFormatter.parse(typed) == null) add(AccountStepProblem.BALANCE_UNREADABLE)
    }

/**
 * Records one edit to the first-account step.
 * Result: the state with that field replaced, and any problem it fixed gone.
 * Input:  the receiver; [event]. Output: [OnboardingUiState]. Changelog: 2026-12-25 — Created.
 */
internal fun OnboardingUiState.withAccountAnswer(event: OnboardingEvent.AccountAnswer): OnboardingUiState =
    when (event) {
        is OnboardingEvent.AccountNameChanged -> copy(accountName = event.name)
        is OnboardingEvent.AccountTypeChanged -> copy(accountType = event.type)
        is OnboardingEvent.AccountOpeningBalanceChanged -> copy(accountOpeningBalanceText = event.text)
        is OnboardingEvent.AccountBalanceDateChanged -> copy(accountBalanceIsoDate = event.isoDate)
    }.withFixedAccountProblems()

/**
 * Drops the problems the last edit fixed.
 * Result: the state; a problem is never added here, only by Finish. Input: the receiver.
 * Output: [OnboardingUiState]. Changelog: 2026-12-25 — Created.
 */
private fun OnboardingUiState.withFixedAccountProblems(): OnboardingUiState =
    copy(accountProblems = accountProblems intersect findAccountProblems())
