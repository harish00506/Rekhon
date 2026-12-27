package com.aicfo.feature.accounts

import com.aicfo.core.model.LotKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * What a refused holding says, field by field (design skill pass 2026-12-27; §11, P-03).
 *
 * Why:    Save used to turn the holding's name red whatever was wrong. These pin each refusal to the field
 *         that caused it, and to the rule the save itself uses.
 * What:   the holding's own fields, then one purchase or sale.
 * Result: a rule changed on one side only fails here.
 * Changelog: 2026-12-27 — Created.
 */
class HoldingEditorValidationTest {
    /** Input: a name alone. Output: nothing wrong; "not valued yet" is a supported state. */
    @Test
    fun `a named holding with no price can be saved`() {
        val typed = HoldingEditorState(name = "Gold bond")

        assertEquals(emptyMap<HoldingField, FieldProblem>(), typed.holdingProblems())
        assertNotNull(typed.toDraft("account:1"))
    }

    /** Input: a blank name, a price with no day, and a day with no price. Output: one named field each. */
    @Test
    fun `a missing value is reported on the field that is missing`() {
        val named = HoldingEditorState(name = "Gold bond")

        assertEquals(mapOf(HoldingField.NAME to FieldProblem.MISSING), HoldingEditorState(name = " ").holdingProblems())
        assertEquals(
            mapOf(HoldingField.PRICED_ON to FieldProblem.MISSING),
            named.copy(unitPrice = "82.50").holdingProblems(),
        )
        assertEquals(
            mapOf(HoldingField.UNIT_PRICE to FieldProblem.MISSING),
            named.copy(pricedOn = DAY).holdingProblems(),
        )
    }

    /** Input: prices that are zero, negative or not a number. Output: each refused on the price. */
    @Test
    fun `a price that is not an amount above zero is reported on the price`() {
        listOf("0", "-5", "1.234", "abc").forEach { price ->
            val typed = HoldingEditorState(name = "Gold bond", unitPrice = price, pricedOn = DAY)

            assertEquals(price, mapOf(HoldingField.UNIT_PRICE to FieldProblem.AMOUNT), typed.holdingProblems())
            assertNull(price, typed.toDraft("account:1"))
        }
    }

    /** Input: a dividend with no units. Output: nothing wrong. */
    @Test
    fun `a dividend needs no units`() {
        val lot = LotEditorState(kind = LotKind.INCOME, day = DAY, amount = "500")

        assertEquals(emptyMap<LotField, FieldProblem>(), lot.lotProblems())
        assertNotNull(lot.toDraftOrNull())
    }

    /** Input: an untouched lot. Output: the day and the amount, and not the units. */
    @Test
    fun `an empty lot is missing its day and its amount`() {
        val problems = LotEditorState().lotProblems()

        assertEquals(mapOf(LotField.DAY to FieldProblem.MISSING, LotField.AMOUNT to FieldProblem.MISSING), problems)
    }

    /** Input: bad units, then a bad amount. Output: only that field each time, and no draft. */
    @Test
    fun `a lot reports the one field that is wrong`() {
        val lot = LotEditorState(day = DAY, units = "10", amount = "1000")

        listOf("ten", "-1").forEach { units ->
            assertEquals(units, mapOf(LotField.UNITS to FieldProblem.AMOUNT), lot.copy(units = units).lotProblems())
            assertNull(units, lot.copy(units = units).toDraftOrNull())
        }
        assertEquals(mapOf(LotField.AMOUNT to FieldProblem.AMOUNT), lot.copy(amount = "0").lotProblems())
    }

    private companion object {
        /** Any valid day. */
        const val DAY = "2026-08-24"
    }
}
