package com.aicfo.data.repository

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Removing a category in the edit sheet (FR-TXN-005).
 *
 * Why:  `null` meant "unchanged", so a removed category stayed while the sheet reported success.
 * What: a named payee, a row with no payee, the payee's recurring rule, and a plain rename.
 * Result: a removal is stored, and a rename alone still leaves categories as they were.
 * Changelog: 2027-01-02 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class ClearedCategoryTest : MerchantEditFixture() {
    /** Every row of the payee loses the category, as every row gains one when it is picked. */
    @Test
    fun `removing a category clears it for the payee and its recurring rule`() =
        runTest {
            insert("t:1", "Claude", "2026-11-25", categoryId = "c:subs")
            insert("t:2", "Claude", "2026-12-15", categoryId = "c:subs")
            insert("t:other", "Swiggy", "2026-12-16", categoryId = "c:food")
            database.recurringRuleDao().upsertAll(listOf(rule("Claude", dismissed = false).copy(categoryId = "c:subs")))

            repository.apply(MerchantEdit("t:2", "Claude", clearsCategory = true)).ok()

            assertEquals(listOf(null, null), listOf("t:1", "t:2").map { row(it).categoryId })
            assertEquals("c:food", row("t:other").categoryId)
            assertNull(rulesNamed("claude").single().categoryId)
        }

    /** A row with no payee is its own group. */
    @Test
    fun `removing a category from an unnamed row clears that row`() =
        runTest {
            insert("t:1", null, "2026-12-15", categoryId = "c:subs")

            repository.apply(MerchantEdit("t:1", "", clearsCategory = true)).ok()

            assertNull(row("t:1").categoryId)
        }

    /** The default still means "leave it". */
    @Test
    fun `a rename alone keeps the category`() =
        runTest {
            insert("t:1", "playstore@ybl", "2026-12-15", categoryId = "c:subs")

            repository.apply(MerchantEdit("t:1", "Claude")).ok()

            assertEquals("c:subs", row("t:1").categoryId)
        }
}
