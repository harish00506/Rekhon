package com.aicfo.app.undo

import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.aicfo.app.R
import com.aicfo.core.designsystem.component.LocalCurrency
import com.aicfo.data.repository.DeletedItemKind
import kotlinx.coroutines.flow.collectLatest

/**
 * "Saved ₹450 · Undo" and "Account deleted · Undo", over whichever screen is showing (ADR-0085,
 * ADR-0091).
 *
 * Why:  the laws-of-UX review found a save ended on a silent close (peak-end rule) with no way back
 *       from a mistyped amount, and the screen review found a delete had no way back either. The
 *       snackbar is the conventional answer to both (Jakob's law): short, at the bottom, one action.
 * What: one host, fed by the saves and by the deletes.
 * Result: every save is confirmed, and every save or delete can be taken back for a few seconds.
 * Changelog: 2026-12-03 — Created (ADR-0085).
 *            2026-12-24 — Deletes too; the two halves are effects over one host (ADR-0091).
 *
 * Input:  [modifier] — where the host sits; [saves], [deletes] — injected. Output: the host.
 */
@Composable
fun UndoSnackbar(
    modifier: Modifier = Modifier,
    saves: UndoSaveViewModel = hiltViewModel(),
    deletes: UndoDeleteViewModel = hiltViewModel(),
) {
    val host = remember { SnackbarHostState() }
    SaveUndoEffect(host, saves)
    DeleteUndoEffect(host, deletes)
    SnackbarHost(hostState = host, modifier = modifier)
}

/**
 * Shows each save, and undoes it if the action is tapped.
 * Why:    a transfer is confirmed without the action, because its save names the pair rather than a
 *         row the store can delete.
 * Result: the save confirmed; a tapped Undo removes it and says so.
 * Input:  [host]; [viewModel]. Output: none.
 * Changelog: 2026-12-24 — Split out of [UndoSnackbar] when deletes joined it (ADR-0091).
 */
@Composable
private fun SaveUndoEffect(
    host: SnackbarHostState,
    viewModel: UndoSaveViewModel,
) {
    val context = LocalContext.current
    val currency by rememberUpdatedState(LocalCurrency.current)
    LaunchedEffect(viewModel) {
        viewModel.saved.collect { save ->
            val result =
                host.showSnackbar(
                    message = context.getString(R.string.undo_saved, "${currency.symbol}${save.amountText}"),
                    actionLabel = save.transactionId?.let { context.getString(R.string.undo_action) },
                    duration = SnackbarDuration.Short,
                )
            if (result == SnackbarResult.ActionPerformed) viewModel.undo(save)
        }
    }
    // The outcome is worth one more line, never a dialog.
    LaunchedEffect(viewModel) {
        viewModel.outcomes.collect { removed ->
            host.showSnackbar(context.getString(if (removed) R.string.undo_done else R.string.undo_failed))
        }
    }
}

/**
 * Shows each delete, and puts the item back if the action is tapped.
 * Why:    `collectLatest`, so a second delete replaces the first one's offer at once. Queued behind
 *         it, the newest mistake would be the one the user had to wait to undo. The longer duration
 *         is because a delete is noticed later than a save, and costs more.
 * Result: a tapped Undo restores the item and says so.
 * Input:  [host]; [viewModel]. Output: none.
 * Changelog: 2026-12-24 — Created (ADR-0091).
 */
@Composable
internal fun DeleteUndoEffect(
    host: SnackbarHostState,
    viewModel: UndoDeleteViewModel,
) {
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.deleted.collectLatest { item ->
            val result =
                host.showSnackbar(
                    message = context.getString(deletedMessage(item.kind)),
                    actionLabel = context.getString(R.string.undo_action),
                    duration = SnackbarDuration.Long,
                )
            if (result == SnackbarResult.ActionPerformed) viewModel.undo(item)
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.outcomes.collect { restored ->
            host.showSnackbar(context.getString(if (restored) R.string.undo_restored else R.string.undo_restore_failed))
        }
    }
}

/** Result: what was deleted, in words. Input: [kind]. Output: a string resource id. */
@StringRes
private fun deletedMessage(kind: DeletedItemKind): Int =
    when (kind) {
        DeletedItemKind.ACCOUNT -> R.string.undo_deleted_account
        DeletedItemKind.GOAL -> R.string.undo_deleted_goal
        DeletedItemKind.HOLDING -> R.string.undo_deleted_holding
        DeletedItemKind.BUDGET -> R.string.undo_deleted_budget
        DeletedItemKind.SMS_DRAFT -> R.string.undo_dismissed_sms
        DeletedItemKind.RECURRING_SUGGESTION -> R.string.undo_dismissed_recurring
    }
