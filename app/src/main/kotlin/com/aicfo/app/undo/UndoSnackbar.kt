package com.aicfo.app.undo

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.aicfo.app.R

/**
 * "Saved ₹450 · Undo", shown over whichever screen the add flow returned to (ADR-0085).
 *
 * Why:  the laws-of-UX review found a save ended on a silent close (peak-end rule) with no way back
 *       from a mistyped amount. The snackbar is the conventional answer (Jakob's law): short, at the
 *       bottom, with one action. A transfer is confirmed without the action, because its save names
 *       the pair rather than a row the store can delete.
 * What: collects saves, shows each one, and undoes it if the action is tapped.
 * Result: every successful save is confirmed; a tapped Undo removes it and says so.
 * Changelog: 2026-12-03 — Created (ADR-0085).
 *
 * Input:  [modifier] — where the host sits; [viewModel] — injected. Output: the host.
 */
@Composable
fun UndoSnackbar(
    modifier: Modifier = Modifier,
    viewModel: UndoSaveViewModel = hiltViewModel(),
) {
    val host = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.saved.collect { save ->
            val result =
                host.showSnackbar(
                    message = context.getString(R.string.undo_saved, save.amountText),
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
    SnackbarHost(hostState = host, modifier = modifier)
}
