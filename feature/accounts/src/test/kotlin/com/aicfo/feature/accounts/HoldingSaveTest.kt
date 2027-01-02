package com.aicfo.feature.accounts

import androidx.lifecycle.SavedStateHandle
import com.aicfo.core.common.Ok
import com.aicfo.data.repository.RepositoryFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * Saving an investment more than once: a second tap, and a retry after half of it failed (§11, ARC-004).
 * Why:    a holding and its entries are separate writes, and both cases used to store the holding again.
 * Changelog: 2027-01-02 — Created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HoldingSaveTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeInvestmentRepository().apply { saveMillis = 100L }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `tapping Save twice makes one investment`() =
        runTest(dispatcher) {
            val model = filledEditor()

            repeat(2) { model.onEvent(HoldingsEvent.SaveEditor) }
            advanceUntilIdle()

            assertEquals(1, model.uiState.value.holdings.size)
            assertNull(model.uiState.value.editor)
        }

    @Test
    fun `saving again after an entry was refused adds nothing twice`() =
        runTest(dispatcher) {
            val model = filledEditor()
            repository.refuseLotOn = SECOND_DAY
            model.onEvent(HoldingsEvent.SaveEditor)
            advanceUntilIdle()
            assertNotNull("the form stays open to try again", model.uiState.value.editor)

            repository.refuseLotOn = null
            model.onEvent(HoldingsEvent.SaveEditor)
            advanceUntilIdle()

            val id = model.uiState.value.holdings.single().performance.holdingId
            assertEquals(
                listOf(FIRST_DAY, SECOND_DAY),
                (repository.lotsOf(id) as Ok).value.map { it.transactedOnIsoDate }.sorted(),
            )
        }

    /** Result: a screen whose editor holds one new investment with two entries. */
    private fun filledEditor(): HoldingsViewModel {
        val handle = SavedStateHandle(mapOf(HoldingsViewModel.ACCOUNT_ID_KEY to "acct:1"))
        val model = HoldingsViewModel(repository, RepositoryFactory.recentDeletes(), handle)
        model.onEvent(HoldingsEvent.AddHolding)
        model.onEvent(HoldingsEvent.NameChanged("Flexi Cap"))
        val count = model.uiState.value.editor?.lots?.size ?: 0
        repeat(2 - count) { model.onEvent(HoldingsEvent.AddLot) }
        listOf(FIRST_DAY, SECOND_DAY).forEachIndexed { index, day ->
            model.onEvent(HoldingsEvent.LotChanged(index, LotEditorState(day = day, units = "10", amount = "500")))
        }
        return model
    }

    private companion object {
        const val FIRST_DAY = "2026-01-01"
        const val SECOND_DAY = "2026-02-01"
    }
}
