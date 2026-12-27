package com.aicfo.feature.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import com.aicfo.core.designsystem.component.AmountGrouping
import com.aicfo.core.designsystem.component.CfoChipLabel
import com.aicfo.core.designsystem.component.CfoIconTile
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.LocalCurrency
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoHeroAmountTextStyle
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Account
import com.aicfo.core.model.AppCurrency

/*
 * The add screen's input pieces, in the shape familiar finance apps use (FR-TXN-002; 2026-12-11).
 *
 * Why:  the user asked for an add screen that "feels like other apps". Those apps share one layout:
 *       the type as tabs on top, one large borderless amount in the middle, categories as a grid of
 *       round tiles, and the rest as rows in one card. Split out of AddTransactionScreen.kt so that
 *       file stays the screen's skeleton and under the 500-line limit.
 * Changelog: 2026-12-11 — Created: amount hero, category grid, account chips, detail row.
 *            2026-12-11 — The category grid moved to AddTransactionCategoryPicker.kt (detekt).
 */

/**
 * The amount, as the screen's one large figure, focused on entry.
 * Why:    **the autofocus is load-bearing for FR-TXN-002** — without it the first tap goes on the
 *         field and the three-tap budget is spent before anything is chosen. Borderless and centred
 *         with the rupee sign beside the digits, like every payment app, instead of an outlined box
 *         with the sign pinned to its far edge. Tinted by direction so expense and income read
 *         apart at a glance; the tabs above still say it in words, so colour never carries the
 *         meaning alone (P-02). The "Amount" caption stays inside the field's decoration, so a
 *         screen reader and the tests still find the field by that name.
 * Result: the composition. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-08-02 — Created for issue 3.1 (as AmountField).
 *            2026-12-11 — Borderless, centred hero tinted by direction.
 */
