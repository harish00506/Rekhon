package com.aicfo.feature.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.aicfo.core.designsystem.component.CfoAmountField
import com.aicfo.core.designsystem.component.CfoDateField
import com.aicfo.core.designsystem.component.CfoScreenHeader
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.component.fieldError
import com.aicfo.core.model.AccountType

/**
 * Step 6 — the first account and what it holds now (FR-ONB-001 step 4; issue 2.5).
 *
 * Why:    the last of FR-ONB-001's four steps, deferred by ADR-0002 until a repository existed to
 *         store it. **Skippable, and skipping means leaving the name blank** — there is no separate
 *         Skip action because there is nothing to skip past: an unnamed account is simply not
 *         created, and inventing an empty one for a user who declined would be fabricating data
 *         (P-03).
 *
 *         Only three fields, against the eleven-type editor in `:feature:accounts`: a first-run flow
 *         asking about gold, crypto and receivables would be asking a question the user has no
 *         reason to answer yet. The common cases are here; everything else is one screen away.
 * Result: the composition. Input: [uiState], [onEvent]. Output: the rendered step.
 * Changelog: 2026-07-28 — Created for issue 2.5.
 *            2026-12-24 — A card is asked what is owed, not for a negative balance.
 *            2026-12-25 — Moved to its own file; problems sit on their field; the balance has a day.
 *            2026-12-27 — The name's keyboard capitalises, and its action key goes to the balance.
 */
@Composable
internal fun AccountStep(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) {
    CfoScreenHeader(title = stringResource(R.string.onboarding_account_title))
    Text(text = stringResource(R.string.onboarding_account_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
    AccountStepFrame(uiState, AccountStepProblem.NAME_MISSING) { error ->
        OutlinedTextField(
            value = uiState.accountName,
            onValueChange = { onEvent(OnboardingEvent.AccountNameChanged(it)) },
            label = { Text(stringResource(R.string.onboarding_account_name_label)) },
            isError = error != null,
            supportingText = fieldError(error),
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    ChoiceGroup {
        ONBOARDING_ACCOUNT_TYPES.forEach { type ->
            ChoiceRow(
                label = stringResource(onboardingAccountTypeLabel(type)),
                selected = uiState.accountType == type,
            ) { onEvent(OnboardingEvent.AccountTypeChanged(type)) }
        }
    }
    AccountBalance(uiState = uiState, onEvent = onEvent)
}

/**
 * The first account's balance, what the amount means, and the day it is from.
 * Why:    a balance read off last week's statement is not today's, so the day can be changed
 *         (ADR-0092). It is asked only once there is a balance, to keep the step short.
 * Result: the fields. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-12-25 — Split from [AccountStep]; the date added.
 *            2026-12-27 — The help text is muted, as on the other steps.
 */
@Composable
private fun AccountBalance(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) {
    val isOwed = uiState.accountType.isLiability
    AccountStepFrame(uiState, AccountStepProblem.BALANCE_UNREADABLE) { error ->
        CfoAmountField(
            value = uiState.accountOpeningBalanceText,
            label =
                stringResource(
                    if (isOwed) R.string.onboarding_account_owed_label else R.string.onboarding_account_balance_label,
                ),
            onValueChange = { onEvent(OnboardingEvent.AccountOpeningBalanceChanged(it)) },
            error = error,
        )
    }
    Text(
        text =
            stringResource(
                if (isOwed) R.string.onboarding_account_owed_help else R.string.onboarding_account_balance_help,
            ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (uiState.accountOpeningBalanceText.isNotBlank()) {
        CfoDateField(
            isoDate = uiState.accountBalanceIsoDate,
            label = stringResource(R.string.onboarding_account_balance_date),
            latestIsoDate = uiState.todayIsoDate,
        ) { onEvent(OnboardingEvent.AccountBalanceDateChanged(it)) }
    }
}

/**
 * Wraps a field with its own problem, and scrolls to it when it is the first one.
 * Why:    Finish is at the bottom and the name is at the top, so an error there could be out of sight.
 * Result: [content] gets the sentence, or `null`. Input: [uiState]; [problem]; [content].
 * Output: none. Changelog: 2026-12-25 — Created.
 */
@Composable
private fun AccountStepFrame(
    uiState: OnboardingUiState,
    problem: AccountStepProblem,
    content: @Composable (error: String?) -> Unit,
) {
    ScrollHereWhen(trigger = uiState.accountAttempts, active = uiState.accountProblems.firstOrNull() == problem) {
        content(if (problem in uiState.accountProblems) stringResource(problem.message) else null)
    }
}

/**
 * The account types worth offering during first run.
 * Why:    a subset of FR-ACC-001's eleven, deliberately. A first-run flow is not the place to ask
 *         whether someone holds SGBs — these four cover what almost everyone has on day one, and
 *         the full set lives in the accounts editor, one screen away.
 * Result: the ordered options. Changelog: 2026-07-28 — Created for issue 2.5.
 */
internal val ONBOARDING_ACCOUNT_TYPES: List<AccountType> =
    listOf(AccountType.BANK, AccountType.CASH, AccountType.CREDIT_CARD, AccountType.INVESTMENT)

/**
 * Result: the label for one of [ONBOARDING_ACCOUNT_TYPES]. Input: [type]. Output: a string resource.
 *
 * `:feature:accounts` has its own copy of this mapping and cannot share it — features never depend
 * on each other (ARC-001) — so this covers only the four offered here and falls back for the rest.
 */
@StringRes
private fun onboardingAccountTypeLabel(type: AccountType): Int =
    when (type) {
        AccountType.CASH -> R.string.onboarding_account_type_cash
        AccountType.CREDIT_CARD -> R.string.onboarding_account_type_credit_card
        AccountType.INVESTMENT -> R.string.onboarding_account_type_investment
        else -> R.string.onboarding_account_type_bank
    }
