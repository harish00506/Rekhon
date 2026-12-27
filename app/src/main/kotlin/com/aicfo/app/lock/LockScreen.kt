package com.aicfo.app.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.aicfo.app.R
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoIconTile
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoPinPad
import com.aicfo.core.designsystem.component.CfoTileButton
import com.aicfo.core.designsystem.theme.CfoDimens
import kotlinx.coroutines.delay
import kotlin.math.ceil

/**
 * The lock screen (issue 2.2; SEC-002, §23.1, ARC-004).
 *
 * Why:  the one screen in the app whose job is to show **nothing**. Everything here is either the
 *       means to unlock or an explanation of why unlocking is currently refused — there is no
 *       balance, no name, no figure of any kind, because the threat §23.1 names is someone else
 *       holding the phone.
 * What: a pure function of [AppLockUiState] that sends [AppLockEvent]s up.
 * Result: the gate a user actually taps through.
 * Changelog: 2026-07-26 — Created for issue 2.2.
 *            2026-12-04 — The error sits in a fixed-height line; the keypad no longer moves.
 *
 * Scrollable, because at a 200% font the title, body, field, two buttons and an error message do
 * not fit a small screen — and a lock screen whose Unlock button is below the fold is a lock the
 * user cannot open.
 *
 * Input:  [uiState]; [onEvent] — events up (ARC-004); [onBiometricRequested] — asks the host
 *         activity to show `BiometricPrompt`, which only a `FragmentActivity` can do; [modifier].
 * Output: the rendered lock screen.
 */
