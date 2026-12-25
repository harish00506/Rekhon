package com.aicfo.feature.accounts

import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Money
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * When an account's balance is a problem worth red (2026-12-25).
 * Why:    a card or a loan is below zero by nature; only an account that should hold money is not.
 * Result: the rule at zero, below it, and for each kind of debt. Changelog: 2026-12-25 — Created.
 */
class AccountOverdrawnTest {
    @Test
    fun `a bank account below zero is overdrawn`() {
        assertTrue(account { copy(balance = Money(-1L)) }.isOverdrawn)
    }

    @Test
    fun `zero and above is not`() {
        assertFalse(account { copy(balance = Money.ZERO) }.isOverdrawn)
        assertFalse(account { copy(balance = Money(1L)) }.isOverdrawn)
    }

    @Test
    fun `money owed on a card or a loan is not an overdraft`() {
        AccountType.entries.filter { it.isLiability }.forEach { kind ->
            assertFalse(kind.name, account { copy(type = kind, balance = Money(-50_000_00L)) }.isOverdrawn)
        }
    }
}
