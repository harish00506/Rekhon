package com.aicfo.feature.accounts

import com.aicfo.core.model.Money
import com.aicfo.core.model.MoneyFormatter
import com.aicfo.core.model.Quantity

/** A field of the holding itself that can be wrong. Changelog: 2026-12-27 — Created. */
internal enum class HoldingField { NAME, UNIT_PRICE, PRICED_ON }

/** A field of one purchase or sale that can be wrong. Changelog: 2026-12-27 — Created. */
internal enum class LotField { DAY, UNITS, AMOUNT }

/**
 * Every problem with the holding's own fields, in the order they appear.
 * Why:    a refused Save turned the name red whatever was wrong and said nothing, so a price with no day
 *         looked like a bad name. The account editor already names each field's problem.
 * Result: empty when the holding can be saved. A price and its day come together or not at all.
 * Input:  the receiver. Output: an ordered map. Changelog: 2026-12-27 — Created.
 */
internal fun HoldingEditorState.holdingProblems(): Map<HoldingField, FieldProblem> {
    val hasPrice = unitPrice.isNotBlank()
    val hasDay = pricedOn.isNotBlank()
    return buildMap {
        if (name.isBlank()) put(HoldingField.NAME, FieldProblem.MISSING)
        if (hasPrice && !isPositiveAmount(unitPrice)) put(HoldingField.UNIT_PRICE, FieldProblem.AMOUNT)
        if (hasDay && !hasPrice) put(HoldingField.UNIT_PRICE, FieldProblem.MISSING)
        if (hasPrice && !hasDay) put(HoldingField.PRICED_ON, FieldProblem.MISSING)
    }
}

/**
 * Every problem with one purchase or sale, in the order its fields appear.
 * Why:    a refused lot marked the date of every lot, whichever field of whichever lot was wrong.
 * Result: empty when the lot can be saved. Blank units are fine: a dividend has none.
 * Input:  the receiver. Output: an ordered map. Changelog: 2026-12-27 — Created.
 */
internal fun LotEditorState.lotProblems(): Map<LotField, FieldProblem> =
    buildMap {
        if (day.isBlank()) put(LotField.DAY, FieldProblem.MISSING)
        val quantity = units.toQuantityOrNull()
        if (units.isNotBlank() && (quantity == null || quantity < Quantity.ZERO)) {
            put(LotField.UNITS, FieldProblem.AMOUNT)
        }
        if (amount.isBlank()) {
            put(LotField.AMOUNT, FieldProblem.MISSING)
        } else if (!isPositiveAmount(amount)) {
            put(LotField.AMOUNT, FieldProblem.AMOUNT)
        }
    }

/** Result: whether [text] is an amount above zero. Input: [text]. Output: [Boolean]. */
internal fun isPositiveAmount(text: String): Boolean = MoneyFormatter.parse(text)?.let { it > Money.ZERO } ?: false
