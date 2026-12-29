package com.aicfo.feature.chat

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.aicfo.core.designsystem.component.CfoAmountLine
import com.aicfo.core.designsystem.component.CfoStatusPill
import com.aicfo.core.designsystem.component.CfoStepSlider
import com.aicfo.core.designsystem.component.CfoTone
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.model.Money
import com.aicfo.data.repository.ChatCard
import com.aicfo.data.repository.ChatCardChange
import com.aicfo.domain.engines.purchase.PurchasePriceSteps
import com.aicfo.domain.engines.purchase.PurchaseVerdictCard
import com.aicfo.domain.engines.purchase.Verdict

/**
 * The same purchase at another price (§13).
 * Why:    "not now" is a dead end; "at what price would it be fine?" is a decision. A verdict stands only
 *         under the price it was given for: "Comfortable" from a lower price would be wrong advice.
 * Result: the price slider, then the verdict and what is left; while the price is being checked it says
 *         so, and after a failed check only the card's error is left.
 * Input:  [live] — how the last check went; [card] — its purchase; [onChange]. Output: none.
 * Changelog: 2026-12-28 — Created.
 *            2026-12-29 — Never an old verdict under a new price; a new one is announced.
 *            2026-12-29 — Nor a verdict judged against an older emergency fund.
 */
@Composable
internal fun ColumnScope.PurchaseCard(
    live: LiveCard,
    card: ChatCard.Purchase,
    onChange: (ChatCardChange) -> Unit,
) {
    CardTitle(stringResource(R.string.chat_purchase_title))
    CfoStepSlider(
        label = stringResource(R.string.chat_purchase_price),
        valueText = maskedAmount(card.price),
        step = card.step,
        range = PurchasePriceSteps.RANGE,
        onStep = { onChange(ChatCardChange.PriceStep(it)) },
    )
    when {
        card.isJudged && !live.isOutdated -> PriceAnswer(card.verdict)
        !live.hasFailed -> Quiet(stringResource(R.string.chat_purchase_checking))
    }
}

/** AI-PA's answer for the price above it, read out when it changes. Input: [answer]. Output: none. */
@Composable
private fun PriceAnswer(answer: PurchaseVerdictCard) {
    val left = answer.impact.liquidAfter
    VerdictPill(answer.verdict)
    CfoAmountLine(
        label = stringResource(if (left < Money.ZERO) R.string.chat_purchase_short else R.string.chat_purchase_left),
        value = maskedAmount(if (left < Money.ZERO) Money(-left.minor) else left),
        modifier = Modifier.announced(),
        isTotal = true,
    )
    answer.alternatives.comfortablePrice?.let {
        CfoAmountLine(stringResource(R.string.chat_purchase_comfortable), maskedAmount(it))
    }
}

/** AI-PA's verdict in words and a tone. Input: [verdict]. Output: none. */
@Composable
private fun VerdictPill(verdict: Verdict) {
    val (words, tone) =
        when (verdict) {
            Verdict.COMFORTABLE -> R.string.chat_verdict_comfortable to CfoTone.ACCENT
            Verdict.STRETCH -> R.string.chat_verdict_stretch to CfoTone.WARNING
            Verdict.NOT_NOW -> R.string.chat_verdict_not_now to CfoTone.NEGATIVE
        }
    CfoStatusPill(stringResource(words), tone, Modifier.announced())
}

/**
 * Lets a screen reader say this text when it changes, after what it is saying now.
 * Input: the receiver. Output: [Modifier]. Changelog: 2026-12-29 — Created.
 */
internal fun Modifier.announced(): Modifier = semantics { liveRegion = LiveRegionMode.Polite }
