package com.aicfo.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.AppCurrency
import com.aicfo.core.model.MoneyFormatter

/**
 * A field for typing rupees: ₹ in front, Indian commas as you type.
 *
 * Why:    `4500000` and `450000` look alike, and a wrong zero in a balance is a wrong net worth (UX
 *         review 2026-12-24, Miller). The commas are drawn, not stored, so the text that goes up is
 *         what `MoneyFormatter.parse` reads.
 * Result: the field; [onValueChange] never receives a ₹, a comma or a space, pasted ones included.
 * Input:  [value] — plain text such as `4500000`; [label]; [onValueChange]; [modifier];
 *         [error] — shown under the field, and announced, when not `null`; [help] — a quiet line in
 *         the same place while there is no error; [wholeRupees] — for a caller that reads digits
 *         only: paise are dropped here, because `1250.50` with its dot removed is ₹1,25,050.
 * Output: none.
 * Changelog: 2026-12-24 — Created.
 *            2026-12-25 — [help] and [wholeRupees]; every rupee field in the app uses this one.
 */
@Suppress("LongParameterList") // Every one past the first three is an optional, independent rule.
@Composable
fun CfoAmountField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    help: String? = null,
    wholeRupees: Boolean = false,
) {
    if (!isLargeFont()) {
        AmountBox(value, onValueChange, modifier, label = label, error = error, help = help, wholeRupees = wholeRupees)
        return
    }
    // A long label wraps onto the box's border at a large font, so it goes above the box. TalkBack
    // still reads it from the field, so the text itself is silent.
    Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs), modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics {},
        )
        AmountBox(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.semantics { contentDescription = label },
            label = null,
            error = error,
            help = help,
            wholeRupees = wholeRupees,
        )
    }
}

/**
 * The box of a [CfoAmountField].
 * Result: the text field. Input: as [CfoAmountField]; [label] — `null` when it is drawn above.
 * Output: none. Changelog: 2026-12-25 — Split out so the label can sit above the box.
 */
@Suppress("LongParameterList") // One caller, passing its own parameters through.
@Composable
private fun AmountBox(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    label: String?,
    error: String?,
    help: String?,
    wholeRupees: Boolean,
) {
    val currency = LocalCurrency.current
    OutlinedTextField(
        value = value,
        onValueChange = { typed -> onValueChange(plainAmountText(typed, wholeRupees)) },
        label = label?.let { { Text(it) } },
        prefix = { Text(currency.symbol.toString()) },
        isError = error != null,
        supportingText = fieldError(error) ?: help?.let { { Text(it) } },
        visualTransformation = AmountGrouping(currency),
        keyboardOptions =
            KeyboardOptions(
                keyboardType = if (wholeRupees) KeyboardType.Number else KeyboardType.Decimal,
            ),
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * The line under a field that says what is wrong with it.
 * Why:    `null` rather than an empty slot, because an empty one still reserves a line. Announced,
 *         because the user did not go looking for it.
 * Result: a `supportingText` slot, or `null`. Input: [error]. Output: a composable or `null`.
 * Changelog: 2026-12-24 — Created.
 */
fun fieldError(error: String?): (@Composable () -> Unit)? =
    error?.let { { Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } }

/** Every sign a pasted amount may carry. */
private val CURRENCY_SIGNS = AppCurrency.entries.map { it.symbol }.toSet()

/**
 * Result: [typed] without a currency sign, commas or spaces, and without paise when [wholeRupees].
 * Input: [typed]; [wholeRupees]. Output: [String].
 */
internal fun plainAmountText(
    typed: String,
    wholeRupees: Boolean = false,
): String {
    val plain = typed.filterNot { it == ',' || it in CURRENCY_SIGNS || it.isWhitespace() }
    return if (wholeRupees) plain.substringBefore('.') else plain
}

/**
 * Draws a currency's commas into a typed amount: `4500000.5` shows as `45,00,000.5` in rupees and
 * `4,500,000.5` in dollars.
 * Why:    a visual change only, so the cursor and the stored text stay the user's own.
 * Result: the grouped text; anything that is not a plain number is shown as typed.
 * Input:  [currency] — whose grouping to draw. Output: a [VisualTransformation].
 * Changelog: 2026-12-24 — Created.
 *            2026-12-25 — Public, for the add screen's large amount.
 *            2026-12-26 — Was `IndianGrouping`; takes the currency (ADR-0093).
 */
data class AmountGrouping(
    private val currency: AppCurrency,
) : VisualTransformation {
    /** Result: the text with commas, and the cursor map. Input: [text] — as typed. */
    override fun filter(text: AnnotatedString): TransformedText {
        val sign = if (text.text.startsWith('-')) "-" else ""
        val whole = text.text.removePrefix("-").substringBefore('.')
        if (whole.any { it !in '0'..'9' }) return TransformedText(text, OffsetMapping.Identity)
        val shown = sign + MoneyFormatter.group(whole, currency) + text.text.drop(sign.length + whole.length)
        return TransformedText(AnnotatedString(shown), CommaOffsets(shown))
    }
}

/**
 * Maps the cursor between the typed text and the text with commas.
 * Result: a position after a comma maps to the digit that follows it.
 * Input:  [shown] — the grouped text. Changelog: 2026-12-24 — Created.
 */
private class CommaOffsets(
    private val shown: String,
) : OffsetMapping {
    /** Where each typed character is drawn, then the end of the text. */
    private val drawnAt = shown.indices.filter { shown[it] != ',' } + shown.length

    override fun originalToTransformed(offset: Int): Int = drawnAt[offset.coerceIn(drawnAt.indices)]

    override fun transformedToOriginal(offset: Int): Int = shown.take(offset).count { it != ',' }
}
