package com.aicfo.feature.accounts

import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.model.AccountType
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The account-kind icons (Rekhon redesign; ADR-0083).
 * Why:  pins the mapping for the kinds a user sees most, and proves every kind has one.
 * Result: a changed glyph is a deliberate, reviewed change.
 * Changelog: 2026-11-25 — Created.
 */
class AccountIconsTest {
    /** Input: every account type. Output: each maps to an icon without throwing. */
    @Test
    fun `every account type has an icon`() {
        AccountType.entries.forEach { it.icon() }
    }

    /** Input: the common kinds. Output: their glyphs. */
    @Test
    fun `common kinds`() {
        assertEquals(CfoIcons.Bank, AccountType.BANK.icon())
        assertEquals(CfoIcons.Card, AccountType.CREDIT_CARD.icon())
        assertEquals(CfoIcons.Growth, AccountType.INVESTMENT.icon())
        assertEquals(CfoIcons.Money, AccountType.CASH.icon())
    }
}
