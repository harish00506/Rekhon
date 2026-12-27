package com.aicfo.feature.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.aicfo.core.designsystem.component.isLargeFont
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * Two short fields that share a line, or stack at a large font.
 * Why:    at 200% half a phone's width broke "Statement day" onto two lines, and the first of them was
 *         drawn over the field above.
 * Result: the pair, first above second when stacked, so reading and keyboard order never change.
 * Input:  [first]; [second]. Output: the composition.
 * Changelog: 2026-12-27 — Created for the design skill pass.
 */
@Composable
internal fun FieldPair(
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
) {
    if (isLargeFont()) {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd)) {
            first()
            second()
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Box(Modifier.weight(1f)) { first() }
            Box(Modifier.weight(1f)) { second() }
        }
    }
}
