package com.aicfo.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.component.CfoAmountField
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.component.CfoPinField
import com.aicfo.core.designsystem.component.CfoScreenHeader
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme

/*
 * The four faces of the onboarding flow (issue 2.1; FR-ONB-001/002/003).
 *
 * Why:  split out of OnboardingScreen.kt, which had grown past detekt's per-file function limit.
 *       The chrome — the step counter, the error banner, the Back/Next/Finish row — belongs with
 *       the screen; the steps themselves are what changes as issues 2.2 and 2.5 add theirs, so they
 *       are easier to find and to review here.
 * What: one composable per step, plus the two small controls they share.
 * Result: adding a step is a new function in this file and a new enum constant, nothing else.
 * Changelog: 2026-07-25 — Split from OnboardingScreen.kt for issue 2.1.
 */

/**
 * Step 1 — welcome, the privacy pledge, and the way into the demo (FR-ONB-001, FR-ONB-004).
 * Why:    the pledge is shown before anything is asked for, because P-01 is the product's premise
 *         and a promise made after the questions is not a promise.
 *
 *         The demo entry sits **here, on the first step**, for the same reason: FR-ONB-004 says the
 *         sample data must be available *without creating a profile*, and an escape hatch placed
 *         after the questions is one the user has already answered their way past. It is a secondary
 *         button because setting the app up for real is still the main path.
 * Result: the composition. Input: [uiState], [onEvent]. Output: the rendered step.
 * Changelog: 2026-07-25 — Created for issue 2.1.
 *            2026-07-28 — Issue 2.4: the demo entry point.
 *            2026-12-27 — The two card titles are headings, for TalkBack.
 */
