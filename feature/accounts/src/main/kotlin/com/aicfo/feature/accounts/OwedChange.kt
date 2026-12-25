package com.aicfo.feature.accounts

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.model.Money

/**
 * What a corrected debt was and is: "You owed ₹18,240.00 and now owe ₹18,000.00: ₹240.00 less."
 *
 * Why:    a debt is stored below zero but typed as what is owed, so "+₹240.00" beside a lower figure
 *         looked like a mistake (UX review 2026-12-25). Shared by the form and the "Correct balance"
 *         panel, so the two cannot word it differently.
 * Result: one sentence with no sign to work out; nothing when the debt did not change.
 * Input:  [before] — what was owed; [less] — how much less is owed now, below zero when more is.
 *         Output: none.
 * Changelog: 2026-12-25 — Created.
 */
@Composable
internal fun OwedChange(
    before: Money,
    less: Money,
) {
    if (less == Money.ZERO) return
    val now = maskedAmount(before - less)
    val size = maskedAmount(if (less < Money.ZERO) Money.ZERO - less else less)
    val sentence = if (less > Money.ZERO) R.string.accounts_owed_less else R.string.accounts_owed_more
    Text(
        text = stringResource(sentence, maskedAmount(before), now, size),
        style = MaterialTheme.typography.bodyMedium,
    )
}
