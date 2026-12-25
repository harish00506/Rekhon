package com.aicfo.feature.accounts

import com.aicfo.core.model.CreditCard
import com.aicfo.core.model.Loan
import com.aicfo.core.model.Money
import com.aicfo.core.model.MoneyFormatter
import com.aicfo.data.repository.AccountDraft

// What the account editor stores: the account draft, and its card and loan terms to and from text.
// Moved out of `AccountEditorViewModel.kt` on 2026-12-24, when that file passed 500 lines.

/**
 * Fills the card section from stored terms (issue 6.1; FR-ACC-002).
 * Why:    the same argument [toEditorState] makes for the account: an editor that opens blank and
 *         saves would silently clear the card's limit. `null` means the account has no terms yet,
 *         which leaves the section empty rather than zeroed.
 * Result: the state with the card fields filled, or unchanged.
 * Input:  the receiver; [card] — the stored terms, or `null`. Output: [AccountEditorUiState].
 * Changelog: 2026-08-17 — Created for issue 6.1.
 *            2026-09-17 — Fills the APR, in percent (card APR follow-up to 7.5).
 */
internal fun AccountEditorUiState.withCard(card: CreditCard?): AccountEditorUiState =
    if (card == null) {
        this
    } else {
        copy(
            creditLimitText = MoneyFormatter.editable(card.creditLimit),
            statementDayText = card.statementDay.toString(),
            dueDayText = card.dueDay.toString(),
            lastStatementText = card.lastStatement?.let(MoneyFormatter::editable).orEmpty(),
            minimumDueText = card.minimumDue?.let(MoneyFormatter::editable).orEmpty(),
            // Back out in percent, the unit it went in as — the loan section's round trip.
            aprText = card.aprBps?.let(::formatRatePercent).orEmpty(),
        )
    }

/**
 * Applies one card-field edit (issue 6.1).
 * Why:    the `when` is exhaustive over [CardField], so adding a term to that enum is a compile
 *         error here rather than a field that silently never updates.
 * Result: the state with that one field changed.
 * Input:  the receiver; [field]; [value] — as typed. Output: [AccountEditorUiState].
 * Changelog: 2026-08-17 — Created for issue 6.1.
 */
internal fun AccountEditorUiState.withCardField(
    field: CardField,
    value: String,
): AccountEditorUiState =
    when (field) {
        CardField.LIMIT -> copy(creditLimitText = value)
        CardField.STATEMENT_DAY -> copy(statementDayText = value)
        CardField.DUE_DAY -> copy(dueDayText = value)
        CardField.LAST_STATEMENT -> copy(lastStatementText = value)
        CardField.MINIMUM_DUE -> copy(minimumDueText = value)
        CardField.APR -> copy(aprText = value)
    }

/**
 * Parses the card section (issue 6.1; FR-ACC-002, MNY-001).
 *
 * Why:    parsed once, at save, for the reason [parsedOpeningBalance] gives — `"2,00,0"` is a real
 *         intermediate state and re-parsing on every keystroke would fight the user.
 *
 *         **Every failure returns `null` rather than a substituted value.** A limit that will not
 *         parse, a statement day of 45, a negative minimum — each would otherwise become a plausible
 *         card the app computes real advice from. `CreditCard`'s own `require`s would throw on some
 *         of them, and a throw inside a ViewModel is a crash; catching them here turns the whole
 *         section into one honest validation error.
 * Result: the card, or `null` when anything in the section is not exactly representable.
 * Input:  the receiver; [accountId] — the account these terms belong to. Output: `CreditCard?`.
 * Changelog: 2026-08-17 — Created for issue 6.1.
 *            2026-09-17 — Carries the APR in basis points. Before this, saving the editor would have
 *            cleared any stored rate, had anything been able to store one.
 */
