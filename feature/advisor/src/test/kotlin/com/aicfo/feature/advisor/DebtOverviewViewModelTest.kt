package com.aicfo.feature.advisor

import com.aicfo.core.model.Money
import com.aicfo.data.repository.DebtOverview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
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
import java.io.IOException

/**
 * The debt overview's state machine (gap report 2026-11-28 §3.1; ARC-004, P-03).
 *
 * Why:  the ViewModel computes nothing, so what can go wrong is which state the screen is in —
 *       a loading screen that never ends, a failure that blanks figures the user was reading, or a
 *       recovered stream that leaves the error banner up. Those are what these tests pin.
 * What: loading before the first emission; the overview as it arrives; a later emission replacing
 *       it; a failure keeping the last good overview; a failure before any overview.
 * Result: every state the screen can draw is reachable and correct.
 * Changelog: 2026-11-28 — Created for the debt overview screen.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DebtOverviewViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repository = FakeSimulatorRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `before anything arrives the screen is loading`() =
        runTest(dispatcher) {
            repository.overview = flow { /* never emits */ }

            val state = DebtOverviewViewModel(repository).uiState.value

            assertTrue(state.isLoading)
            assertNull(state.overview)
        }

    @Test
    fun `the overview arrives exactly as the repository sent it`() =
        runTest(dispatcher) {
            val state = DebtOverviewViewModel(repository).uiState.value

            assertFalse(state.isLoading)
            assertEquals(FakeSimulatorRepository.OVERVIEW, state.overview)
            assertNull(state.errorCode)
        }

    @Test
    fun `a new emission replaces the old overview`() =
        runTest(dispatcher) {
            val source = MutableStateFlow(FakeSimulatorRepository.OVERVIEW)
            repository.overview = source
            val viewModel = DebtOverviewViewModel(repository)

            source.value = DebtOverview.EMPTY

            assertTrue(viewModel.uiState.value.overview!!.isDebtFree)
            assertEquals(Money.ZERO, viewModel.uiState.value.overview!!.totalOwed)
        }

    @Test
    fun `a failure after an overview keeps the figures and raises the banner`() =
        runTest(dispatcher) {
            repository.overview =
                flow {
                    emit(FakeSimulatorRepository.OVERVIEW)
                    throw IOException("disk")
                }

            val state = DebtOverviewViewModel(repository).uiState.value

            assertEquals(FakeSimulatorRepository.OVERVIEW, state.overview)
            assertEquals("IOException", state.errorCode)
            assertFalse(state.isLoading)
        }

    @Test
    fun `a failure before any overview is an error, not an endless spinner`() =
        runTest(dispatcher) {
            repository.overview = flow { throw IOException("disk") }

            val state = DebtOverviewViewModel(repository).uiState.value

            assertNull(state.overview)
            assertEquals("IOException", state.errorCode)
            assertFalse(state.isLoading)
        }
}
