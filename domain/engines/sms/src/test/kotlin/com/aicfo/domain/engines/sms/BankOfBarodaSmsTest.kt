package com.aicfo.domain.engines.sms

import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Money
import com.aicfo.core.model.SmsMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bank of Baroda's alert layouts, read the way the owner's real inbox showed they must be.
 *
 * Why:  on 2026-12-09 the owner's phone held 2,884 BOB alerts and engine 1.0 made a draft from only
 *       1,110. "Rs.X transferred from A/c ...1234" (1,291 alerts) and "Rs.X Dr. from A/C … Cr. to"
 *       (463) were refused outright, BOB's "Avlbl Amt"/"AvlBal" figures were read as a second
 *       amount, the `...1234` account mask was never read, and credits never named the payer.
 * What: one test per layout, plus the refusals that must survive the new keywords.
 * Result: RULE-SMS-PARSE 1.1 and engine 1.1 are pinned against every BOB layout seen.
 * Changelog: 2026-12-09 — Created.
 *
 * **Every message here is invented**: the wording is BOB's, and every amount, account tail,
 * reference, VPA and name is made up. Nothing here came from a person's phone (P-01).
 */
class BankOfBarodaSmsTest {
    private val engine = SmsEngineFactory.create()

    /** Input: BOB's commonest debit. Output: a confident debit with the `...` account tail. */
    @Test
    fun `transferred from A-c is a debit`() {
        val draft =
            parse(
                "Rs.250 transferred from A/c ...4821 to:UPI/600011112222. Total Bal:Rs.10450.75CR. " +
                    "Avlbl Amt:Rs.10450.75(05-12-2026 18:20:11) - Bank of Baroda",
            )!!

        assertEquals(SmsDirection.DEBIT, draft.direction)
        assertEquals(Money(25_000L), draft.amount)
        assertEquals("4821", draft.accountTail)
        assertNull("UPI and a reference number are not a payee", draft.counterparty)
        assertTrue("the balance and Avlbl Amt are not second amounts", draft.provenance.confidenceBps!! >= CONFIDENT)
    }

    /** Input: BOB's `Dr.`/`Cr.` layout. Output: a debit to the VPA, kept whole across its dots. */
    @Test
    fun `Dr from A-C and Cr to a VPA is a debit to that VPA`() {
        val draft =
            parse(
                "Rs.120.50 Dr. from A/C XXXXXX4821 and Cr. to paytm.s1a2b3@pty. Ref:600011113333. " +
                    "AvlBal:Rs5320.10(2026:12:05 09:15:42). Not you? Call 18005700/5000-BOB",
            )!!

        assertEquals(SmsDirection.DEBIT, draft.direction)
        assertEquals(Money(12_050L), draft.amount)
        assertEquals("4821", draft.accountTail)
        assertEquals("paytm.s1a2b3@pty", draft.counterparty)
        assertTrue("AvlBal is a balance label", draft.provenance.confidenceBps!! >= CONFIDENT)
    }

    /** Input: the `debited … credited to` layout 1.0 already read. Output: unchanged. */
    @Test
    fun `debited from A-C and credited to a VPA is still a debit`() {
        val draft =
            parse(
                "Rs 75.00 debited from A/C XXXXXX4821 and credited to shopqr12ab@paytm UPI Ref:600011114444. " +
                    "Not you? Call 18005700 -BOB",
            )!!

        assertEquals(SmsDirection.DEBIT, draft.direction)
        assertEquals(Money(7_500L), draft.amount)
        assertEquals("shopqr12ab@paytm", draft.counterparty)
    }

    /** Input: a NEFT credit. Output: a confident credit naming the payer after `by`. */
    @Test
    fun `a NEFT credit names the payer after by`() {
        val draft =
            parse(
                "Rs.15000 Credited to A/c ...4821 thru NEFT UTR ABCD0123456789 by ACME TRADERS. " +
                    "Total Bal:Rs.25450.75CR. Avlbl Amt:Rs.25450.75(05-12-2026 11:02:09) - Bank of Baroda",
            )!!

        assertEquals(SmsDirection.CREDIT, draft.direction)
        assertEquals(Money(1_500_000L), draft.amount)
        assertEquals("ACME TRADERS", draft.counterparty)
        assertEquals("4821", draft.accountTail)
        assertTrue(draft.provenance.confidenceBps!! >= CONFIDENT)
    }

