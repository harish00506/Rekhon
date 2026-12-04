package com.aicfo.core.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A screen's closing small print: "nothing has been paid or moved", "this is an estimate" (P-07).
 *
 * Why:  six screens end with the same kind of line, the P-07 promise that the app advises and the
 *       user decides. Each styled it its own way, three of them in the dark semibold label style, so
 *       the promise read louder than the screen's own answer (UI audit 2026-12-03, Von Restorff:
 *       emphasis belongs to what differs, not to boilerplate). One component, one quiet style.
 * What: body-small text in the muted colour.
 * Result: the line, visibly secondary to the content above it.
 * Changelog: 2026-12-03 — Created for the UI audit.
 * Input:  [text] — the line; [modifier]. Output: the rendered footnote.
 */
@Composable
fun CfoFootnote(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}
