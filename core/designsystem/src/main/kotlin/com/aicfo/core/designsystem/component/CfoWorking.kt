package com.aicfo.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.aicfo.core.designsystem.R
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * How a figure was worked out, one tap away (UI audit 2026-12-03; P-02).
 *
 * Why:  P-02 asks every number to show its inputs, the rule that fired and a reason. Shown all at
 *       once, that made every section a wall of small print: the user called the app "text heavy".
 *       The working is still on the screen, folded behind a tap, the way the Safe-to-spend hero has
 *       done it since ADR-0085. Nothing is removed, only collapsed.
 * What: a text link reading "How is this worked out?" that reveals [content] beneath it and
 *       becomes "Hide the working".
 * Result: closed on first render unless [startsOpen]; the open state survives rotation.
 * Changelog: 2026-12-03 — Created for the UI audit.
 *            2026-12-24 — [label] for a fold that holds something other than the working; the
 *            link draws at its text's height and keeps a 48dp touch target.
 *            2026-12-29 — [startsOpen], for a fold the user's own tap has just filled.
 * Input:  [label] — the closed fold's words, "How is this worked out?" when `null`; [startsOpen];
 *         [content] — the working: notes, components, rule citations. Output: the rendered fold.
 */
@Composable
fun CfoWorking(
    label: String? = null,
    startsOpen: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(startsOpen) }
    // Text, not a TextButton: a button reserves 48dp of empty height, which made a folded rule take
    // more room than the rule it hid. Compose still answers touches in a 48dp area around it (ACC-*).
    Text(
        text =
            when {
                open -> stringResource(R.string.cfo_hide_working)
                else -> label ?: stringResource(R.string.cfo_show_working)
            },
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            Modifier
                .clickable(role = Role.Button) { open = !open }
                .padding(vertical = CfoDimens.spaceXs),
    )
    if (open) {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs), content = content)
    }
}
