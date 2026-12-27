package com.aicfo.core.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * A chip's words, kept clear of its edge.
 * Why:    a Material chip has no vertical padding, so at a 200% font the letters touched the border,
 *         and a wrapped label filled the chip edge to edge. At the normal size the chip's own 32dp
 *         floor hides the difference.
 * Result: the label. Input: [text]. Output: none.
 * Changelog: 2026-12-27 — Created; replaces two different fixes made in five features.
 */
@Composable
fun CfoChipLabel(text: String) {
    Text(text, modifier = Modifier.padding(vertical = CfoDimens.spaceXs))
}
