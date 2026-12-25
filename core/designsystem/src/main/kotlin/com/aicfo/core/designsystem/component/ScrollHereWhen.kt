package com.aicfo.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/**
 * Scrolls the page to [content] when [trigger] changes while [active].
 * Why:    an error or a panel often appears where the user is not looking (UX review 2026-12-24).
 * Result: the content, brought into view. Input: [trigger]; [active]; [content]. Output: none.
 * Changelog: 2026-12-24 — Created in `:feature:accounts`. 2026-12-25 — Moved here for onboarding.
 */
@Composable
fun ScrollHereWhen(
    trigger: Any?,
    active: Boolean = true,
    content: @Composable () -> Unit,
) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(trigger) { if (active) requester.bringIntoView() }
    Column(modifier = Modifier.bringIntoViewRequester(requester)) { content() }
}
