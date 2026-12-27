package com.aicfo.feature.transactions

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/**
 * The title at the top of each of this module's bottom sheets.
 * Why:    five sheets drew the same line of text and none marked it as a heading, so TalkBack could
 *         not jump to it.
 * Result: the title. Input: [textId] — its string; [modifier]. Output: none.
 * Changelog: 2026-12-27 — Created.
 */
@Composable
internal fun SheetTitle(
    @StringRes textId: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(textId),
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier.semantics { heading() },
    )
}
