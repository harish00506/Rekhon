package com.aicfo.feature.owned

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.component.CfoMenuItem
import com.aicfo.core.designsystem.component.CfoOverflowMenu
import com.aicfo.core.designsystem.component.CfoStatusPill
import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.core.designsystem.component.maskedWholeAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.DateFormatter
import com.aicfo.domain.engines.ownership.RenewalAssessment
import com.aicfo.domain.engines.ownership.types.RenewalStage

/**
 * One yearly renewal, such as a website domain (ADR-0090).
 *
 * Why:  "I renewed it" is offered only once it is due, and names the date it will move to, so one
 *       early tap cannot silently skip a year.
 * Input:  [answer]; [actions]. Output: the card. Changelog: 2026-12-23 — Created for ADR-0090.
 */
@Composable
internal fun RenewalCard(
    answer: RenewalAssessment,
    actions: OwnedActions,
) {
    val renewal = answer.renewal
    CfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            RenewalHeader(answer, actions)
            when (answer.stage) {
                RenewalStage.OVERDUE -> CfoStatusPill(stringResource(R.string.owned_pill_overdue), CfoTone.NEGATIVE)
                RenewalStage.DUE_SOON -> CfoStatusPill(stringResource(R.string.owned_pill_due), CfoTone.WARNING)
                RenewalStage.LATER -> Unit
            }
            Text(renewalLine(answer), style = MaterialTheme.typography.bodyLarge)
            if (answer.stage != RenewalStage.LATER) {
                TextButton(onClick = { actions.onEvent(OwnedEvent.MarkRenewed(renewal.id)) }) {
                    Text(stringResource(R.string.owned_mark_renewed, DateFormatter.day(answer.nextDueIsoDate)))
                }
            }
        }
    }
}

/** The name, the kind and the yearly price, and the ⋮ menu. Input: [answer]; [actions]. */
@Composable
private fun RenewalHeader(
    answer: RenewalAssessment,
    actions: OwnedActions,
) {
    val renewal = answer.renewal
    val kind = stringResource(renewal.kind.label())
    val cost = renewal.cost?.let { stringResource(R.string.owned_per_year, maskedWholeAmount(it)) }
    val question =
        RemovalQuestion(
            title = stringResource(R.string.owned_remove_title, renewal.label),
            body = stringResource(R.string.owned_renewal_remove_body),
            event = OwnedEvent.RemoveRenewal(renewal.id),
        )
    CfoListRow(
        title = renewal.label,
        supporting = listOfNotNull(kind, cost).joinToString(" · "),
        leadingIcon = CfoIcons.Plan,
        trailing = {
            CfoOverflowMenu(
                items =
                    listOf(
                        CfoMenuItem(stringResource(R.string.owned_edit)) {
                            actions.onEvent(OwnedEvent.Open(OwnedForm.of(renewal)))
                        },
                        CfoMenuItem(stringResource(R.string.owned_remove)) { actions.confirm(question) },
                    ),
                contentDescription = stringResource(R.string.owned_more_actions, renewal.label),
            )
        },
    )
}
