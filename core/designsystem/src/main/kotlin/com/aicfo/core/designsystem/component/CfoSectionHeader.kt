package com.aicfo.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The heading above a group of cards, with an optional "See all" (Rekhon redesign).
 *
 * Why:  the design splits every tab into titled sections ("Needs you", "This month") with a
 *       right-aligned link to the full list. Marking the title as a heading lets TalkBack users
 *       jump between sections, which a plain `Text` does not.
 * What: an Outfit title and an optional accent text button.
 * Result: consistent section rhythm on every screen.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 *
 * Input:  [title]; [modifier]; [actionLabel] and [onAction] — both or neither; the action is
 *         dropped when either is null.
 * Output: the rendered header.
 */
@Composable
fun CfoSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CfoDimens.minTouchTarget)
                .padding(top = CfoDimens.spaceSm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/**
 * A screen's own title block: title plus an optional muted subtitle (Rekhon redesign).
 * Why:    every screen in the design opens with an Outfit title and, often, a small uppercase
 *         line under it ("29 OCT 2026 • 09:12"). One component keeps the sizes identical.
 * Result: the rendered header, marked as a heading for TalkBack.
 * Input:  [title]; [modifier]; [subtitle] — optional. Output: the header.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 *            2026-12-03 — UI audit: at least a touch target tall, and renders [LocalHeaderAction] at
 *            its trailing edge. The privacy toggle used to float over this corner, so the first card
 *            slid under it and scrolled content passed beneath it.
 */
@Composable
fun CfoScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val trailing = LocalHeaderAction.current
    Row(
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = CfoDimens.minTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
    ) {
        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke()
    }
}

/**
 * The muted sentence under a screen's title (Rekhon principles, rule 1).
 * Why:    an intro explains the screen; it must not compete with the title or the content, so it
 *         is always body text in the muted colour. One component keeps that true everywhere.
 * Result: the rendered intro. Input: [text]; [modifier]. Output: the text.
 * Changelog: 2026-11-25 — Created.
 */
@Composable
fun CfoScreenIntro(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}
