package com.aicfo.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.component.CfoAmountText
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.asAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.Money

/*
 * The Reports page's two building blocks: a titled card and a ledger row.
 *
 * Why:  the page was one long column of sentences and bars, so where one topic ended and the next
 *       began was carried by white space alone, and three figures shared one line of prose. A card
 *       per topic and one row per figure follow two finance references (flat hairline cards; a
 *       ledger with thin rules), drawn entirely with this app's own tokens.
 * Changelog: 2026-12-21 — Created for the Reports redesign.
 */

/**
 * One topic of the report: a hairline card with its title.
 * Why:    every section needs the same frame and the same heading for TalkBack.
 * Result: the card. Input: [title] — the topic; [content] — what it says. Output: none.
 * Changelog: 2026-12-21 — Created.
 */
@Composable
internal fun ReportCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    CfoCard {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm), content = content)
    }
}

/**
 * One figure on its own line: a colour key, its name, and the amount at the trailing edge.
 * Why:    amounts that share a right edge can be compared by eye; three in one sentence cannot. The
 *         dot replaces the chart's separate legend, so the key sits beside its number. The name is
 *         always written, so colour never carries the meaning alone (P-02).
 * Result: a rule, then the row; TalkBack reads the name and amount as one item. The amount masks
 *         itself under Hide amounts.
 * Input:  [label]; [amount]; [swatch] — the colour this figure has in the chart above.
 * Output: none. Changelog: 2026-12-21 — Created.
 *            2026-12-27 — An amount too wide to sit beside its name goes under it; at 200% font it
 *            took the row and the name broke letter by letter. Tabular figures, so columns align.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LedgerRow(
    label: String,
    amount: Money,
    swatch: Color,
) {
    Column {
        HorizontalDivider(thickness = CfoDimens.hairline, color = MaterialTheme.colorScheme.outlineVariant)
        FlowRow(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = CfoDimens.spaceSm)
                    .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.padding(end = CfoDimens.spaceSm),
                horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(CfoDimens.spaceSm).background(swatch, CircleShape))
                Text(text = label, style = MaterialTheme.typography.bodyMedium)
            }
            CfoAmountText(amount = amount, showSign = false, style = MaterialTheme.typography.titleSmall.asAmount())
        }
    }
}
