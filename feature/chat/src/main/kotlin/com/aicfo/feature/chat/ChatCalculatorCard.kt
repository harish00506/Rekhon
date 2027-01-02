package com.aicfo.feature.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.aicfo.core.designsystem.component.CfoAmountField
import com.aicfo.core.designsystem.component.CfoAmountLine
import com.aicfo.core.designsystem.component.CfoChipLabel
import com.aicfo.core.designsystem.component.CfoHeadlineAmountText
import com.aicfo.core.designsystem.component.CfoProgressBar
import com.aicfo.core.designsystem.component.CfoStepSlider
import com.aicfo.core.designsystem.component.CfoWorking
import com.aicfo.core.designsystem.component.asAmount
import com.aicfo.core.designsystem.component.maskedAmount
import com.aicfo.core.designsystem.component.maskedWholeAmount
import com.aicfo.core.designsystem.component.proportionOf
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.RateFormatter
import com.aicfo.data.repository.ChatCard
import com.aicfo.data.repository.ChatCardChange
import com.aicfo.data.repository.ChatCardChange.Calculation
import com.aicfo.domain.engines.calculator.CalculatorAnswer
import com.aicfo.domain.engines.calculator.CalculatorSteps
import com.aicfo.domain.engines.calculator.CalculatorTerms

/**
 * A calculator under an answer (ADR-0099; P-02, P-03).
 *
 * Why:  "a bond at 5%" is rarely the only case a person wants; changing one number is quicker here than
 *       asking again. The card sends what was typed or a slider's step, and AI-CALC answers.
 * Result: the one figure, what it is made of, then the numbers to change. An answer to older numbers is
 *         never shown; its space is kept, so the field being typed in does not jump.
 * Input:  [card]; [onChange]. Output: none. Changelog: 2027-01-02 — Created.
 */
@Composable
internal fun ColumnScope.CalculatorCard(
    card: ChatCard.Calculator,
    onChange: (ChatCardChange) -> Unit,
) {
    val words = CalculatorLabels.of(card.terms.kind)
    CardTitle(stringResource(words.title))
    card.answer?.let { Answer(it, isCurrent = it == card.current) }
    Amounts(card, onChange)
    Sliders(card.terms, onChange)
    Quiet(stringResource(words.note))
    Quiet(stringResource(R.string.chat_calc_estimate))
    card.current?.let { Workings(it) }
    OtherCalculators(card.terms.kind, onChange)
}

/**
 * The headline, its two parts as one bar, and the further figures.
 * Result: drawn and read out only when [isCurrent]; otherwise empty space of the same size.
 * Input:  [answer]; [isCurrent] — it answers the numbers on the card. Output: none.
 */
@Composable
private fun Answer(
    answer: CalculatorAnswer,
    isCurrent: Boolean,
) = Column(
    modifier = if (isCurrent) Modifier else Modifier.alpha(0f).clearAndSetSemantics {},
    verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
) {
    val putIn = answer.putIn.amount
    val whole = putIn + answer.gained.amount
    Quiet(stringResource(CalculatorLabels.of(answer.headline.part)))
    CfoHeadlineAmountText(
        amount = answer.headline.amount,
        modifier = Modifier.announced(),
        style = MaterialTheme.typography.headlineMedium.asAmount(),
    )
    CfoProgressBar(
        fraction = proportionOf(putIn, whole),
        contentDescription =
            stringResource(
                R.string.chat_calc_bar,
                stringResource(CalculatorLabels.of(answer.putIn.part)),
                maskedAmount(putIn),
                maskedAmount(whole),
            ),
    )
    (listOf(answer.putIn, answer.gained) + answer.extras).forEach { line ->
        CfoAmountLine(stringResource(CalculatorLabels.of(line.part)), maskedAmount(line.amount))
    }
}