    /** Input: an ACH dividend credit. Output: the payer, with the `ACHCR/` channel prefix dropped. */
    @Test
    fun `an ACH credit names the payer past the channel prefix`() {
        val draft =
            parse(
                "Rs.42 Credited to A/c ...4821 from:ACHCR/EXAMPLE LTD. Total Bal:Rs.1042.00CR. " +
                    "Avlbl Amt:Rs.1042.00(05-12-2026 07:30:00) - Bank of Baroda",
            )!!

        assertEquals(SmsDirection.CREDIT, draft.direction)
        assertEquals("EXAMPLE LTD", draft.counterparty)
    }

    /** Input: "by UPI Ref No". Output: a credit with no payee, never the word `UPI`. */
    @Test
    fun `by UPI Ref is not a payee`() {
        val draft =
            parse(
                "Dear BOB UPI User: Your account is credited with INR 300.00 on 2026-12-05 10:11:12 AM " +
                    "by UPI Ref No 600011115555; AvlBal: Rs4300.00 - BOB",
            )!!

        assertEquals(SmsDirection.CREDIT, draft.direction)
        assertEquals(Money(30_000L), draft.amount)
        assertNull(draft.counterparty)
    }

    /**
     * Input:  a credit whose own amount carries no currency mark; only the balance does.
     * Output: no draft. 1.0 booked the balance as the amount here; refusing costs one manual
     *         entry, which RULE-SMS-PARSE prefers to an invented figure.
     */
    @Test
    fun `an unmarked amount beside a marked balance is refused, not booked as the balance`() {
        assertNull(
            parse(
                "Dear BOB UPI User: Your account is credited with 300.00 on 2026-12-05 10:11:12 AM " +
                    "by UPI Ref No 600011115555 AvlBal:Rs 4300.00 - BOB",
            ),
        )
    }

    /** Input: a mandate reminder and a mandate notice. Output: neither is a transaction. */
    @Test
    fun `mandate messages are not transactions`() {
        assertNull(
            parse(
                "For upcoming mandate set for 2026-12-10 09:00:00 AM ,your A/C will be debited with 129.00 " +
                    "towards Example Media for the EXAMPLE, RRN 600011116666 -BOB",
            ),
        )
        assertNull(
            parse(
                "You have successfully created a mandate on Example Media for a frequency of ASPRESENTED " +
                    "starting from 2026-12-05 09:00:00 AM for amount 129.00 -BOB",
            ),
        )
    }

    /**
     * Input:  an alert with an account, a real amount and no direction word, where `dr.` and `cr.`
     *         appear only inside other words (`addr.`, `acr.`).
     * Output: no draft: the new keywords match whole words only.
     */
    @Test
    fun `dr and cr only count as whole words`() {
        assertNull(parse("Updated addr. for A/c XX4821. Fee Rs.50 waived under the acr. scheme."))
    }

    /** Result: the draft, or `null` when refused. Input: [body]. Output: `SmsDraftFields?`. */
    private fun parse(body: String): SmsDraftFields? {
        val result: Result<SmsDraftFields?, *> =
            engine.parse(
                SmsInput(
                    message = SmsMessage(id = 1L, sender = "VM-BOBTXN", body = body, receivedAtUtcMillis = AT),
                    receivedOnIsoDate = "2026-12-05",
                    nowUtcMillis = AT,
                ),
            )
        assertTrue("the parser failed on a message it should have judged: $result", result is Ok)
        return (result as Ok).value
    }

    private companion object {
        const val AT = 1_796_000_000_000L
        val CONFIDENT = SmsRules().lowConfidenceBps
    }
}
