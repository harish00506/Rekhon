package com.aicfo.feature.dashboard

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Money
import com.aicfo.data.repository.RentKind
import com.aicfo.data.repository.RentRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Tests the one-time rent question on Home (ADR-0097). Changelog: 2026-12-30 — Created. */
@OptIn(ExperimentalCoroutinesApi::class)
class RentCardViewModelTest {
    private val rent = FakeRent()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `nothing is saved until rent or EMI is chosen`() {
        val viewModel = RentCardViewModel(rent)

        viewModel.count()

        assertEquals(RentCardUiState(amount = RENT), viewModel.uiState.value)
        assertNull(rent.answer)
    }

    @Test
    fun `the answer is saved with its day and the card goes away`() {
        val viewModel = RentCardViewModel(rent)

        viewModel.choose(RentKind.EMI)
        viewModel.chooseDay(7)
        viewModel.count()

        assertEquals(RentKind.EMI to 7, rent.answer)
        assertNull(viewModel.uiState.value.amount)
        assertFalse(viewModel.uiState.value.isSaving)
    }

    @Test
    fun `an answer that was not saved says so and can be tried again`() {
        val viewModel = RentCardViewModel(rent)
        rent.fails = true
        viewModel.choose(RentKind.RENT)
        viewModel.count()
        assertTrue(viewModel.uiState.value.saveFailed)
        assertEquals(RENT, viewModel.uiState.value.amount)

        rent.fails = false
        viewModel.count()

        assertFalse(viewModel.uiState.value.saveFailed)
        assertEquals(RentKind.RENT to 1, rent.answer)
    }

    /** The card stays for a moment after it is answered; a tap in that moment is not a failure. */
    @Test
    fun `a second tap after the rent was counted reports nothing`() {
        val viewModel = RentCardViewModel(rent)
        rent.isSlowToShow = true
        viewModel.choose(RentKind.RENT)

        repeat(2) { viewModel.count() }

        assertFalse(viewModel.uiState.value.saveFailed)
    }

    @Test
    fun `a store that cannot be read hides the card`() {
        val broken =
            object : RentRepository by rent {
                override fun observeUncounted(): Flow<Money?> = flow { error("closed") }
            }

        assertNull(RentCardViewModel(broken).uiState.value.amount)
    }

    /** A rent of 25,000 waiting for its answer. */
    private class FakeRent : RentRepository {
        private val waiting = MutableStateFlow<Money?>(RENT)
        var answer: Pair<RentKind, Int>? = null
        var fails = false
        var isSlowToShow = false

        override fun observeUncounted(): Flow<Money?> = waiting

        override suspend fun count(
            kind: RentKind,
            day: Int,
        ): Result<Unit, AppError> {
            if (fails) return Err(AppError.Storage("disk"))
            // As the real one answers once the rent is counted.
            if (answer != null) return Err(AppError.NotFound)
            answer = kind to day
            if (!isSlowToShow) waiting.value = null
            return Ok(Unit)
        }
    }

    private companion object {
        val RENT = Money(25_000_00L)
    }
}