/** The amount, and for a goal what is saved already. Input: [card]; [onChange]. Output: none. */
@Composable
private fun Amounts(
    card: ChatCard.Calculator,
    onChange: (ChatCardChange) -> Unit,
) {
    val limits = ChatCard.Calculator.LIMITS
    val problem =
        stringResource(
            R.string.chat_calc_amount_limits,
            maskedWholeAmount(limits.minAmount),
            maskedWholeAmount(limits.maxAmount),
        )
    CfoAmountField(
        value = card.amountText,
        label = stringResource(CalculatorLabels.of(card.terms.kind).amount),
        onValueChange = { onChange(Calculation.Amount(it)) },
        error = problem.takeUnless { card.isAmountUsable },
        wholeRupees = true,
    )
    if (card.terms.kind == CalculatorKind.SAVINGS_GOAL) {
        CfoAmountField(
            value = card.savedText,
            label = stringResource(R.string.chat_calc_saved),
            onValueChange = { onChange(Calculation.Saved(it)) },
            error = problem.takeUnless { card.isSavedUsable },
            wholeRupees = true,
        )
    }
}

/** The rate, for a bond the rate of new bonds, and the time. Input: [terms]; [onChange]. Output: none. */
@Composable
private fun Sliders(
    terms: CalculatorTerms,
    onChange: (ChatCardChange) -> Unit,
) {
    RateSlider(CalculatorLabels.of(terms.kind).rate, terms.rateBps) { onChange(Calculation.Rate(it)) }
    if (terms.kind == CalculatorKind.BOND) {
        RateSlider(R.string.chat_calc_new_bonds, terms.newBondRateBps) { onChange(Calculation.MarketRate(it)) }
    }
    CfoStepSlider(
        label = stringResource(R.string.chat_calc_time),
        valueText = lasting(terms.months),
        step = CalculatorSteps.stepOfMonths(terms.months),
        range = CalculatorSteps.TERMS,
        onStep = { onChange(Calculation.Time(it)) },
    )
}

/** Input: [label]; [rateBps] — shown exactly, whatever stop the knob is at; [onStep]. Output: none. */
@Composable
private fun RateSlider(
    label: Int,
    rateBps: Int,
    onStep: (Int) -> Unit,
) = CfoStepSlider(
    label = stringResource(label),
    valueText = stringResource(R.string.chat_calc_a_year, RateFormatter.percent(rateBps)),
    step = CalculatorSteps.stepOfRate(rateBps),
    range = CalculatorSteps.RATES,
    onStep = onStep,
)

/** Result: "5 years", "18 months". Input: [months]. Output: [String]. */
@Composable
private fun lasting(months: Int): String =
    if (months % MONTHS_PER_YEAR == 0) {
        pluralStringResource(R.plurals.chat_calc_years, months / MONTHS_PER_YEAR, months / MONTHS_PER_YEAR)
    } else {
        pluralStringResource(R.plurals.chat_months, months, months)
    }

/** Every year on the way, and the method with its source, each one tap away (P-02). Input: [answer]. */
@Composable
private fun Workings(answer: CalculatorAnswer) {
    CfoWorking(label = stringResource(R.string.chat_calc_by_year)) {
        Quiet(
            stringResource(
                R.string.chat_calc_two_parts,
                stringResource(CalculatorLabels.of(answer.putIn.part)),
                stringResource(CalculatorLabels.of(answer.gained.part)),
            ),
        )
        answer.years.forEach { year ->
            CfoAmountLine(
                lasting(year.months),
                stringResource(
                    R.string.chat_calc_two_parts,
                    maskedWholeAmount(year.putIn),
                    maskedWholeAmount(year.gained),
                ),
            )
        }
    }
    CfoWorking {
        Quiet(stringResource(CalculatorLabels.of(answer.terms.kind).method))
        answer.provenance.evidence.forEach {
            Quiet(
                stringResource(R.string.chat_calc_source, it.ruleId, it.ruleVersion),
            )
        }
    }
}

/** The other calculators, folded away. Input: [open] — this one; [onChange]. Output: none. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OtherCalculators(
    open: CalculatorKind,
    onChange: (ChatCardChange) -> Unit,
) = CfoWorking(label = stringResource(R.string.chat_calc_others)) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
        CalculatorKind.entries.filter { it != open }.forEach { kind ->
            SuggestionChip(
                onClick = { onChange(Calculation.Kind(kind)) },
                label = { CfoChipLabel(stringResource(CalculatorLabels.of(kind).title)) },
            )
        }
    }
}

private const val MONTHS_PER_YEAR = 12