internal fun AccountEditorUiState.toCreditCard(accountId: String): CreditCard? {
    val limit = MoneyFormatter.parse(creditLimitText) ?: return null
    val statementDay = statementDayText.trim().toIntOrNull() ?: return null
    val dueDay = dueDayText.trim().toIntOrNull() ?: return null
    // Blank is "not entered", which is a real state for both. A typed value that will not parse is
    // not — it is a mistake, and substituting null for it would silently discard what was typed.
    val lastStatement = lastStatementText.takeIf { it.isNotBlank() }?.let { MoneyFormatter.parse(it) ?: return null }
    val minimumDue = minimumDueText.takeIf { it.isNotBlank() }?.let { MoneyFormatter.parse(it) ?: return null }
    // The loan's percent-to-bps conversion (MNY-002), with the same blank-versus-mistake rule.
    val aprBps = aprText.takeIf { it.isNotBlank() }?.let { parseRateBps(it) ?: return null }

    return runCatching {
        CreditCard(
            accountId = accountId,
            creditLimit = limit,
            statementDay = statementDay,
            dueDay = dueDay,
            lastStatement = lastStatement,
            minimumDue = minimumDue,
            aprBps = aprBps,
        )
    }.getOrNull()
}

/**
 * Fills the loan section from stored terms (issue 6.2; FR-ACC-003).
 * Why:    the argument `toEditorState` makes for the account, one section down: an editor that
 *         opens blank and saves would silently clear the loan's principal. `null` means the account
 *         has no terms yet, which leaves the section empty rather than zeroed.
 *
 *         **The rate comes back out in percent**, the unit it went in as — stored as 850 bps, shown
 *         as `8.5`. The conversion is `MoneyFormatter`'s two-decimal one in both directions, so a
 *         loaded form round-trips to the same basis points it was saved from.
 * Result: the state with the loan fields filled, or unchanged.
 * Input:  the receiver; [loan] — the stored terms, or `null`. Output: [AccountEditorUiState].
 * Changelog: 2026-08-20 — Created for issue 6.2.
 */
internal fun AccountEditorUiState.withLoan(loan: Loan?): AccountEditorUiState =
    if (loan == null) {
        this
    } else {
        copy(
            principalText = MoneyFormatter.editable(loan.principal),
            annualRateText = formatRatePercent(loan.annualRateBps),
            tenureMonthsText = loan.tenureMonths.toString(),
            firstEmiDateText = loan.firstEmiIsoDate,
            emiOverrideText = loan.emiOverride?.let(MoneyFormatter::editable).orEmpty(),
        )
    }

/**
 * Applies one loan-field edit (issue 6.2).
 * Why:    the `when` is exhaustive over [LoanField], so adding a term to that enum is a compile
 *         error here rather than a field that silently never updates.
 * Result: the state with that one field changed.
 * Input:  the receiver; [field]; [value] — as typed. Output: [AccountEditorUiState].
 * Changelog: 2026-08-20 — Created for issue 6.2.
 */
internal fun AccountEditorUiState.withLoanField(
    field: LoanField,
    value: String,
): AccountEditorUiState =
    when (field) {
        LoanField.PRINCIPAL -> copy(principalText = value)
        LoanField.ANNUAL_RATE -> copy(annualRateText = value)
        LoanField.TENURE_MONTHS -> copy(tenureMonthsText = value)
        LoanField.FIRST_EMI_DATE -> copy(firstEmiDateText = value)
        LoanField.EMI_OVERRIDE -> copy(emiOverrideText = value)
    }

/**
 * Parses the loan section (issue 6.2; FR-ACC-003, MNY-001, MNY-002, TIM-002).
 *
 * Why:    parsed once, at save, for the reason `parsedOpeningBalance` gives. **Every failure
 *         returns `null`** rather than a substituted value, exactly as `toCreditCard` does: a
 *         tenure of `24x`, a principal that will not parse, a date that is not a date — each would
 *         otherwise become a plausible loan the app computes a twenty-year schedule from. `Loan`'s
 *         own `require`s would throw on some of them, and a throw inside a ViewModel is a crash, so
 *         the construction is wrapped and the whole section becomes one honest validation error.
 * Result: the loan, or `null` when anything in the section is not exactly representable.
 * Input:  the receiver; [accountId] — the account these terms belong to. Output: `Loan?`.
 * Changelog: 2026-08-20 — Created for issue 6.2.
 */
