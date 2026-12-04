package com.aicfo.feature.accounts

import com.aicfo.core.model.AccountType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for [AccountTypeGroup].
 * Why:    grouping is where a type can go missing: a new [AccountType] constant that no group
 *         lists would never appear in the editor, and one listed twice would show two chips.
 * What:   every type in exactly one group; no group empty.
 * Result: FR-ACC-001's eleven types stay reachable after the 2026-12-04 chunking.
 * Changelog: 2026-12-04 — Created.
 */
class AccountTypeGroupTest {
    @Test
    fun `every account type sits in exactly one group`() {
        val listed = AccountTypeGroup.entries.flatMap { it.types }

        assertEquals(AccountType.entries.toSet(), listed.toSet())
        assertEquals("a type listed twice shows two chips", listed.size, listed.toSet().size)
    }

    @Test
    fun `no group is empty`() {
        AccountTypeGroup.entries.forEach { assertTrue("$it is empty", it.types.isNotEmpty()) }
    }

    @Test
    fun `everyday money comes first`() {
        assertEquals(AccountTypeGroup.EVERYDAY, AccountTypeGroup.entries.first())
        assertEquals(AccountType.BANK, AccountTypeGroup.EVERYDAY.types.first())
    }
}
