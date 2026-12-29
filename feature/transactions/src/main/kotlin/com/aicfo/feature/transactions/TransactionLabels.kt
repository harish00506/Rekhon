package com.aicfo.feature.transactions

import androidx.annotation.StringRes
import com.aicfo.core.common.AppError
import com.aicfo.core.model.DateFormatter
import com.aicfo.core.model.TransactionSource
import com.aicfo.core.model.TransactionType
import com.aicfo.domain.engines.recurring.Cadence
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Maps codes and stored dates to what this feature shows (issue 3.1; §21.6).
 *
 * Why:  `AppError` carries a **code**, never a message, so that the wording lives where it can be
 *       reviewed and translated — the same argument `AccountLabels` makes. And a booked day is
 *       stored as an ISO string (TIM-002), which is exactly right for sorting and grouping and
 *       exactly wrong to show a user.
 * What: one exhaustive-ish `when` over error codes, a date formatter, and the source vocabulary.
 * Result: nothing in a composable turns a code, a raw date or an enum into English.
 * Changelog: 2026-08-02 — Created for issue 3.1.
 *            2026-08-03 — Issue 3.5: [sourceLabel] and [sourceName], so FR-TXN-009's provenance is
 *            worded in one reviewable place rather than at each call site.
 */
internal object TransactionLabels {
    /**
     * The message for an error code.
     * Why:    an unrecognised code falls back to the generic message rather than rendering the code
     *         itself at the user — a screen that shows `storage_4` has told them nothing and leaked
     *         an internal name.
     * Result: the string resource for [code].
     * Input:  [code] — an `AppError.code`, or `null`. Output: a string resource id.
     */
    @StringRes
    fun errorMessage(code: String?): Int =
        when (code) {
            AppError.Validation("").code -> R.string.add_txn_error_validation
            AppError.NotFound.code -> R.string.add_txn_error_not_found
            AppError.Storage("").code -> R.string.add_txn_error_storage
            else -> R.string.add_txn_error_unknown
        }

    /**
     * Renders a booked day for a list header.
     *
     * Why:    `bookedOn` is ISO `yyyy-MM-dd` because that sorts lexicographically in date order
     *         (TIM-002); showing it raw would put "2026-08-02" in front of a user. `FormatStyle.
     *         MEDIUM` follows the device locale, so an Indian user sees "2 Aug 2026" without this
     *         module hardcoding a pattern.
     *
     *         **Reads no clock.** It formats a date it was given rather than comparing it to today,
     *         which is why there is no "Today"/"Yesterday" wording here — that needs the profile
     *         zone's current date, and the only sanctioned source of that is the injected `Clock`
     *         (TIM-001), which a label object has no business holding.
     * Result: the localised date, or the input unchanged when it is not a date this build can parse
     *         — a header showing the raw value is better than a list that crashes on one bad row.
     * Input:  [isoDate] — ISO `yyyy-MM-dd`. Output: [String].
     */
    fun dayHeader(isoDate: String): String = DateFormatter.day(isoDate)

    /**
     * Renders a time of day (FR-TXN-001's "date-time").
     *
     * Why:    the same argument [dayHeader] makes about dates: `FormatStyle.SHORT` follows the
     *         device locale, so a user who has their phone on 24-hour time sees "14:30" and one who
     *         does not sees "2:30 PM" — without this module hardcoding either pattern (§21.6).
     *
     *         **Reads no clock**, like everything else here: it formats a value it was handed.
     * Result: the localised time. Input: [time]. Output: [String].
     * Changelog: 2026-08-03 — Created for FR-TXN-001's "date-time".
     */
    fun timeOfDay(time: LocalTime): String = time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

