package com.aicfo.feature.accounts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicfo.core.designsystem.component.CfoButton
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoScreenHeader
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.ScrollHereWhen
import com.aicfo.core.designsystem.component.fieldError
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * Create or edit one account (issue 2.5; FR-ACC-001, ARC-004).
 *
 * Why:  one screen for both, because the fields, the validation and the save are identical. The
 *       only difference is whether the route carried an id, and that is decided in the ViewModel
 *       rather than here — the composable stays a function of state.
 * What: a stateful entry point and a stateless body.
 * Result: an account of any of the eleven types can be created and changed.
 * Changelog: 2026-07-28 — Created for issue 2.5.
 *
 * Input:  [onDone] — where to go once saved or cancelled; [modifier]; [viewModel].
 * Output: the rendered screen.
 */
@Composable
fun AccountEditorScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AccountEditorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var isLeaving by rememberSaveable { mutableStateOf(false) }

    // Navigation is a side effect of state, not of the tap: a save that failed must not leave the
    // screen, and the ViewModel is the only thing that knows whether it succeeded.
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onDone()
    }

    AccountEditorContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onCancel = { if (uiState.hasUnsavedEdits) isLeaving = true else onDone() },
        modifier = modifier,
    )
    // The phone's Back does what Cancel does: neither may drop a half-filled form without asking.
    BackHandler(enabled = uiState.hasUnsavedEdits) { isLeaving = true }
    if (isLeaving) DiscardDialog(onDiscard = onDone, onKeep = { isLeaving = false })
}

/**
 * The editor's body, with no dependencies of its own.
 * Result: the rendered content.
 * Input:  [uiState]; [onEvent] — events up (ARC-004); [onCancel]; [modifier].
 * Output: the composition.
 * Changelog: 2026-07-28 — Created for issue 2.5.
 *            2026-12-03 — UI audit: the type picker comes before the fields.
 *            2026-12-24 — UX review: errors sit on their field, or beside Save.
 *            2026-12-27 — Save and Cancel wrap.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountEditorContent(
    uiState: AccountEditorUiState,
    onEvent: (AccountEditorEvent) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Scrolls: eleven types, and at 200% font the form is taller than any phone (§21.6). The keyboard
    // padding comes first: the app is edge-to-edge, so the keyboard covers a field otherwise.
    val form = modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
    Column(
        modifier = form.padding(CfoDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
    ) {
        CfoScreenHeader(
            title =
                stringResource(
                    if (uiState.isEditing) {
                        R.string.account_editor_title_edit
                    } else {
                        R.string.account_editor_title_new
                    },
                ),
        )

        // The type first: it decides which fields matter (a card's terms, a loan's schedule, the
        // negative opening balance), so the form follows the choice instead of asking for it last
        // (UI audit 2026-12-03, Tesler: settle the decision that shapes the rest before the rest).
        AccountTypeField(uiState = uiState, onEvent = onEvent)

        EditorFields(uiState = uiState, onEvent = onEvent)

        // Beside Save, where the user is looking. A problem with one field is shown on that field.
        uiState.errorCode?.takeIf { uiState.problems.isEmpty() }?.let { code ->
            ScrollHereWhen(trigger = code to uiState.saveAttempts) {
                EditorErrorBanner(code = code, onDismiss = { onEvent(AccountEditorEvent.DismissError) })
            }
        }

        // Wraps, so Cancel is never pushed off the edge by a long label or a large font.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
        ) {
            CfoButton(
                text = stringResource(R.string.account_editor_save),
                onClick = { onEvent(AccountEditorEvent.Save) },
                enabled = uiState.canSave,
            )
            CfoSecondaryButton(text = stringResource(R.string.account_editor_cancel), onClick = onCancel)
        }
    }
}

/**
 * The fields every type has, then the section only this type has.
 * Why:    split from [AccountEditorContent] to stay within the 40-line function limit (§21.6). The
 *         seam is the form itself against its chrome — the title, the error and the actions.
 * Result: the composition. Input: [uiState], [onEvent]. Output: none.
 * Changelog: 2026-07-28 — Created for issue 2.5.
 *            2026-12-27 — The two names capitalise words, and their keyboard goes on to the next field.
 */
