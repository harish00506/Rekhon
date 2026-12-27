package com.aicfo.feature.chat

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.component.CfoBubbleSide
import com.aicfo.core.designsystem.component.CfoChatBubble
import com.aicfo.core.designsystem.theme.CfoDimens

// What the conversation shows when there is no answer to show: still working, or failed.
// Changelog: 2026-12-27 — Created.

/**
 * The assistant's bubble while an answer is on its way.
 * Why:    asking cleared the box and greyed the button, which looks the same as nothing happening.
 * Result: a spinner where the answer will be, announced in words. Input: none. Output: none.
 * Changelog: 2026-12-27 — Created.
 */
@Composable
internal fun ThinkingBubble() {
    val words = stringResource(R.string.chat_thinking)
    CfoChatBubble(side = CfoBubbleSide.ASSISTANT) {
        CircularProgressIndicator(
            modifier =
                Modifier.size(CfoDimens.spaceLg).semantics {
                    contentDescription = words
                    liveRegion = LiveRegionMode.Polite
                },
        )
    }
}

/**
 * The assistant's bubble when a question got no answer at all.
 * Why:    a failed ask stored no turn, so the question vanished without a word. These are the words
 *         the app already uses for an assistant that cannot answer; no figure is involved (P-03).
 * Result: the sentence, announced. Input: none. Output: none. Changelog: 2026-12-27 — Created.
 */
@Composable
internal fun AskFailedBubble() {
    CfoChatBubble(side = CfoBubbleSide.ASSISTANT) {
        Text(
            stringResource(R.string.chat_refusal_no_model),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
