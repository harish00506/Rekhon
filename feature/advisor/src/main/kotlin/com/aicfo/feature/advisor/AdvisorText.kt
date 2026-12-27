package com.aicfo.feature.advisor

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

// The small text this feature's screens share: a card's title.
// Changelog: 2026-12-27 — Created.

/**
 * The title of a card or of a part of one.
 * Why:    drawn as a heading but not marked as one, so TalkBack could not jump between the verdict,
 *         the checks, the buy list and the history.
 * Result: the title. Input: [textRes]. Output: none. Changelog: 2026-12-27 — Created.
 */
@Composable
internal fun CardTitle(textRes: Int) {
    Text(
        stringResource(textRes),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.semantics { heading() },
    )
}
