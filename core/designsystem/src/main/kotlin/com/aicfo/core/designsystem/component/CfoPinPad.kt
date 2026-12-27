package com.aicfo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aicfo.core.designsystem.R
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The lock screen's PIN dots and number pad (Rekhon design; SEC-002).
 *
 * Why:  the design asks for the PIN with dots and a keypad, not a text field: the digits are never
 *       on screen even masked, and nothing invites the system keyboard (which a third-party
 *       keyboard could log). The PIN itself still lives only in the caller's state.
 * What: a row of [length] dots, then a 3×4 pad: 1–9, an optional extra key, 0, delete.
 * Result: each tap calls [onDigit] or [onDelete]; the caller decides when the PIN is complete.
 * Changelog: 2026-11-25 — Created.
 *
 * Input:  [entered] — digits typed so far (only its length is read); [length] — the dot count;
 *         [onDigit]; [onDelete]; [modifier]; [enabled] — false during a lockout;
 *         [extraKey] — bottom-left slot, e.g. the fingerprint button.
 * Output: the pad.
 */
@Suppress(
    "LongParameterList",
) // A Compose component: the parameters after the required ones are optional, defaulted slots.
@Composable
fun CfoPinPad(
    entered: Int,
    length: Int,
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    extraKey: (@Composable () -> Unit)? = null,
) {
    val announced = enteredAnnouncement(entered, length)
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
            // Announced as it changes: the count only, never a digit.
            modifier =
                Modifier.semantics {
                    contentDescription = announced
                    liveRegion = LiveRegionMode.Polite
                },
        ) {
            repeat(length) { i ->
                val filled = i < entered
                Box(
                    modifier =
                        Modifier
                            .size(DOT)
                            .background(dotColor(filled), CircleShape),
                )
            }
        }
        listOf("123", "456", "789").forEach { row ->
            KeyRow { row.forEach { d -> DigitKey(d, enabled, onDigit) } }
        }
        KeyRow {
            Box(modifier = Modifier.size(KEY), contentAlignment = Alignment.Center) { extraKey?.invoke() }
            DigitKey('0', enabled, onDigit)
            Box(modifier = Modifier.size(KEY), contentAlignment = Alignment.Center) {
                TextButton(onClick = onDelete, enabled = enabled && entered > 0) {
                    Icon(CfoIcons.Backspace, contentDescription = stringResource(R.string.cfo_pin_delete))
                }
            }
        }
    }
}

/** Input: [filled]. Output: the readable accent for an entered digit, a hairline grey otherwise. */
@Composable
private fun dotColor(filled: Boolean) =
    if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

/** One row of three keys. Input: [content]. Output: the row. */
@Composable
private fun KeyRow(content: @Composable () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().height(KEY), horizontalArrangement = Arrangement.SpaceEvenly) { content() }
}

/**
 * One digit key, greyed while it takes no input.
 * Why:    a locked-out pad that looks live reads as a broken phone (screen review 2026-12-24).
 * Input: [digit], [enabled], [onDigit]. Output: the key.
 */
@Composable
private fun DigitKey(
    digit: Char,
    enabled: Boolean,
    onDigit: (Char) -> Unit,
) {
    TextButton(onClick = { onDigit(digit) }, enabled = enabled, modifier = Modifier.size(KEY)) {
        Text(
            text = digit.toString(),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else DISABLED_ALPHA),
        )
    }
}

/** The design's 64px keys — above the 48dp floor with room to spare. */
private val KEY = 64.dp

/** Material's disabled-content opacity. */
private const val DISABLED_ALPHA = 0.38f

/** The PIN dots. */
private val DOT = 12.dp

/**
 * What TalkBack says about the PIN so far — "2 of 4 digits entered" (ADR-0085).
 * Why:    a plural, so a single digit reads correctly in every language; split out of [CfoPinPad]
 *         for detekt's forty-line ceiling when the string became a plural.
 * Result: the sentence. Input: [entered] — digits typed, capped at [length]; [length].
 * Output: the localised text.
 * Changelog: 2026-12-03 — Created when `cfo_pin_entered` became a plural.
 */
@Composable
private fun enteredAnnouncement(
    entered: Int,
    length: Int,
): String {
    val shown = entered.coerceAtMost(length)
    return pluralStringResource(R.plurals.cfo_pin_entered, shown, shown, length)
}