@Composable
internal fun AmountHero(
    uiState: AddTransactionUiState,
    onEvent: (AddTransactionEvent) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    val tint = amountTint(uiState.direction)
    val currency = LocalCurrency.current
    val sign = currency.symbol.toString()
    BasicTextField(
        value = uiState.amountText,
        onValueChange = { onEvent(AddTransactionEvent.AmountChanged(it)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        textStyle = CfoHeroAmountTextStyle.copy(color = tint, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(tint),
        // The sign is drawn, not typed: it centres with the digits as one figure and can never be
        // deleted or parsed as part of the amount.
        visualTransformation = AmountPrefix(currency),
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        decorationBox = { inner -> AmountDecoration(uiState.amountText.isEmpty(), sign, inner) },
    )
}

/**
 * The caption above, and the placeholder behind the field while it is empty.
 * Result: the decoration. Input: [empty] — show the placeholder; [sign] — the currency sign; [inner] — the
 * field. Output: none. Changelog: 2026-12-11 — Created.
 */
@Composable
private fun AmountDecoration(
    empty: Boolean,
    sign: String,
    inner: @Composable () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(vertical = CfoDimens.spaceMd),
    ) {
        Text(
            text = stringResource(R.string.add_txn_amount),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
            if (empty) {
                Text(
                    text = sign + stringResource(R.string.add_txn_amount_hint),
                    style = CfoHeroAmountTextStyle,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
            inner()
        }
    }
}

/**
 * Draws the currency sign and its commas into a typed amount, and nothing while the field is empty (the
 * placeholder carries the sign then).
 * Why:    a `prefix` slot pins the sign to the field's edge while the digits centre; drawing it as
 *         part of the text keeps "₹1,250" one centred figure, the way payment apps show it.
 * Result: the displayed text with cursor offsets shifted by the sign's length.
 * Input:  [currency] — the profile's. Output: a [VisualTransformation].
 * Changelog: 2026-12-11 — Created.
 *            2026-12-25 — Commas, like every other amount box (screen scan).
 *            2026-12-26 — Was `RupeePrefix`; takes the currency (ADR-0093).
 */
internal class AmountPrefix(
    private val currency: AppCurrency,
) : VisualTransformation {
    /**
     * Result: the grouped text with the sign in front, or unchanged when empty.
     * Input: [text] — what was typed. Output: the [TransformedText].
     */
    override fun filter(text: AnnotatedString): TransformedText {
        if (text.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        val grouped = AmountGrouping(currency).filter(text)
        val sign = currency.symbol.toString()
        val shift = sign.length
        val mapping =
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int =
                    grouped.offsetMapping.originalToTransformed(offset) + shift

                override fun transformedToOriginal(offset: Int): Int =
                    grouped.offsetMapping.transformedToOriginal((offset - shift).coerceAtLeast(0))
            }
        return TransformedText(AnnotatedString(sign) + grouped.text, mapping)
    }
}

/**
 * Why:    an ordinary expense is not a problem, so it is not red (design comparison 2026-12-25).
 * Result: green for income, ink for the rest (theme roles, never a literal).
 * Input: [direction]. Output: the colour. Changelog: 2026-12-25 — Expense is ink, was red.
 */
@Composable
private fun amountTint(direction: TransactionDirection): Color =
    when (direction) {
        TransactionDirection.INCOME -> CfoTheme.extendedColors.positive
        TransactionDirection.EXPENSE, TransactionDirection.TRANSFER -> MaterialTheme.colorScheme.onSurface
    }

/**
 * Which account the money moved in, as chips inside the details card.
 * Why:    **hidden entirely with one account** — the ViewModel has preselected it, and a picker with
 *         one option costs a tap of FR-TXN-002's budget. **A transfer always shows it**, labelled
 *         "From", because the source is half of what a transfer asks (issue 3.2). Chips rather than
 *         a radio list: one line instead of one row per account, as payment apps do it.
 * Result: the row, or nothing. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-08-02 — Created for issue 3.1.
 *            2026-12-11 — Radio list became chips in a detail row.
 */
@Composable
internal fun AccountPicker(
    uiState: AddTransactionUiState,
    onEvent: (AddTransactionEvent) -> Unit,
) {
    if (uiState.accounts.size <= 1 && !uiState.isTransfer) return
    val label = if (uiState.isTransfer) R.string.add_txn_from_account else R.string.add_txn_account
    DetailRow(icon = CfoIcons.Bank, label = stringResource(label)) {
        AccountChips(uiState.accounts, uiState.selectedAccountId) { onEvent(AddTransactionEvent.AccountSelected(it)) }
    }
}

/**
 * Where a transfer's money goes (issue 3.2; FR-TXN-003).
 * Why:    shown **only for a transfer**; the source is left out of the options because the
 *         repository refuses a transfer to the account the money leaves. Nothing is preselected —
 *         there is no defensible guess.
 * Result: the row, or nothing. Input: [uiState]; [onEvent]. Output: none.
 * Changelog: 2026-08-02 — Created for issue 3.2.
 *            2026-12-11 — Radio list became chips in a detail row.
 */
@Composable
internal fun DestinationPicker(
    uiState: AddTransactionUiState,
    onEvent: (AddTransactionEvent) -> Unit,
) {
    if (!uiState.isTransfer) return
    DetailRow(icon = CfoIcons.Money, label = stringResource(R.string.add_txn_to_account)) {
        AccountChips(uiState.destinationChoices, uiState.toAccountId) {
            onEvent(AddTransactionEvent.DestinationSelected(it))
        }
    }
}

/**
 * One chip per account, the chosen one ticked.
 * Result: a wrapping row of chips. Input: [accounts]; [selectedId]; [onSelect] — with the id.
 * Output: none. Changelog: 2026-12-11 — Created.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountChips(
    accounts: List<Account>,
    selectedId: String?,
    onSelect: (String) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        accounts.forEach { account ->
            val selected = account.id == selectedId
            FilterChip(
                selected = selected,
                onClick = { onSelect(account.id) },
                label = { CfoChipLabel(account.name) },
                leadingIcon =
                    if (selected) {
                        { Icon(CfoIcons.Check, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) }
                    } else {
                        null
                    },
            )
        }
    }
}

/**
 * One row of the details card: an icon tile, a small label, and the control under the label.
 * Why:    the "list of rows in one card" pattern of settings and payment screens — account, date
 *         and notes read as one group instead of three separately bordered boxes.
 * Result: the row. Input: [icon]; [label]; [content]. Output: none.
 * Changelog: 2026-12-11 — Created.
 */
@Composable
internal fun DetailRow(
    icon: ImageVector,
    label: String,
    content: @Composable () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
        modifier = Modifier.fillMaxWidth().padding(vertical = CfoDimens.spaceXs),
    ) {
        CfoIconTile(icon = icon)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            content()
        }
    }
}
