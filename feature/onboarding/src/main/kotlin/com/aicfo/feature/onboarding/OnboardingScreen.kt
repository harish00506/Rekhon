package com.aicfo.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoProgressBar
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.LocalCurrency
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.AppCurrency

/**
 * First-run onboarding (issue 2.1; FR-ONB-001/002/003, ARC-004).
 *
 * Why:  the first thing a new user sees, and the only chance to capture the profile time zone
 *       before any date in the app is computed (TIM-001). It follows the dashboard's shape exactly:
 *       a stateful entry point that collects the ViewModel, and a stateless body that renders a
 *       state — so every step can be previewed and tested without Hilt or navigation. Navigation
 *       arrives as a lambda, so this module never learns another feature exists (ARC-001).
 * What: a four-step flow, scrollable so it survives a 200% font setting.
 * Result: a profile, a consent decision, and the app's start destination for every launch after.
 * Changelog: 2026-07-25 — Created for issue 2.1.
 *
 * Input:  [onFinished] — where to go once the profile is saved; [modifier]; [viewModel] — supplied
 *         by Hilt, overridable in tests.
 * Output: the rendered flow.
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    onDemoStarted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Keyed on the flag, not fired from a click handler: the save is asynchronous and may fail, and
    // navigating on the tap rather than on the result would leave a user on a dashboard whose
    // profile was never written.
    LaunchedEffect(uiState.isComplete) {
        if (uiState.isComplete) onFinished()
    }
    // A second effect rather than a branch inside the first: the two outcomes are different
    // destinations in the graph's eyes (issue 2.4 — a demo user has no profile and must be able to
    // come back to this flow), and one keyed on two flags would re-fire on the wrong one.
    LaunchedEffect(uiState.isDemoStarted) {
        if (uiState.isDemoStarted) onDemoStarted()
    }
    // The choice made on step 3, so later steps show it before anything is saved (ADR-0093).
    CompositionLocalProvider(LocalCurrency provides AppCurrency.fromCode(uiState.currencyCode)) {
        OnboardingContent(uiState = uiState, onEvent = viewModel::onEvent, modifier = modifier)
    }
}

/**
 * The flow's body, with no dependencies of its own.
 * Why:    stateless, so a preview or a test can render any step — including saving and error —
 *         without constructing a ViewModel.
 * Result: the rendered step plus its actions.
 * Input:  [uiState]; [onEvent] — events up (ARC-004); [modifier]. Output: the composition.
 * Changelog: 2026-07-25 — Created for issue 2.1.
 *            2026-12-04 — Each step opens scrolled to its top.
 *            2026-12-27 — Padded for the keyboard, which covered the lower fields and Next.
 */
@Composable
fun OnboardingContent(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    // Each step opens at its top. One scroll state served every step, so step 6 opened where
    // step 5 had been scrolled to, below its own title (onboarding walk 2026-12-04).
    LaunchedEffect(uiState.step) { scroll.scrollTo(0) }
    Column(
        // Scrollable on purpose: at a 200% font setting the quick-setup step is taller than a
        // phone, and a step whose Next button cannot be reached is a dead end.
        modifier =
            modifier
                .fillMaxSize()
                // Before verticalScroll: the app is edge-to-edge, so nothing else moves for the keyboard.
                .imePadding()
                .verticalScroll(scroll)
                .padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        StepProgress(uiState)
        // A PIN problem is shown beside the PIN fields instead (see `PinFields`).
        if (uiState.errorCode != null && !uiState.hasPinProblem) {
            ScrollHereWhen(trigger = uiState.errorCode) { ErrorBanner(onEvent = onEvent) }
        }
        when (uiState.step) {
            OnboardingStep.WELCOME -> WelcomeStep(uiState = uiState, onEvent = onEvent)
            OnboardingStep.CONSENT -> ConsentStep(uiState = uiState, onEvent = onEvent)
            OnboardingStep.PROFILE -> ProfileStep(uiState = uiState, onEvent = onEvent)
            OnboardingStep.SECURITY -> SecurityStep(uiState = uiState, onEvent = onEvent)
            OnboardingStep.QUICK_SETUP -> QuickSetupStep(uiState = uiState, onEvent = onEvent)
            OnboardingStep.ACCOUNT -> AccountStep(uiState = uiState, onEvent = onEvent)
        }
        StepActions(uiState = uiState, onEvent = onEvent)
    }
}