@Composable
private fun EditorFields(
    uiState: AccountEditorUiState,
    onEvent: (AccountEditorEvent) -> Unit,
) {
    EditorFieldFrame(uiState, NameField) { error ->
        OutlinedTextField(
            value = uiState.name,
            onValueChange = { onEvent(AccountEditorEvent.NameChanged(it)) },
            label = { Text(stringResource(R.string.account_editor_name)) },
            placeholder = { Text(stringResource(R.string.account_editor_name_hint)) },
            isError = error != null,
            supportingText = fieldError(error),
            keyboardOptions = NameKeyboard,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    OutlinedTextField(
        value = uiState.institution,
        onValueChange = { onEvent(AccountEditorEvent.InstitutionChanged(it)) },
        label = { Text(stringResource(R.string.account_editor_institution)) },
        keyboardOptions = NameKeyboard,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    BalanceField(uiState = uiState, onEvent = onEvent)
    NetWorthToggle(
        checked = uiState.includeInNetWorth,
        onCheckedChange = { onEvent(AccountEditorEvent.IncludeInNetWorthChanged(it)) },
    )
    // Issue 6.1: the module's first type branch. Everything above is true of all eleven types;
    // a limit and a statement day are true of exactly one.
    if (uiState.showsCardFields) {
        CardFields(uiState = uiState, onEvent = onEvent)
    }
    // Issue 6.2: the second. Mutually exclusive with the branch above — an account is one type.
    if (uiState.showsLoanFields) {
        LoanFields(uiState = uiState, onEvent = onEvent)
    }
}

/**
 * FR-ACC-005's opt-out (issue 2.6).
 *
 * Why:    `toggleable` on the **Row**, not the `Switch` — the same pattern the accounts list landed
 *         for its archived toggle. A 20dp switch beside inert text is under the 48dp minimum and is
 *         announced to a screen reader as two unrelated things.
 *
 *         The explanation sits under it because "count towards net worth" is not self-explanatory:
 *         a user needs to know it is *not* the same as archiving, and that the account stays in
 *         their list either way.
 * Result: the composition. Input: [checked], [onCheckedChange]. Output: none.
 * Changelog: 2026-08-01 — Created for issue 2.6.
 *            2026-12-03 — UI audit: switch moved after its label, as in Settings.
 *            2026-12-27 — The explanation sits directly under the switch.
 */
@Composable
private fun NetWorthToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    // One block, so the explanation reads as the switch's own.
    Column {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                    .defaultMinSize(minHeight = CfoDimens.minTouchTarget),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        ) {
            // Label first, switch trailing: the order Settings uses, so every switch in the app sits in
            // the same place (UI audit 2026-12-03).
            Text(
                text = stringResource(R.string.account_editor_include_in_networth),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = checked, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
        }
        Text(
            text = stringResource(R.string.account_editor_include_in_networth_help),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/**
 * The editor's error banner.
 * Why:    `liveRegion` so a screen reader announces a failure the user did not go looking for.
 * Result: the composition. Input: [code] — an `AppError.code`; [onDismiss]. Output: none.
 * Changelog: 2026-07-28 — Created for issue 2.5.
 */
@Composable
private fun EditorErrorBanner(
    code: String,
    onDismiss: () -> Unit,
) {
    CfoCard {
        Column(
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
        ) {
            Text(
                text = stringResource(AccountLabels.errorMessage(code)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            CfoSecondaryButton(text = stringResource(R.string.accounts_error_dismiss), onClick = onDismiss)
        }
    }
}

/** A person's own name for something, or a bank's: capitalised words, then on to the next field. */
internal val NameKeyboard =
    KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
