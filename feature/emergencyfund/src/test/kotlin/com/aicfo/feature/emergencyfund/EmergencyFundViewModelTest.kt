package com.aicfo.feature.emergencyfund

import app.cash.turbine.test
import com.aicfo.core.common.AppError
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Money
import com.aicfo.data.repository.StoppedBill
import com.aicfo.domain.engines.emergencyfund.CoverPart
import com.aicfo.domain.engines.emergencyfund.EmergencyStatus
import com.aicfo.domain.engines.emergencyfund.MonthlyBill
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The emergency-fund ViewModel (issue 7.2; ARC-004, §21.5).
 *
 * Why:  §21.5 asks for Turbine on the `StateFlow` with the **full** sequence asserted, loading
 *       included — the loading state is the one a screenshot never catches and a user always sees.
 *
 *       There is deliberately little else to prove here, and that is the design: this ViewModel does
 *       no arithmetic. Every figure arrives computed (P-03). What it owns is the loading edge, the
 *       error edge, and the evidence toggle.
 * What: the state sequence, the toggle, and the error path.
 * Result: the state contract is pinned.
 * Changelog: 2026-09-02 — Created for issue 7.2.
 *            2026-12-29 — Stopping a bill, counting it again, and the count of bills waiting (ADR-0094).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EmergencyFundViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repository = FakeEmergencyFundRepository()
    private val bills = FakeBillRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * Input:  one assessment.
     * Output: asserts loading first, then the plan — **both**, in order.
     *
     * Asserting only the final state would pass against a ViewModel that never sets `isLoading`,
     * and the screen would then draw an empty fund for a fraction of a second before the real one.
     */
    @Test
    fun `the state goes loading then loaded, in that order`() =
        runTest(dispatcher) {
            val viewModel = EmergencyFundViewModel(repository, bills)

            viewModel.uiState.test {
                val loading = awaitItem()
                assertTrue("the first state must be loading", loading.isLoading)
                assertNull("nothing is known before the first emission", loading.plan)

                repository.emit(FakeEmergencyFundRepository.plan())

                val loaded = awaitItem()
                assertFalse(loaded.isLoading)
                assertEquals(EmergencyStatus.BUILDING, loaded.plan?.status)
                assertNull(loaded.errorCode)
                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Input:  the toggle, twice.
     * Output: asserts it opens and closes, and that nothing else moves.
     *
     * §10.1's evidence drawer. Collapsed first, so the headline leads.
     */
    @Test
    fun `the evidence drawer opens and closes without disturbing the plan`() =
        runTest(dispatcher) {
            val viewModel = EmergencyFundViewModel(repository, bills)
            repository.emit(FakeEmergencyFundRepository.plan())

            assertFalse("the drawer starts closed", viewModel.uiState.value.isEvidenceOpen)

            viewModel.onEvent(EmergencyFundEvent.ToggleEvidence)
            assertTrue(viewModel.uiState.value.isEvidenceOpen)
            assertEquals(EmergencyStatus.BUILDING, viewModel.uiState.value.plan?.status)

            viewModel.onEvent(EmergencyFundEvent.ToggleEvidence)
            assertFalse(viewModel.uiState.value.isEvidenceOpen)
        }

    /**
     * Input:  an assessment with no essentials.
     * Output: asserts `UNKNOWN` reaches the state as a **plan**, not as an error and not as null.
     *
     * The distinction the screen depends on: a profile with no history has an answer to render
     * ("we cannot size this yet"), and rendering it as an error would put a failure message in front
     * of every fresh install (P-04).
     */
    @Test
    fun `an unknown fund is a loaded state, not an error`() =
        runTest(dispatcher) {
            val viewModel = EmergencyFundViewModel(repository, bills)

            repository.emit(FakeEmergencyFundRepository.plan(essentials = null))

            val state = viewModel.uiState.value
            assertEquals(EmergencyStatus.UNKNOWN, state.plan?.status)
            assertNull("an unanswerable question is not a failure", state.errorCode)
            assertFalse(state.isLoading)
        }

    /**
     * Input:  a surplus assessment, then dismissing an error that was never set.
     * Output: asserts the dismissal is a no-op rather than clearing the plan.
     *
     * Cheap, and it covers the second arm of the event `when` — an exhaustive `when` with an
     * untested branch is a branch nobody has read.
     */
    @Test
    fun `dismissing an error leaves the assessment alone`() =
        runTest(dispatcher) {
            val viewModel = EmergencyFundViewModel(repository, bills)
            repository.emit(FakeEmergencyFundRepository.plan(liquid = Money(5_00_000_00L)))
            assertEquals(EmergencyStatus.SURPLUS, viewModel.uiState.value.plan?.status)

            viewModel.onEvent(EmergencyFundEvent.DismissError)

            assertNull(viewModel.uiState.value.errorCode)
            assertEquals(EmergencyStatus.SURPLUS, viewModel.uiState.value.plan?.status)
        }

    /** Output: the choice is saved, and a failed save says so over the same plan. */
    @Test
    fun `a switch saves the choice, and a failed save is not silent`() =
        runTest(dispatcher) {
            val viewModel = EmergencyFundViewModel(repository, bills)
            repository.emit(FakeEmergencyFundRepository.plan())
            val choice = EmergencyCoverChoice(wants = true)

            viewModel.onEvent(EmergencyFundEvent.CountPart(CoverPart.WANTS, counted = true))
            assertEquals(listOf(choice), repository.saved)
            assertNull(viewModel.uiState.value.errorCode)

            repository.saveFailure = AppError.Storage("disk full")
            viewModel.onEvent(EmergencyFundEvent.CountPart(CoverPart.WANTS, counted = true))
            assertEquals("emergency_fund.storage", viewModel.uiState.value.errorCode)
            assertEquals(EmergencyStatus.BUILDING, viewModel.uiState.value.plan?.status)
        }

    /** Output: the bill is stopped by its id, not its name, and the list is asked to open. */
    @Test
    fun `stopping a bill opens the stopped list, and any bill in it can be counted again`() =
        runTest(dispatcher) {
            val viewModel = EmergencyFundViewModel(repository, bills)
            bills.ended.value = listOf(GYM)

            viewModel.onEvent(EmergencyFundEvent.StopBill(NETFLIX))
            assertEquals(listOf("rule:2"), bills.stopped)
            assertEquals(1, viewModel.uiState.value.stopsMade)

            assertEquals("one stopped on an earlier visit", listOf(GYM), viewModel.uiState.value.stoppedBills)
            viewModel.onEvent(EmergencyFundEvent.ResumeBill(GYM.id))
            assertEquals(listOf("rule:9"), bills.resumed)
        }

    /** Output: a failure shows and opens nothing; the next change that works clears it. */
    @Test
    fun `a stop or a resume that fails says so`() =
        runTest(dispatcher) {
            val viewModel = EmergencyFundViewModel(repository, bills)

            bills.failure = AppError.Storage("disk full")
            viewModel.onEvent(EmergencyFundEvent.StopBill(NETFLIX))
            assertTrue(viewModel.uiState.value.hasBillFailed)
            assertEquals(0, viewModel.uiState.value.stopsMade)

            bills.failure = null
            viewModel.onEvent(EmergencyFundEvent.StopBill(NETFLIX))
            assertFalse(viewModel.uiState.value.hasBillFailed)

            bills.failure = AppError.Storage("disk full")
            viewModel.onEvent(EmergencyFundEvent.ResumeBill("rule:2"))
            assertTrue(viewModel.uiState.value.hasBillFailed)
        }

    /** Output: a tap on another bill while one is being written waits its turn and is written. */
    @Test
    fun `two bills stopped in a row are both stopped, one after the other`() =
        runTest(dispatcher) {
            val viewModel = EmergencyFundViewModel(repository, bills)
            val gate = CompletableDeferred<Unit>().also { bills.gate = it }

            viewModel.onEvent(EmergencyFundEvent.StopBill(NETFLIX))
            viewModel.onEvent(EmergencyFundEvent.StopBill(NETFLIX.copy(id = "rule:1")))
            assertEquals("the second waits", listOf("rule:2"), bills.stopped)
            gate.complete(Unit)

            assertEquals(listOf("rule:2", "rule:1"), bills.stopped)
            assertEquals(2, viewModel.uiState.value.stopsMade)
        }

    /** Output: a second tap on a bill already stopped is no failure: what it asked for is done. */
    @Test
    fun `a bill already gone is not reported as a failure`() =
        runTest(dispatcher) {
            val viewModel = EmergencyFundViewModel(repository, bills)
            viewModel.onEvent(EmergencyFundEvent.StopBill(NETFLIX))

            bills.failure = AppError.NotFound
            viewModel.onEvent(EmergencyFundEvent.StopBill(NETFLIX))

            assertFalse(viewModel.uiState.value.hasBillFailed)
            assertEquals(1, viewModel.uiState.value.stopsMade)
        }

    /** Output: a bill stopped, confirmed again and stopped again under one id is stopped twice (review A). */
    @Test
    fun `the same bill can be stopped again later`() =
        runTest(dispatcher) {
            val viewModel = EmergencyFundViewModel(repository, bills)

            repeat(2) { viewModel.onEvent(EmergencyFundEvent.StopBill(NETFLIX)) }

            assertEquals(listOf("rule:2", "rule:2"), bills.stopped)
        }

    /** Output: the count of bills waiting follows the store. */
    @Test
    fun `the bills waiting for an answer are counted`() =
        runTest(dispatcher) {
            val viewModel = EmergencyFundViewModel(repository, bills)

            bills.waiting.value = 2

            assertEquals(2, viewModel.uiState.value.billsWaiting)
        }

    private companion object {
        /** One of two plans of the same name, so only the id tells them apart. */
        val NETFLIX = MonthlyBill("Netflix", Money(649_00L), Money(7_788_00L), id = "rule:2")

        /** A bill stopped on an earlier visit. */
        val GYM = StoppedBill("rule:9", "Gym", Money(2_000_00L), "2026-09-10")
    }
}
