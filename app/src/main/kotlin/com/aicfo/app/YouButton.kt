package com.aicfo.app

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoIcons

/**
 * The way into Settings from the Home header (UI audit 2026-12-03).
 *
 * Why:  "You" used to be the fifth tab. Five tabs plus the add button made a crowded row of six,
 *       so Settings left the bar. It is opened rarely, and one tap from Home is enough. The button
 *       matches the privacy toggle beside it, so the header reads as one pair of controls.
 * What: a round icon button with the person glyph, labelled "You" for TalkBack.
 * Result: a tap opens Settings, which has its own back arrow.
 * Changelog: 2026-12-03 — Created for the UI audit.
 * Input:  [onClick] — opens Settings; [modifier]. Output: the rendered button.
 */
@Composable
internal fun CfoYouButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
        IconButton(onClick = onClick) {
            Icon(imageVector = CfoIcons.You, contentDescription = stringResource(R.string.tab_you))
        }
    }
}
