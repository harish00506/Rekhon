package com.aicfo.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * One chat message (Rekhon design; the Assistant).
 *
 * Why:  the assistant screen in the design is a conversation — the question on the right, the
 *       answer on the left — not a form with a result card. The answer's text is still exactly
 *       what the guardrail let through (AI-ARC-004); this only frames it.
 * What: a bubble aligned and coloured by [side]. The assistant's has no avatar: a plain square
 *       meant nothing (Laws of UX review 2026-12-03, Prägnanz), and side plus border already say
 *       who is speaking.
 * Result: `CfoChatBubble(CfoBubbleSide.USER) { Text(question) }`.
 * Changelog: 2026-11-25 — Created.
 *            2026-12-04 — Assistant avatar square removed.
 *
 * Input:  [side]; [modifier]; [content] — the message, with the content colour already set.
 * Output: the bubble.
 */
@Composable
fun CfoChatBubble(
    side: CfoBubbleSide,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val user = side == CfoBubbleSide.USER
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (user) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(CfoDimens.radiusLg),
            color = if (user) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
            border = if (user) null else BorderStroke(CfoDimens.hairline, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = MAX_WIDTH),
        ) {
            val ink = if (user) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
            CompositionLocalProvider(LocalContentColor provides ink) {
                Column(
                    modifier = Modifier.padding(CfoDimens.spaceMd),
                    verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceXs),
                    content = content,
                )
            }
        }
    }
}

/** Bubbles stop short of the far edge so who-said-what reads from the alignment alone. */
private val MAX_WIDTH = 300.dp