internal fun AccountEditorUiState.toLoan(accountId: String): Loan? {
    val principal = MoneyFormatter.parse(principalText) ?: return null
    val annualRateBps = parseRateBps(annualRateText) ?: return null
    val tenureMonths = tenureMonthsText.trim().toIntOrNull() ?: return null
    val firstEmi = firstEmiDateText.trim()
    // Blank is "derive it", which is the whole point of the field being optional. A typed value
    // that will not parse is not — it is a mistake, and substituting null would silently discard it.
    val emiOverride = emiOverrideText.takeIf { it.isNotBlank() }?.let { MoneyFormatter.parse(it) ?: return null }

    return runCatching {
        Loan(
            accountId = accountId,
            principal = principal,
            annualRateBps = annualRateBps,
            tenureMonths = tenureMonths,
            firstEmiIsoDate = firstEmi,
            emiOverride = emiOverride,
        )
    }.getOrNull()
}

/**
 * Reads a rate the user typed in percent as integer basis points (issue 6.2; MNY-002).
 *
 * Why:    the user thinks in `8.5`, the engine is defined in `850`, and the conversion must not go
 *         anywhere near a `Double` — `"8.5".toDouble() * 100` is the same class of bug MNY-001
 *         bans for money, and `CfoMoneyAsFloatingPoint` would fail the build for it.
 *
 *         **ponytail:** `MoneyFormatter.parse` already does exactly this arithmetic on text and
 *         `BigInteger` — two decimal places scaled by 100, refusing anything more precise. 1% is
 *         100 bps in precisely the way ₹1 is 100 paise, so the minor units it returns *are* the
 *         basis points. That is a real correspondence between the two units rather than a
 *         coincidence being exploited, but it is worth naming here so nobody later reads
 *         `.minor` on a rate as a mistake and "fixes" it.
 * Result: the rate in basis points, or `null` for text that is not an exact 2-decimal percentage
 *         (`"8.555"` is refused rather than rounded — a rate the app cannot hold is not a rate).
 * Input:  [text] — as typed, e.g. `8.5`, `10`, `0`. Output: `Int?`.
 * Changelog: 2026-08-20 — Created for issue 6.2.
 */
internal fun parseRateBps(text: String): Int? {
    val bps = MoneyFormatter.parse(text)?.minor ?: return null
    // A rate is never negative and a loan at 10 000% is a typo, not a loan. Bounded to Int because
    // that is what MNY-002 stores; an unbounded Long would overflow the model's own `require`.
    return if (bps in 0L..MAX_RATE_BPS) bps.toInt() else null
}

/**
 * Shows a stored rate back in percent (issue 6.2; MNY-002).
 * Why:    the inverse of [parseRateBps], and the same correspondence: formatting basis points as
 *         if they were paise gives the percentage with its two decimals, so `850` reads `8.50`.
 *         The rupee sign and the grouping commas `MoneyFormatter.format` adds are stripped — a rate
 *         is not an amount, and `₹8.50` in a field labelled "Interest rate" would be nonsense.
 * Result: the rate as a plain decimal string.
 * Input:  [bps] — the stored rate. Output: [String].
 * Changelog: 2026-08-20 — Created for issue 6.2.
 */
internal fun formatRatePercent(bps: Int): String =
    MoneyFormatter.format(Money(bps.toLong())).filterNot { it == '₹' || it == ',' }

/** 1 000 000 bps = 10 000%. Above this the user has typed a principal into the rate field. */
private const val MAX_RATE_BPS = 1_000_000L

/**
 * What the form asks the repository to store.
 * Result: the draft. Input: the receiver; [balance] — the parsed amount. Output: [AccountDraft].
 * Changelog: 2026-12-24 — Extracted from the ViewModel's `save`.
 */
internal fun AccountEditorUiState.toDraft(balance: Money): AccountDraft =
    AccountDraft(
        name = name,
        type = type,
        openingBalance = changedBalance(balance),
        currencyCode = AccountEditorViewModel.DEFAULT_CURRENCY_CODE,
        institution = institution,
        includeInNetWorth = includeInNetWorth,
        statedOnIsoDate = balanceDateText.takeIf { showsBalanceDate },
    )
