package com.aicfo.domain.engines.chat

import com.aicfo.core.common.Ok
import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Reading a purchase out of a typed question (ADR-0089; §13, MNY-001).
 *
 * Why:  a misread price is a wrong verdict with correct arithmetic behind it, which no later check
 *       can catch. Changelog: 2026-12-22 — Created for ADR-0089.
 */
class PurchaseQuestionTest {
    @Test
    fun `a price is read however a person types it`() {
        mapOf(
            "can i afford a phone for 45000" to 45_000_00L,
            "Can I afford a phone for ₹45,000?" to 45_000_00L,
            "can i afford a tv at Rs. 1,23,456.78" to 1_23_456_78L,
            "can i afford shoes for rs 2500" to 2_500_00L,
            "can i afford shoes for Rs.2500" to 2_500_00L,
            "can i afford shoes for Rs2500" to 2_500_00L,
            "can i afford shoes for 2500rs" to 2_500_00L,
            "can i afford lunch for 80 rupees" to 80_00L,
            "can i afford a phone for 45000." to 45_000_00L,
            "can i afford a phone for 45k" to 45_000_00L,
            "can i afford a bike for 1.5 lakh" to 1_50_000_00L,
            "should i buy a car for 8 lakhs?" to 8_00_000_00L,
            "can i afford a flat for 1.25 crore" to 1_25_00_000_00L,
            "is a ₹99 pen worth it" to 99_00L,
            "can i afford a phone for $1,299.50?" to 1_299_50L,
            "can i afford lunch for 15 dollars" to 15_00L,
            "can i afford a laptop for usd 900" to 900_00L,
        ).forEach { (question, paise) ->
            assertEquals(question, Money(paise), PurchaseQuestion.price(question))
        }
    }

    @Test
    fun `a model number is not the price when a price is given`() {
        assertEquals(Money(80_000_00L), PurchaseQuestion.price("can i afford an iphone 15 for ₹80,000"))
        assertEquals(Money(5_00_000_00L), PurchaseQuestion.price("can i afford a 2026 swift for 5 lakh"))
        assertEquals(Money(60_000_00L), PurchaseQuestion.price("can i afford an s24 256gb for 60000"))
    }

    @Test
    fun `no price is no price, not a guess`() {
        listOf(
            "can i afford this?",
            "can i afford an iphone 15",
            "can i afford a 256gb phone",
            "can i afford an s2400",
            "can i afford 2 tickets",
            "can i afford a phone for ₹0",
            "can i afford it for 99999999999999999999",
            "",
        ).forEach { assertNull(it, PurchaseQuestion.price(it)) }
    }

    @Test
    fun `the item is what was named`() {
        mapOf(
            "Can I afford a phone for 45000?" to "phone",
            "can i afford an iPhone 15 for ₹80,000" to "iPhone 15",
            "should i buy the red bike at 90k" to "red bike",
            "can i afford a phone for 45000 next month" to "phone",
            "can i afford to buy a TV ₹30,000" to "TV",
        ).forEach { (question, item) -> assertEquals(question, item, PurchaseQuestion.item(question)) }
    }

    @Test
    fun `an unnamed item falls back to the question, never to blank`() {
        assertEquals("can i afford this for 500?", PurchaseQuestion.item("can i afford this for 500?"))
        assertTrue(PurchaseQuestion.item("is it worth it at 500").isNotBlank())
    }

    @Test
    fun `the plan carries the item and the price in paise`() {
        val call = plan("Can I afford a phone for 45000?").calls.single()

        assertEquals(ToolName.PURCHASE_CHECK, call.tool)
        assertEquals(mapOf(ToolCall.ITEM to "phone", ToolCall.PRICE to "4500000"), call.arguments)
    }

    @Test
    fun `a purchase question with no price asks for one and reads nothing`() {
        val plan = plan("can i afford this?")

        assertEquals(RefusalReason.NEEDS_PRICE, plan.refusal)
        assertTrue(plan.calls.isEmpty())
        assertTrue("the chips survive a refusal", plan.chips.isNotEmpty())
    }

    @Test
    fun `affording a car does not also ask the vehicle tool`() {
        // Found while building ADR-0089: "car" matches VEHICLE, and with no vehicle recorded that
        // second tool failed the whole answer.
        assertEquals(listOf(ToolName.PURCHASE_CHECK), plan("can i afford a car for 5 lakh").calls.map { it.tool })
    }

    private fun plan(text: String): ChatPlan = (ChatEngineFactory.create().plan(ChatRequest(text, 0L)) as Ok).value
}
