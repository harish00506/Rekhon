package com.aicfo.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.R
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * How a figure was worked out, one tap away (UI audit 2026-12-03; P-02).
 *
 * Why:  P-02 asks every number to show its inputs, the rule that fired and a reason. Shown all at
 *       once, that made every section a wall of small print: the user called the app "text heavy".
 *       The working is still on the screen, folded behind a tap, the way the Safe-to-spend hero has
 *       done it since ADR-0085. Nothing is removed, only collapsed.
 * What: a text button reading "How is this worked out?" that reveals [content] beneath it and
 *       becomes "Hide the working".
 * Result: closed on first render; the open state survives rotation.
 * Changelog: 2026-12-03 — Created for the UI audit.
 * Input:  [content] — the working: notes, components, rule citations. Output: the rendered fold.
 */
@Composable
fun CfoWorking(content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    // No side padding, so the link lines up with the text above it instead of sitting 12dp in.
    TextButton(onClick = { open = !open }, contentPadding = LinkPadding) {
        Text(
            text = stringResource(if (open) R.string.cfo_hide_working else R.string.cfo_show_working),
            style = MaterialTheme.typography.labelLarge,
        )
    }
    if (open) {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs), content = content)
    }
}

/** Vertical padding only: the touch target keeps its height, the label keeps the text's left edge. */
private val LinkPadding = PaddingValues(vertical = CfoDimens.spaceSm)