@Composable
fun LockScreen(
    uiState: AppLockUiState,
    onEvent: (AppLockEvent) -> Unit,
    onBiometricRequested: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LockoutCountdown(uiState.lockoutRemainingMillis, onEvent)

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd, Alignment.CenterVertically),
        // Rekhon redesign: centred, as the design draws the lock screen.
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LockHeader(uiState.isAllLocal)

        // Always composed, two lines tall, empty when there is no error: the keypad must not move.
        // A card that appeared on a wrong PIN and vanished on the next digit shifted every key
        // mid-entry, so the following taps landed on the wrong digits (onboarding walk 2026-12-04).
        ErrorLine(uiState.errorCode)

        // Rekhon redesign (ADR-0083): the design's dots and keypad instead of a text field — the
        // digits are never on screen, and no system keyboard (which could be a logging one) opens.
        // Disabled during a lockout, so the timeout is legible as a pad that will not take input.
        LockPinPad(uiState, onEvent, onBiometricRequested)

        LockoutOrAttempts(uiState)

        CfoButton(
            text = stringResource(R.string.lock_unlock),
            onClick = { onEvent(AppLockEvent.PinSubmitted) },
            enabled = uiState.canSubmitPin,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Re-enables entry the moment a lockout expires.
 * Why:    the countdown has to end by itself. Without this the user sits on "try again in 0
 *         seconds" until they background the app and come back, which reads as a frozen app rather
 *         than an expired timeout.
 * Result: sends [AppLockEvent.LockoutElapsed] once the remaining time has passed.
 * Input:  [remainingMillis] — `null` when not locked out; [onEvent]. Output: none (an effect).
 * Changelog: 2026-07-26 — Created for issue 2.2.
 */
@Composable
private fun LockoutCountdown(
    remainingMillis: Long?,
    onEvent: (AppLockEvent) -> Unit,
) {
    LaunchedEffect(remainingMillis) {
        if (remainingMillis != null) {
            delay(remainingMillis)
            onEvent(AppLockEvent.LockoutElapsed)
        }
    }
}

/**
 * Says either how long the lockout has left or how many tries remain.
 * Why:    P-02's spirit on a security screen — the user is told what the rule is and where they
 *         stand in it, rather than being surprised by a lockout. Both use ICU plurals so "1
 *         attempt" never reads as "1 attempts" (§21.6).
 * Result: one line of guidance, or an empty line while the count is still full.
 * Input:  [uiState]. Output: the composition.
 * Changelog: 2026-07-26 — Created for issue 2.2.
 *            2026-12-04 — Always one line, so the keypad above it never moves.
 *            2026-12-27 — Announced, and centred when it wraps: a lockout was silent to TalkBack.
 */
@Composable
private fun LockoutOrAttempts(uiState: AppLockUiState) {
    val remaining = uiState.lockoutRemainingMillis
    when {
        remaining != null -> {
            // Rounded up: "0 seconds" while still locked would be a lie the user can see.
            val seconds = ceil(remaining / MILLIS_PER_SECOND).toInt()
            Text(
                text = pluralStringResource(R.plurals.lock_locked_out, seconds, seconds),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }

        // Only once they have actually got one wrong — warning an untouched screen that it has
        // five tries left just makes the app feel hostile on launch. An empty line rather than
        // nothing, so the first wrong PIN does not shift the centred keypad (2026-12-04).
        else -> {
            val text =
                if (uiState.attemptsRemaining < FULL_ATTEMPTS) {
                    pluralStringResource(
                        R.plurals.lock_attempts_remaining,
                        uiState.attemptsRemaining,
                        uiState.attemptsRemaining,
                    )
                } else {
                    ""
                }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/**
 * Shows why the last attempt was refused, in a slot that never changes height.
 * Why:    the wording lives in `strings.xml` and is chosen by code, never passed in as text — the
 *         ViewModel deals only in codes so no message can carry a detail that helps an attacker.
 *         The slot is always there and reserves two lines, so the keypad below it stays put when
 *         an error appears and when typing clears it (the ViewModel clears the code on input).
 * Result: the error in the error colour, or a blank two-line slot.
 * Input:  [code] — an [AppLockUiState] error code, or `null`. Output: the composition.
 * Changelog: 2026-07-26 — Created for issue 2.2 as a dismissible card.
 *            2026-12-04 — A fixed-height line with no Dismiss button: the card shifted the
 *            keypad mid-entry.
 */
@Composable
private fun ErrorLine(code: String?) {
    val message =
        when (code) {
            null -> ""
            AppLockUiState.BIOMETRIC_FAILED -> stringResource(R.string.lock_error_biometric)
            // Everything else — a wrong PIN, an unreadable credential, a storage fault — reads as
            // "that PIN is not right". Distinguishing them on screen would tell whoever is holding
            // the phone which factor to work on.
            else -> stringResource(R.string.lock_error_wrong_pin)
        }
    Text(
        text = message,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        minLines = ERROR_LINES,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Lines reserved for the error, so its arrival and departure move nothing. */
private const val ERROR_LINES = 2

/** The lockout countdown is in millis; the message is in seconds. */
private const val MILLIS_PER_SECOND = 1_000.0

/** No warning is shown while the user still has every attempt (see [LockoutOrAttempts]). */
private const val FULL_ATTEMPTS = 5

/**
 * The lock screen's header (Rekhon redesign; ADR-0083).
 * Why:    the design's lock header — a tile, a small caps line saying where the data is, then the
 *         title. The tile takes the accent fill, so the user's colour greets them at the door; its
 *         glyph takes the on-accent colour, proved readable. Split out of [LockScreen] for the
 *         40-line limit.
 * Result: the header. Input: [isAllLocal] — whether the on-device line is true. Output: the composition.
 * Changelog: 2026-11-25 — Created.
 *            2026-12-03 — UI audit: the on-device line moved under the body, in sentence case.
 *            2026-12-24 — The line is blank, not gone, when a cloud feature is on: the keypad below
 *            must not move while the consents are read.
 *            2026-12-27 — The title is a heading; the lines under it stay centred when they wrap.
 */
@Composable
private fun LockHeader(isAllLocal: Boolean) {
    CfoIconTile(
        icon = CfoIcons.Lock,
        container = MaterialTheme.colorScheme.primaryContainer,
        content = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    Text(
        text = stringResource(R.string.lock_title),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        text = stringResource(R.string.lock_body),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    // Under the heading in sentence case, not an uppercase line above it that repeated "Locked"
    // (UI audit 2026-12-03).
    Text(
        text = if (isAllLocal) stringResource(R.string.lock_all_local) else "",
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * The lock screen's dots and keypad, with the fingerprint key when biometrics are on.
 * Why:    split out of [LockScreen] for the 40-line limit. The PIN still lives only in the
 *         ViewModel's state; each key sends `PinChanged` with the whole new entry.
 * Result: the pad. Input: [uiState], [onEvent], [onBiometricRequested]. Output: the composition.
 * Changelog: 2026-11-25 — Created.
 */
@Composable
private fun LockPinPad(
    uiState: AppLockUiState,
    onEvent: (AppLockEvent) -> Unit,
    onBiometricRequested: () -> Unit,
) {
    val entry = uiState.pinEntry
    CfoPinPad(
        entered = entry.length,
        length = entry.length.coerceIn(AppLockUiState.MIN_PIN_LENGTH, MAX_PIN_DOTS),
        onDigit = { digit -> onEvent(AppLockEvent.PinChanged(entry + digit)) },
        onDelete = { onEvent(AppLockEvent.PinChanged(entry.dropLast(1))) },
        enabled = !uiState.isLockedOut && !uiState.isVerifying,
        extraKey =
            if (uiState.canUseBiometric) {
                {
                    CfoTileButton(
                        icon = CfoIcons.Fingerprint,
                        label = stringResource(R.string.lock_use_biometric),
                        onClick = onBiometricRequested,
                    )
                }
            } else {
                null
            },
    )
}

/** The most dots the pad shows; a longer PIN keeps working, the row just stops growing. */
private const val MAX_PIN_DOTS = 8
