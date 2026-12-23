package com.aicfo.feature.owned

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Money
import com.aicfo.data.repository.BuyListEntry
import com.aicfo.data.repository.BuyListRepository
import com.aicfo.data.repository.BuyListStatus
import com.aicfo.data.repository.CareDraft
import com.aicfo.data.repository.ItemDraft
import com.aicfo.data.repository.RenewalDraft
import com.aicfo.domain.engines.ownership.types.CareType
import com.aicfo.domain.engines.ownership.types.ItemKind
import com.aicfo.domain.engines.ownership.types.RenewalKind
import com.aicfo.domain.engines.ownership.types.RepairAdvice
import com.aicfo.domain.engines.purchase.InterviewAnswer
import com.aicfo.domain.engines.purchase.PaymentMethod
import com.aicfo.domain.engines.purchase.PurchaseVerdictCard
import com.aicfo.domain.engines.purchase.Urgency
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/**
 * The "things you own" state holder (ADR-0090; ARC-004, MNY-001, P-07).
 *
 * Why:  it turns typed rupees into paise and forwards the rest. A factor of a hundred, a form that
 *       closes on a refusal, or a purchase nobody asked for are the ways it could go wrong.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OwnedViewModelTest {
    private val repository = FakeOwnershipRepository()
    private val buyList = FakeBuyList()
    private val clock = FakeClock(Instant.parse("2026-12-22T20:00:00Z").toEpochMilli(), ZoneId.of("Asia/Kolkata"))

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the register arrives, and three things are waiting`() {
        val state = viewModel().uiState.value

        assertFalse(state.isEmpty)
        // The headset is past its life, the fridge needs a service, the domain is due soon.
        assertEquals(3, state.waiting)
    }

    @Test
    fun `a register that cannot be read is an error, not an empty list`() {
        repository.register.value = Err(AppError.NotFound)

        val state = viewModel().uiState.value

        assertTrue(state.hasError)
        assertFalse(state.isEmpty)
    }

    @Test
    fun `a new thing is saved in paise and months, and the form closes`() {
        val model = viewModel()
        model.onEvent(OwnedEvent.Open(OwnedForm.Item()))
        model.onEvent(
            OwnedEvent.Change(OwnedForm.Item(null, "Laptop", ItemKind.LAPTOP, "2026-01-05", "65000", "6", "24")),
        )
        model.onEvent(OwnedEvent.Save)

        assertEquals(
            listOf<Any>(ItemDraft(null, "Laptop", ItemKind.LAPTOP, "2026-01-05", Money(65_000_00L), 72, 24)),
            repository.writes,
        )
        assertNull(model.uiState.value.form)
    }

    @Test
    fun `an unfinished form saves nothing and stays open`() {
        listOf(
            OwnedForm.Item(label = "Laptop"),
            OwnedForm.Renewal(dueOn = "2027-01-01"),
            OwnedForm.Quote(OwnedFixtures.HEADSET_ID),
        ).forEach { form ->
            val model = viewModel()
            model.onEvent(OwnedEvent.Open(form))
            model.onEvent(OwnedEvent.Save)
            assertEquals(form, model.uiState.value.form)
        }
        assertTrue(repository.writes.isEmpty())
    }

    @Test
    fun `a refusal keeps what was typed`() {
        repository.refusal = AppError.Validation("ownership.purchasedOn")
        val model = viewModel()
        val form = OwnedForm.Renewal(null, "example.in", RenewalKind.DOMAIN, "2027-01-13", "1199")
        model.onEvent(OwnedEvent.Open(form))
        model.onEvent(OwnedEvent.Save)

        assertEquals(form, model.uiState.value.form)
        assertTrue(model.uiState.value.hasError)

        repository.refusal = null
        model.onEvent(OwnedEvent.Save)
        assertFalse(model.uiState.value.hasError)
        assertEquals(
            listOf<Any>(RenewalDraft(null, "example.in", RenewalKind.DOMAIN, "2027-01-13", Money(1_199_00L))),
            repository.writes,
        )
    }

    @Test
    fun `a new repair starts at the profile's today`() {
        val model = viewModel()
        model.onEvent(OwnedEvent.Open(OwnedForm.Care(OwnedFixtures.HEADSET_ID, CareType.REPAIR)))
        model.onEvent(OwnedEvent.Save)

        assertEquals(
            listOf<Any>(CareDraft(OwnedFixtures.HEADSET_ID, CareType.REPAIR, "2026-12-23", null, "")),
            repository.writes,
        )
    }

    @Test
    fun `asking about a repair answers without storing, and a changed quote drops the answer`() {
        val model = viewModel()
        val quote = OwnedForm.Quote(OwnedFixtures.HEADSET_ID, "1500")
        model.onEvent(OwnedEvent.Open(quote))
        model.onEvent(OwnedEvent.Save)

        assertEquals(RepairAdvice.REPLACE, model.uiState.value.verdict?.advice)
        assertNotNull(model.uiState.value.form)
        assertTrue(repository.writes.isEmpty())

        model.onEvent(OwnedEvent.Change(quote.copy(cost = "150")))
        assertNull(model.uiState.value.verdict)

        repository.refusal = AppError.NotFound
        model.onEvent(OwnedEvent.Save)
        assertTrue(model.uiState.value.hasError)
        model.onEvent(OwnedEvent.Close)
        assertNull(model.uiState.value.form)
        assertFalse(model.uiState.value.hasError)
    }

    @Test
    fun `an accepted quote becomes a filled repair form`() {
        val form = OwnedViewModel.repairFrom(OwnedForm.Quote("x", "400"))

        assertEquals(OwnedForm.Care("x", CareType.REPAIR, cost = "400"), form)
    }

    @Test
    fun `editing starts from what is on file`() {
        val form = OwnedForm.of(OwnedFixtures.headset.copy(lifeMonths = 48))

        assertEquals(
            OwnedForm.Item("headset", "Sony headset", ItemKind.HEADPHONES, "2023-11-02", "4999", "4", "12"),
            form,
        )
        val domain = OwnedFixtures.register().renewals.single().renewal
        assertEquals(
            OwnedForm.Renewal("domain", "example.in", RenewalKind.DOMAIN, "2027-01-13", "1199"),
            OwnedForm.of(domain),
        )
    }

    @Test
    fun `removals and a renewal are forwarded by id`() {
        val model = viewModel()
        model.onEvent(OwnedEvent.RemoveItem("a"))
        model.onEvent(OwnedEvent.RemoveCare("b"))
        model.onEvent(OwnedEvent.RemoveRenewal("c"))
        model.onEvent(OwnedEvent.MarkRenewed("d"))

        assertEquals(
            listOf<Any>("removeItem:a", "removeCare:b", "removeRenewal:c", "markRenewed:d"),
            repository.writes,
        )
    }

    @Test
    fun `a replacement goes on the buy list only when asked, and only with a price`() {
        val model = viewModel()
        assertTrue(buyList.added.isEmpty())

        model.onEvent(OwnedEvent.PutOnBuyList(OwnedFixtures.FRIDGE_ID))
        assertTrue("the fridge has no price", buyList.added.isEmpty())

        model.onEvent(OwnedEvent.PutOnBuyList(OwnedFixtures.HEADSET_ID))
        assertEquals(listOf("Sony headset" to Money(4_999_00L)), buyList.added)
        assertEquals(OwnedFixtures.HEADSET_ID, model.uiState.value.buyListedItemId)
    }

    private fun viewModel() = OwnedViewModel(repository, buyList, clock)

    /** Records what was added; nothing else here is this screen's to call. */
    private class FakeBuyList : BuyListRepository {
        val added = mutableListOf<Pair<String, Money>>()

        override fun observeList(): Flow<List<BuyListEntry>> = flowOf(emptyList())

        override suspend fun add(
            name: String,
            price: Money,
            method: PaymentMethod,
            monthlyEmi: Money?,
            urgency: Urgency,
            categoryId: String?,
        ): Result<String, AppError> {
            added += name to price
            return Ok("wish")
        }

        override suspend fun answer(
            itemId: String,
            answer: InterviewAnswer,
        ): Result<BuyListEntry, AppError> = error("not this screen's")

        override suspend fun setStatus(
            itemId: String,
            status: BuyListStatus,
        ): Result<Unit, AppError> = error("not this screen's")

        override suspend fun advise(itemId: String): Result<PurchaseVerdictCard, AppError> = error("not this screen's")
    }
}
