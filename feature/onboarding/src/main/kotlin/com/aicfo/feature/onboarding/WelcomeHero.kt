package com.aicfo.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.aicfo.core.designsystem.component.CfoIconTile
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme

/*
 * The welcome step's brand block (Rekhon design; ADR-0083).
 * Changelog: 2026-11-25 — Created (split out of OnboardingSteps.kt for detekt).
 */

/**
 * The welcome's brand block (Rekhon design, 21 Welcome).
 * Why:    the first screen anyone sees; the design leads with the brand mark and the promise. The
 *         design's three-facts row was left out: it restates the pledge just below, and on a small
 *         phone it pushed the demo offer — which FR-ONB-004 wants on the first screen — out of view.
 * Result: the centred block. Input: none. Output: the composition.
 * Changelog: 2026-11-25 — Created.
 */
@Composable
internal fun WelcomeHero() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
    ) {
        CfoIconTile(
            icon = CfoIcons.Shield,
            container = CfoTheme.extendedColors.heroInk,
            content = CfoTheme.extendedColors.accentOnInk,
            modifier = Modifier.size(CfoDimens.minTouchTarget + CfoDimens.spaceLg),
        )
        Text(
            text = stringResource(R.string.onboarding_welcome_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.onboarding_welcome_body),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
