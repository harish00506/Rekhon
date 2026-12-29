package com.aicfo.feature.emergencyfund

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.aicfo.core.designsystem.component.CfoCard
import com.aicfo.core.designsystem.component.CfoSecondaryButton
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.domain.engines.emergencyfund.EmergencyFundPlan

/**
 * §10.1's "every number links to its evidence", as a drawer.
 *
 * Why:    collapsed by default so the headline leads, but present on every state — including
 *         `UNKNOWN`, where **the evidence is the whole answer**: the user needs to know what is
 *         missing, not merely that something is.
 * Result: the composition. Input: [plan]; [isOpen]; [onEvent]. Output: none.
 */
@Composable
internal fun EvidenceSection(
    plan: EmergencyFundPlan,
    isOpen: Boolean,
    onEvent: (EmergencyFundEvent) -> Unit,
) {
    CfoSecondaryButton(
        text = stringResource(if (isOpen) R.string.emf_evidence_hide else R.string.emf_evidence_show),
        onClick = { onEvent(EmergencyFundEvent.ToggleEvidence) },
    )
    if (!isOpen) return
    CfoCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            Text(
                text = stringResource(R.string.emf_evidence_essentials, plan.essentialsText()),
                style = MaterialTheme.typography.bodyMedium,
            )
            CoverInTheWorking(plan)
            Text(
                text =
                    pluralStringResource(
                        R.plurals.emf_evidence_multiplier,
                        plan.multiplierMonths,
                        plan.multiplierMonths,
                        plan.multiplierReason(),
                    ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(text = plan.essentialsCountedText(), style = MaterialTheme.typography.bodyMedium)
            Text(text = plan.liquidText(), style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(R.string.emf_evidence_liquid_note),
                style = MaterialTheme.typography.bodySmall,
            )
            // The rules moved here from the card above: they are part of the working, and the card
            // read as small print without them (UI audit 2026-12-03: "text heavy").
            Text(
                text = stringResource(R.string.emf_rule),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * The month the target is built from, when it is more than needs.
 *
 * Why:    needs times the months no longer gives the target once bills, wants or investments are
 *         counted, and a working that does not add up is worse than none (P-02, ADR-0094).
 * Result: one line, or nothing when needs are the whole month. Input: [plan]. Output: none.
 * Changelog: 2026-12-29 — Created.
 */
@Composable
private fun CoverInTheWorking(plan: EmergencyFundPlan) {
    val month = plan.monthlyEssentials?.takeIf { it != plan.needs } ?: return
    Text(
        text = stringResource(R.string.emf_evidence_cover, maskedAmount(month)),
        style = MaterialTheme.typography.bodyMedium,
    )
}

/**
 * Result: the essentials figure and where it came from. Input: the receiver. Output: [String].
 * Changelog: 2026-12-03 — UI audit: the figure is masked under "Hide amounts".
 *            2026-12-28 — The needs figure, not the whole month of cover (ADR-0094).
 */
@Composable
private fun EmergencyFundPlan.essentialsText(): String {
    val basis = stringResource(EmergencyFundLabels.essentialsBasis(essentialsBasis))
    val amount = needs?.let { maskedAmount(it) }
    return if (amount == null) basis else "$amount — $basis"
}

/**
 * Why M came out as it did.
 *
 * Why:    §10.1's multiplier is the least obvious number on the screen, and a bare "held for 7
 *         months" invites the reasonable question "why seven?". Naming the volatility bump — or
 *         saying plainly that nothing was added, and whether that is because the income is steady or
 *         because there is too little of it to tell — is the difference between a figure and an
 *         explanation (P-02).
 * Result: the clause after "6 to start with". Input: the receiver. Output: [String].
 */
@Composable
private fun EmergencyFundPlan.multiplierReason(): String {
    val bump = multiplierMonths - BASE_MONTHS
    val reason =
        when {
            incomeCvBps == null -> stringResource(R.string.emf_multiplier_unmeasured)
            bump <= 0 -> stringResource(R.string.emf_multiplier_steady)
            else -> stringResource(R.string.emf_multiplier_bumped, bump)
        }
    return if (multiplierWasClamped) {
        "$reason, ${stringResource(R.string.emf_multiplier_clamped)}"
    } else {
        reason
    }
}

/**
 * What counted as essential, in the user's words rather than the domain's.
 *
 * Why:    the evidence list carries §8.3's `NEED` **nature**, not category names, and rendering it
 *         raw put **"Counted as essential: NEED"** on the screen — a domain token the user has met
 *         nowhere else in the app. Found by running it; no assertion about a figure could have.
 * Result: the sentence. Input: the receiver. Output: [String].
 */
@Composable
private fun EmergencyFundPlan.essentialsCountedText(): String {
    // `map`, not `joinToString`: `map` is inline, so `stringResource` is still called from a
    // composable scope. `joinToString`'s transform is not, and will not compile.
    val named =
        essentialCategoryNames.map { name ->
            EmergencyFundLabels.essentialCategory(name)?.let { stringResource(it) } ?: name
        }
    return stringResource(R.string.emf_evidence_categories, named.joinToString())
}

/** Result: which accounts counted, or that none did. Input: the receiver. Output: [String]. */
@Composable
private fun EmergencyFundPlan.liquidText(): String =
    if (liquidAccountNames.isEmpty()) {
        stringResource(R.string.emf_evidence_liquid, stringResource(R.string.emf_evidence_liquid_none))
    } else {
        stringResource(R.string.emf_evidence_liquid, liquidAccountNames.joinToString())
    }

/** `RULE-EMF-MULT.base_months`, so the drawer can name the bump rather than only the total. */
private const val BASE_MONTHS = 6