@Composable
internal fun WelcomeStep(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) {
    // Rekhon redesign (ADR-0083): the design's welcome — brand mark, centred title and promise,
    // three plain facts — before the pledge in full and the way into the demo.
    WelcomeHero()
    CfoCard {
        Text(
            text = stringResource(R.string.onboarding_welcome_pledge_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(text = stringResource(R.string.onboarding_welcome_pledge))
    }
    CfoCard {
        Text(
            text = stringResource(R.string.onboarding_demo_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        // Says what the demo is *and* that leaving it erases everything, because the question a
        // privacy-first user asks before tapping is "what does this leave behind?" (P-02).
        Text(text = stringResource(R.string.onboarding_demo_body))
        CfoSecondaryButton(
            text = stringResource(R.string.onboarding_demo_action),
            onClick = { onEvent(OnboardingEvent.StartDemo) },
            enabled = !uiState.isSaving,
        )
    }
}

/**
 * Step 2 — the SMS-parsing opt-in (FR-ONB-003, P-01).
 * Why:    FR-ONB-003 requires this to be separate, skippable, and explained with what is read plus
 *         the statement that parsing is on-device only. All three sentences are therefore part of
 *         the requirement, not decoration — and the switch starts **off**, because absence is never
 *         consent.
 * Result: the composition. Input: [uiState], [onEvent]. Output: the rendered step.
 * Changelog: 2026-07-25 — Created for issue 2.1.
 */
@Composable
internal fun ConsentStep(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) {
    CfoScreenHeader(title = stringResource(R.string.onboarding_consent_title))
    Text(text = stringResource(R.string.onboarding_consent_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
    CfoCard {
        Text(text = stringResource(R.string.onboarding_consent_what_is_read))
        Text(text = stringResource(R.string.onboarding_consent_on_device))
    }
    CfoListRow(
        title = stringResource(R.string.onboarding_consent_toggle),
        // The whole row toggles, not just the switch: a label that looks tappable and is not is the
        // single most common complaint about settings rows, and it costs a user with a motor
        // impairment several attempts. One `toggleable` also means one control is announced, with
        // its label and its on/off state together, instead of an unlabelled switch beside a text.
        modifier =
            Modifier.toggleable(
                value = uiState.smsConsentGranted,
                role = Role.Switch,
                onValueChange = { onEvent(OnboardingEvent.SmsConsentChanged(it)) },
            ),
        trailing = {
            Switch(
                checked = uiState.smsConsentGranted,
                onCheckedChange = null,
                modifier = Modifier.clearAndSetSemantics {},
            )
        },
    )
    Text(
        text = stringResource(R.string.onboarding_consent_optional),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * Step 4 — the optional quick-setup seeds (FR-ONB-002).
 * Why:    issue 2.3 turns these into budgets and an emergency-fund target. They are amounts, so
 *         they are captured as text here and converted once, by `MoneyFormatter.parse` (MNY-001) —
 *         a half-typed "1." is not an amount and must not become one.
 * Result: the composition. Input: [uiState], [onEvent]. Output: the rendered step.
 * Changelog: 2026-07-25 — Created for issue 2.1.
 *            2026-07-27 — Issue 2.3: the derived plan is shown live beneath the fields.
 *            2027-01-02 — A figure that cannot be read says so under itself.
 */
@Composable
internal fun QuickSetupStep(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) {
    CfoScreenHeader(title = stringResource(R.string.onboarding_quick_setup_title))
    Text(
        text = stringResource(R.string.onboarding_quick_setup_body),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    AmountField(
        uiState = uiState,
        field = QuickSetupField.INCOME,
        value = uiState.monthlyIncomeText,
        label = stringResource(R.string.onboarding_quick_setup_income_label),
    ) { onEvent(OnboardingEvent.MonthlyIncomeChanged(it)) }
    AmountField(
        uiState = uiState,
        field = QuickSetupField.RENT,
        value = uiState.rentOrEmiText,
        label = stringResource(R.string.onboarding_quick_setup_rent_label),
    ) { onEvent(OnboardingEvent.RentOrEmiChanged(it)) }
    AmountField(
        uiState = uiState,
        field = QuickSetupField.SAVINGS,
        value = uiState.typicalSavingsText,
        label = stringResource(R.string.onboarding_quick_setup_savings_label),
    ) { onEvent(OnboardingEvent.TypicalSavingsChanged(it)) }
    uiState.quickSetupPlan?.let { QuickSetupSummary(plan = it) }
}

/**
 * A set of [ChoiceRow]s where one is chosen.
 * Why:    marked as one group, so TalkBack can say which option of how many it is on.
 * Result: the rows, at the step's own spacing. Input: [rows]. Output: the composition.
 * Changelog: 2026-12-27 — Created.
 */
@Composable
internal fun ChoiceGroup(rows: @Composable () -> Unit) {
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) { rows() }
}

/**
 * One selectable option.
 * Why:    a radio list rather than a dropdown — every option stays visible to a screen reader and
 *         at a 200% font, and there is no menu to open before a choice can be made.
 * Result: the row. Input: [label] — a currency code or a zone's city label; [selected];
 *         [onSelect]. Output: the composition.
 * Changelog: 2026-07-25 — Created for issue 2.1.
 *            2026-12-04 — Internal: the profile step moved to `OnboardingProfileStep.kt`.
 */
@Composable
internal fun ChoiceRow(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    CfoListRow(
        title = label,
        // Same reasoning as the consent row: the whole row is the control, announced once with its
        // label and selected state, rather than a 20dp circle beside an inert piece of text.
        modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        trailing = {
            RadioButton(selected = selected, onClick = null, modifier = Modifier.clearAndSetSemantics {})
        },
    )
}

/**
 * One optional rupee amount.
 * Why:    a decimal keyboard because the answer is always a number, and the ₹ prefix so the unit is
 *         never in doubt — the alternative is a user typing "45k" and the parser refusing it. When
 *         Next refuses it, the step scrolls up to the first such field, as the account step does.
 * Result: the field. Input: [uiState]; [field] — which figure; [value], [label], [onValueChange].
 * Output: the composition.
 * Changelog: 2026-07-25 — Created for issue 2.1.
 *            2027-01-02 — Says when it cannot be read.
 */
@Composable
private fun AmountField(
    uiState: OnboardingUiState,
    field: QuickSetupField,
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
) {
    val problems = uiState.quickSetupProblems
    ScrollHereWhen(trigger = uiState.quickSetupAttempts, active = problems.firstOrNull() == field) {
        CfoAmountField(
            value = value,
            label = label,
            onValueChange = onValueChange,
            error = if (field in problems) stringResource(R.string.onboarding_quick_setup_unreadable) else null,
        )
    }
}

/**
 * Step 4 — the app lock (FR-ONB-001 step 3, SEC-002, issue 2.2).
 * Why:    ADR-0002 deferred this step to issue 2.2 and fixed its position after [ProfileStep] — the
 *         profile exists by then, which is what a PIN is protecting. It is **skippable**: SEC-002
 *         describes the lock, it does not require enabling it during first run, and a user who
 *         declines here can turn it on later in settings (FR-SET-001).
 * Result: the composition. Input: [uiState], [onEvent]. Output: the rendered step.
 * Changelog: 2026-07-26 — Created for issue 2.2.
 */
@Composable
internal fun SecurityStep(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) {
    CfoScreenHeader(title = stringResource(R.string.onboarding_security_title))
    Text(text = stringResource(R.string.onboarding_security_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
    CfoCard {
        Text(text = stringResource(R.string.onboarding_security_explainer))
    }
    CfoListRow(
        title = stringResource(R.string.onboarding_security_toggle),
        // Same reasoning as the consent row: the whole row is the control, announced once with its
        // label and on/off state, rather than an unlabelled switch beside an inert piece of text.
        modifier =
            Modifier.toggleable(
                value = uiState.appLockEnabled,
                role = Role.Switch,
                onValueChange = { onEvent(OnboardingEvent.AppLockToggled(it)) },
            ),
        trailing = {
            Switch(
                checked = uiState.appLockEnabled,
                onCheckedChange = null,
                modifier = Modifier.clearAndSetSemantics {},
            )
        },
    )
    if (uiState.appLockEnabled) {
        PinFields(uiState = uiState, onEvent = onEvent)
    }
    Text(
        text = stringResource(R.string.onboarding_security_optional),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * The choose-and-confirm PIN pair, shown only once the lock is switched on.
 * Why:    hidden until asked for, because a first-run screen that opens with two PIN boxes reads as
 *         a demand rather than the offer ADR-0002 requires this step to be. Extracted from
 *         [SecurityStep] to keep that function inside detekt's length limit.
 * Result: the composition. Input: [uiState], [onEvent]. Output: the two fields plus their help text.
 * Changelog: 2026-07-26 — Created for issue 2.2.
 *
 * The confirm field exists because a mistyped PIN set here is not recoverable by trying again — the
 * next thing that asks for it is the lock screen, and the user has only their memory of what they
 * meant to type.
 */
@Composable
private fun PinFields(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) {
    CfoPinField(
        value = uiState.pinText,
        onValueChange = { onEvent(OnboardingEvent.PinChanged(it)) },
        label = stringResource(R.string.onboarding_security_pin_label),
    )
    CfoPinField(
        value = uiState.pinConfirmText,
        onValueChange = { onEvent(OnboardingEvent.PinConfirmChanged(it)) },
        label = stringResource(R.string.onboarding_security_pin_confirm_label),
    )
    Text(
        text = stringResource(R.string.onboarding_security_pin_help),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (uiState.hasPinProblem) PinProblem(uiState)
}

/**
 * What is wrong with the typed PIN, between its fields and Next.
 * Why:    it was a banner at the top of the step, out of sight of someone who had scrolled down to
 *         type a PIN and tap Next, so Next looked dead.
 * Result: the sentence, scrolled to and announced; typing clears it. Input: [uiState]. Output: none.
 * Changelog: 2026-12-27 — Moved here from the banner in `OnboardingScreen.kt`.
 */
@Composable
private fun PinProblem(uiState: OnboardingUiState) {
    val tooShort = uiState.errorCode == ERROR_PIN_TOO_SHORT
    ScrollHereWhen(trigger = uiState.errorCode) {
        Text(
            text =
                stringResource(
                    if (tooShort) {
                        R.string.onboarding_security_error_pin_short
                    } else {
                        R.string.onboarding_security_error_pin_mismatch
                    },
                ),
            color = CfoTheme.extendedColors.negative,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