/**
 * How far through the flow the user is, written and drawn.
 * Why:    goal-gradient (ADR-0085). Next swaps the whole step while TalkBack stays on the button, so
 *         the counter is a live region. The bar says the same words, so only one of them speaks.
 * Result: the counter over its bar. Input: [uiState]. Output: the composition.
 * Changelog: 2026-12-27 — Split from [OnboardingContent]; announced once, when the step changes.
 */
@Composable
private fun StepProgress(uiState: OnboardingUiState) {
    val stepText = stringResource(R.string.onboarding_step_of, uiState.stepNumber, uiState.stepCount)
    Text(
        text = stepText,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    CfoProgressBar(
        fraction = uiState.stepNumber.toFloat() / uiState.stepCount,
        contentDescription = stepText,
        modifier = Modifier.clearAndSetSemantics {},
    )
}

/**
 * The something-went-wrong banner.
 * Why:    a failed write must be visible and dismissible rather than silently swallowed — the flow
 *         deliberately does not advance on failure, so without this the Finish button would look
 *         broken.
 * Result: the banner. Input: [onEvent].
 * Output: the composition.
 * Changelog: 2026-07-25 — Created for issue 2.1.
 *            2026-07-26 — Issue 2.2: takes a code so the PIN problems read differently.
 *            2026-12-27 — Announced and scrolled to; the PIN problems moved beside their fields.
 */
@Composable
private fun ErrorBanner(onEvent: (OnboardingEvent) -> Unit) {
    CfoCard {
        Text(
            text = stringResource(R.string.onboarding_error),
            color = CfoTheme.extendedColors.negative,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        CfoSecondaryButton(
            text = stringResource(R.string.onboarding_error_dismiss),
            onClick = { onEvent(OnboardingEvent.DismissError) },
        )
    }
}

/**
 * Back, Next/Finish, and Skip on the optional steps.
 * Why:    one place decides what the primary action means, so "Next" cannot appear on the last step
 *         or "Finish" on the first. Everything is disabled while a save is in flight, because a
 *         second Finish tap would attempt a second write.
 * Result: the action row. Input: [uiState], [onEvent]. Output: the composition.
 * Changelog: 2026-07-25 — Created for issue 2.1.
 *            2026-11-29 — Next fills the row; Skip became a text link (ADR-0085).
 */
@Composable
private fun StepActions(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
) {
    if (uiState.isSaving) {
        Text(text = stringResource(R.string.onboarding_saving))
    }
    // Laws-of-UX review (ADR-0085, Fitts + Hick): Next fills the row so it is the obvious, easy
    // target; Back stays small beside it; Skip drops to a text link below.
    Row(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm), modifier = Modifier.fillMaxWidth()) {
        if (uiState.canGoBack) {
            CfoSecondaryButton(
                text = stringResource(R.string.onboarding_back),
                onClick = { onEvent(OnboardingEvent.Back) },
            )
        }
        CfoButton(
            text = stringResource(if (uiState.step.isLast) R.string.onboarding_finish else R.string.onboarding_next),
            onClick = { onEvent(OnboardingEvent.Next) },
            enabled = !uiState.isSaving,
            modifier = Modifier.weight(1f),
        )
    }
    // Both optional steps offer it (issue 2.5). Before 2.5 quick setup *was* the last step, so
    // `isLast` happened to name the only skippable one; it no longer does, and using it here would
    // have silently moved Skip off quick setup and onto the account step.
    if (uiState.step.isSkippable) {
        TextButton(onClick = { onEvent(OnboardingEvent.SkipQuickSetup) }, enabled = !uiState.isSaving) {
            Text(stringResource(R.string.onboarding_skip))
        }
    }
}

/** Input: the welcome step. Output: a design-time preview of the flow's first face. */
@Preview(showBackground = true)
@Composable
private fun OnboardingWelcomePreview() {
    CfoTheme {
        OnboardingContent(uiState = OnboardingUiState(deviceZoneId = "Asia/Kolkata"), onEvent = {})
    }
}