    /**
     * How a transaction's provenance reads to a user (issue 3.5; FR-TXN-009, P-02).
     *
     * Why:    P-02 requires every output to show what produced it, and the row this exists for is
     *         the **reconciliation adjustment**: its `note` is deliberately null, so before this it
     *         rendered as an anonymous "Uncategorised −₹500" with nothing saying the *app* posted it
     *         to close a gap against a statement. On that row the source is the only explanation
     *         there is.
     *
     *         **The wording describes provenance, not mechanism.** "From a receipt", not "OCR";
     *         "Balance adjustment", not "reconciliation". A user does not care which subsystem wrote
     *         a row, only how it came to be there.
     *
     *         **Exhaustive `when`, no `else`** — a source added later cannot ship without someone
     *         deciding how it reads, which is the same guard the sealed row kinds give the list.
     * Result: a string resource id, or **`null` for [TransactionSource.MANUAL]**. Null is not a
     *         missing label: it is the deliberate absence of one. Manual is the default and the
     *         overwhelming majority, and tagging every hand-typed row "Manual" would bury the few
     *         labels that carry information. The detail sheet spells it out anyway, because there a
     *         blank field would read as missing data rather than as the default.
     * Input:  [source] — the transaction's provenance. Output: `@StringRes Int?`.
     * Changelog: 2026-08-03 — Created for issue 3.5 (FR-TXN-009).
     */
    @StringRes
    fun sourceLabel(source: TransactionSource): Int? =
        when (source) {
            TransactionSource.MANUAL -> null
            TransactionSource.OCR -> R.string.transactions_source_ocr
            TransactionSource.SMS -> R.string.transactions_source_sms
            TransactionSource.IMPORT -> R.string.transactions_source_import
            TransactionSource.RECURRING_AUTO -> R.string.transactions_source_recurring
            TransactionSource.RECONCILIATION -> R.string.transactions_source_reconciliation
            TransactionSource.DEMO -> R.string.transactions_source_demo
            TransactionSource.ACCOUNT_AGGREGATOR -> R.string.transactions_source_aa
        }

    /**
     * The same label, but never null — for the detail sheet and the filter chips (issue 3.5).
     *
     * Why: [sourceLabel] returns null for [TransactionSource.MANUAL] so a hand-typed *row* shows
     *      nothing. Two places need the word anyway: the detail sheet, where an empty "Source" field
     *      would read as missing data, and the filter chip, which cannot be a chip with no text.
     * Result: a string resource id, always. Input: [source]. Output: `@StringRes Int`.
     * Changelog: 2026-08-03 — Created for issue 3.5.
     */
    @StringRes
    fun sourceName(source: TransactionSource): Int = sourceLabel(source) ?: R.string.transactions_source_manual

    /**
     * The label for a transaction type, for the filter sheet's chips (issue 3.6; FR-TXN-007).
     *
     * Why: FR-TXN-007 asks the list to be filterable by type, and §20.2's stored vocabulary is not
     *      what a user thinks in — `transfer_out` and `transfer_in` are a consequence of saving a
     *      transfer, not a kind of thing anyone goes looking for. **The two legs share one label**
     *      so the `when` stays exhaustive (a new stored type is a compile error here) while the
     *      sheet offers only the three chips that mean something.
     * Result: a string resource id, always. Input: [type]. Output: `@StringRes Int`.
     * Changelog: 2026-08-04 — Created for issue 3.6 (FR-TXN-007).
     */
    @StringRes
    fun typeName(type: TransactionType): Int =
        when (type) {
            TransactionType.EXPENSE -> R.string.transactions_type_expense
            TransactionType.INCOME -> R.string.transactions_type_income
            TransactionType.ADJUSTMENT -> R.string.transactions_type_adjustment
            TransactionType.TRANSFER_OUT, TransactionType.TRANSFER_IN -> R.string.transactions_type_transfer
        }

    /**
     * The word for a detected cadence (issue 3.7; FR-TXN-006).
     *
     * Why: the engine returns a [Cadence] enum and never copy — `:domain:*` holds no user-visible
     *      strings (§21.6) and could not translate one if it did. This is the only place a cadence
     *      is named, and the `when` is exhaustive so a fourth cadence cannot ship unworded.
     *      An N-day cycle is worded by the card with its length ("Every 84 days", a plural); the
     *      word here is the fallback for a cycle whose length is unknown.
     * Result: a string resource id, always. Input: [cadence]. Output: `@StringRes Int`.
     * Changelog: 2026-08-05 — Created for issue 3.7 (FR-TXN-006).
     *            2026-12-20 — The 28-day recharge cycle; then any N-day cycle.
     *            2026-12-28 — The last working day of the month.
     */
    @StringRes
    fun cadenceName(cadence: Cadence): Int =
        when (cadence) {
            Cadence.WEEKLY -> R.string.transactions_cadence_weekly
            Cadence.MONTHLY -> R.string.transactions_cadence_monthly
            Cadence.YEARLY -> R.string.transactions_cadence_yearly
            Cadence.EVERY_N_DAYS -> R.string.transactions_cadence_fixed_cycle
            Cadence.MONTHLY_LAST_WORKING_DAY -> R.string.transactions_cadence_last_working_day
        }
}
