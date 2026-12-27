package com.aicfo.feature.dashboard

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.theme.CfoTheme

/*
 * What this module's screens show while they wait and when something fails.
 * Changelog: 2026-12-27 — Created: three screens each drew their own, and only one had a bar.
 */

/**
 * A moving bar and a line saying what is being worked out (Doherty threshold, ADR-0085).
 * Result: both lines. Input: [text]. Output: none. Changelog: 2026-12-27 — Created.
 */
@Composable
internal fun LoadingLines(text: String) {
    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    Text(text = text, style = MaterialTheme.typography.bodyMedium)
}

/**
 * An error line that TalkBack speaks when it appears.
 * Why:    it can appear above what the reader is on (dismissing a card far down Home fails at the
 *         top), so without an announcement the tap seemed to do nothing.
 * Result: the line. Input: [text]. Output: none. Changelog: 2026-12-27 — Created.
 */
@Composable
internal fun ErrorLine(text: String) {
    Text(text = text, color = CfoTheme.extendedColors.negative, modifier = Modifier.announced())
}

/** Result: the receiver, read out politely when its text changes. Changelog: 2026-12-27 — Created. */
internal fun Modifier.announced(): Modifier = semantics { liveRegion = LiveRegionMode.Polite }
