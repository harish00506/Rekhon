package com.aicfo.feature.accounts

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.ScrollHereWhen

/**
 * Wraps one editor field with its own problem, and scrolls to it when it is the first one.
 *
 * Why:    Save is at the bottom of a form several screens long. An error at the top was out of sight,
 *         so Save looked as if it did nothing (UX review 2026-12-24, Selective Attention).
 * Result: [content] is given its problem's sentence, or `null`. Scrolling follows a refused Save only,
 *         never typing, so fixing one field does not pull the form to the next.
 * Input:  [uiState]; [field]; [content] — draws the field. Output: none.
 * Changelog: 2026-12-24 — Created.
 */
@Composable
internal fun EditorFieldFrame(
    uiState: AccountEditorUiState,
    field: EditorField,
    content: @Composable (error: String?) -> Unit,
) {
    val isFirst = uiState.problems.keys.firstOrNull() == field
    ScrollHereWhen(trigger = uiState.saveAttempts, active = isFirst) {
        content(uiState.problems[field]?.let { stringResource(it.message) })
    }
}
