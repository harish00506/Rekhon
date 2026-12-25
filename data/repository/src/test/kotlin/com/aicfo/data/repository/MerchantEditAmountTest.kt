package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.model.Money
import com.aicfo.core.model.TransactionType
import com.aicfo.domain.engines.networth.NetWorthEngineFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/**
 * Correcting one transaction's amount or day (FR-TXN-005).
 * Why:  unlike a rename, this must reach only the tapped row, and must not leave net worth stale.
 * Result: one row changes, keeps its sign and its id, and tied rows are refused.
 * Changelog: 2026-12-25 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class MerchantEditAmountTest : MerchantEditFixture() {
    /** A corrected amount is this row's alone, and keeps its sign. */
    @Test
    fun `a corrected amount changes one row and keeps its sign`() =
        runTest {
            insert("t:1", "Swiggy", "2026-11-25", amountMinor = -1_250_00L)
            insert("t:2", "Swiggy", "2026-11-26", amountMinor = -300_00L)

            repository.apply(MerchantEdit("t:1", "Swiggy", amount = Money(125_00L))).ok()

            assertEquals(-125_00L, row("t:1").amountMinor)
            assertEquals(-300_00L, row("t:2").amountMinor)
            assertEquals("the day is untouched", "2026-11-25", row("t:1").bookedOnIsoDate)
        }

    /** Type and amount changed together: the new amount takes the new type's sign. */
    @Test
    fun `an amount corrected with the type takes the new sign`() =
        runTest {
            insert("t:1", "Upwork", "2026-11-25", amountMinor = -1_250_00L)

            repository.apply(
                MerchantEdit("t:1", "Upwork", type = TransactionType.INCOME, amount = Money(125_00L)),
            ).ok()

            assertEquals(125_00L to "income", row("t:1").amountMinor to row("t:1").type)
        }

    /** A plan tagged in the same save covers the rows at the corrected amount. */
    @Test
    fun `a plan tags the rows at the corrected amount`() =
        runTest {
            insert("t:1", "Jio", "2026-11-25", amountMinor = -2_990_00L)
            insert("t:2", "Jio", "2026-10-28", amountMinor = -299_00L)

            repository.apply(MerchantEdit("t:1", "Jio", plan = "28d", amount = Money(299_00L))).ok()

            assertEquals(listOf("28d", "28d"), listOf(row("t:1").recurringPlan, row("t:2").recurringPlan))
        }

    /** A past day is posted, a future day is not, and the row keeps its id. */
    @Test
    fun `a corrected day moves the row and its posting`() =
        runTest {
            insert("t:1", "Rent", "2026-11-25")

            repository.apply(MerchantEdit("t:1", "Rent", bookedOn = LocalDate.parse("2026-11-01"))).ok()
            assertEquals("2026-11-01", row("t:1").bookedOnIsoDate)
            assertNotNull(row("t:1").postedAtUtcMillis)

            repository.apply(MerchantEdit("t:1", "Rent", bookedOn = LocalDate.parse("2027-01-01"))).ok()
            assertEquals("2027-01-01", row("t:1").bookedOnIsoDate)
            assertNull("a future payment is not posted yet", row("t:1").postedAtUtcMillis)
            assertEquals(1, database.merchantEditDao().countByMerchant(PROFILE, "rent"))
        }

    /** Moving a payment later must correct the days it used to count on. */
    @Test
    fun `moving a payment later repairs net worth on the days between`() =
        runTest {
            // Written before any snapshot, so only the move can make a stored day wrong.
            at("2026-12-18T05:30:00Z")
            insertAccount()
            insert("t:1", "Rent", "2026-12-18", amountMinor = -5_000_00L)
            val netWorth =
                RepositoryFactory.netWorth(
                    database,
                    NetWorthEngineFactory.create(),
                    clock,
                    TestDispatchers(Dispatchers.Unconfined),
                    MutableStateFlow(PROFILE),
                )
            at("2026-12-18T06:30:00Z")
            netWorth.snapshotUpToToday().ok()
            at("2026-12-20T06:30:00Z")
            netWorth.snapshotUpToToday().ok()
            assertEquals(5_000_00L, worthOn("2026-12-19"))

            at("2026-12-20T07:30:00Z")
            repository.apply(MerchantEdit("t:1", "Rent", bookedOn = LocalDate.parse("2026-12-20"))).ok()
            at("2026-12-20T08:30:00Z")
            netWorth.repairStaleHistory().ok()

            assertEquals(10_000_00L, worthOn("2026-12-18"))
            assertEquals(10_000_00L, worthOn("2026-12-19"))
            assertEquals(5_000_00L, worthOn("2026-12-20"))
        }

    /** A payment recorded with no payee can be corrected without inventing one. */
    @Test
    fun `an unnamed row is corrected without a name, and alone`() =
        runTest {
            insert("t:1", null, "2026-11-25", amountMinor = -1_250_00L)
            insert("t:2", null, "2026-11-25", amountMinor = -1_250_00L)

            val edit = MerchantEdit("t:1", " ", "c:food", TransactionType.INCOME, amount = Money(125_00L))
            assertEquals(1, repository.apply(edit).ok())

            val fixed = row("t:1")
            assertEquals(listOf(null, "c:food", "income"), listOf(fixed.merchant, fixed.categoryId, fixed.type))
            assertEquals(125_00L, fixed.amountMinor)
            assertEquals(-1_250_00L to null, row("t:2").amountMinor to row("t:2").categoryId)
        }

    /** Zero, transfers, splits and corrections are refused with nothing written. */
    @Test
    fun `an amount or a day is refused where it is tied to another row`() =
        runTest {
            insert("t:plain", "Amazon", "2026-11-01")
            insert("t:leg", "Amazon", "2026-11-02", type = "transfer_out", transferId = "x:1")
            insert("t:split", "Amazon", "2026-11-03")
            insert("t:fix", "Amazon", "2026-11-04", type = "adjustment")
            database.transactionSplitDao().upsertAll(listOf(split("t:split")))
            val refused = Err(AppError.Validation("amount"))

            assertEquals(refused, repository.apply(MerchantEdit("t:plain", "Amazon", amount = Money.ZERO)))
            listOf("t:leg", "t:split", "t:fix").forEach { id ->
                assertEquals(refused, repository.apply(MerchantEdit(id, "Changed", amount = Money(1_00L))))
                val moved = MerchantEdit(id, "Changed", bookedOn = LocalDate.parse("2026-11-09"))
                assertEquals(refused, repository.apply(moved))
                assertEquals("Amazon" to -100_00L, row(id).merchant to row(id).amountMinor)
            }
        }
}
