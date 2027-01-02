package com.aicfo.feature.tax

import com.aicfo.core.common.AppError
import com.aicfo.core.model.Money
import com.aicfo.data.repository.TaxRepository
import com.aicfo.domain.engines.tax.Deductions
import com.aicfo.domain.engines.tax.SalaryIncome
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The tax screen's state machine (ADR-0084; ARC-004, MNY-001, P-03).
 *
 * Why:  the ViewModel computes no tax, so its risks are the conversion — rupees typed, paise asked —
 *       and showing a result beside inputs that did not produce it. Those are what these tests pin,
 *       with the guard that stops a question with no salary from being asked at all.
 * What: rupees to paise for every field; blank deductions as zero; junk characters dropped; the
 *       guard; a stale estimate cleared on edit; a refusal landing as a dismissible banner.
 * Result: the screen can stay a pure function of its state.
 * Changelog: 2026-11-28 — Created for the tax screen (ADR-0084).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TaxViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repository = FakeTaxRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `every field is asked in paise`() =
        runTest(dispatcher) {
            val viewModel = TaxViewModel(repository)
            type(viewModel, TaxField.SALARY, "1800000")
            type(viewModel, TaxField.SECTION_80C, "150000")
            type(viewModel, TaxField.SECTION_80CCD_1B, "50000")
            type(viewModel, TaxField.SECTION_80D, "25000")
            type(viewModel, TaxField.HOME_LOAN_INTEREST, "200000")
            type(viewModel, TaxField.HRA_EXEMPT, "120000")

            viewModel.onEvent(TaxEvent.Estimate)

            val (salary, deductions) = repository.asked.single()
            assertEquals(Money(18_00_000_00L), salary.grossAnnual)
            assertEquals(Money(1_50_000_00L), deductions.section80C)
            assertEquals(Money(50_000_00L), deductions.section80CcdOneB)
            assertEquals(Money(25_000_00L), deductions.section80D)
            assertEquals(Money(2_00_000_00L), deductions.homeLoanInterest)
            assertEquals(Money(1_20_000_00L), deductions.hraExempt)
        }

    /** The answer to the old salary must not appear under the new one. */
    @Test
    fun `a figure changed while estimating drops the late answer`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            val held =
                object : TaxRepository by repository {
                    override suspend fun estimate(
                        salary: SalaryIncome,
                        deductions: Deductions,
                    ) = gate.await().let { repository.estimate(salary, deductions) }
                }
            val viewModel = TaxViewModel(held)
            type(viewModel, TaxField.SALARY, "1800000")
            viewModel.onEvent(TaxEvent.Estimate)

            type(viewModel, TaxField.SALARY, "2400000")
            gate.complete(Unit)

            assertNull(viewModel.uiState.value.estimate)
            assertFalse(viewModel.uiState.value.isEstimating)
        }

    @Test
    fun `blank deductions are asked as zero`() =
        runTest(dispatcher) {
            val viewModel = TaxViewModel(repository)
            type(viewModel, TaxField.SALARY, "900000")

            viewModel.onEvent(TaxEvent.Estimate)

            val (_, deductions) = repository.asked.single()
            assertEquals(Money.ZERO, deductions.section80C)
            assertEquals(Money.ZERO, deductions.hraExempt)
        }

    @Test
    fun `commas, spaces and a rupee sign are dropped as typed`() =
        runTest(dispatcher) {
            val viewModel = TaxViewModel(repository)

            type(viewModel, TaxField.SALARY, "₹18,00,000 ")

            assertEquals("1800000", viewModel.uiState.value.valueOf(TaxField.SALARY))
        }

    @Test
    fun `with no salary there is nothing to ask`() =
        runTest(dispatcher) {
            val viewModel = TaxViewModel(repository)
            type(viewModel, TaxField.SECTION_80C, "150000")

            assertFalse(viewModel.uiState.value.canEstimate)
            viewModel.onEvent(TaxEvent.Estimate)

            assertTrue(repository.asked.isEmpty())
        }

    @Test
    fun `a zero salary is not a salary`() =
        runTest(dispatcher) {
            val viewModel = TaxViewModel(repository)
            type(viewModel, TaxField.SALARY, "0")

            assertFalse(viewModel.uiState.value.canEstimate)
        }

    @Test
    fun `the engine's estimate lands in the state`() =
        runTest(dispatcher) {
            val viewModel = TaxViewModel(repository)
            type(viewModel, TaxField.SALARY, "1800000")

            viewModel.onEvent(TaxEvent.Estimate)

            val state = viewModel.uiState.value
            assertNotNull(state.estimate)
            assertEquals(Money(18_00_000_00L), state.estimate!!.new.grossIncome)
            assertFalse(state.isEstimating)
        }

    @Test
    fun `editing any field clears an estimate it no longer matches`() =
        runTest(dispatcher) {
            val viewModel = TaxViewModel(repository)
            type(viewModel, TaxField.SALARY, "1800000")
            viewModel.onEvent(TaxEvent.Estimate)

            type(viewModel, TaxField.SECTION_80D, "25000")

            assertNull(viewModel.uiState.value.estimate)
            assertEquals("the typed value is kept", "25000", viewModel.uiState.value.valueOf(TaxField.SECTION_80D))
        }

    @Test
    fun `a refusal is a banner that can be dismissed`() =
        runTest(dispatcher) {
            repository.failure = AppError.Validation("deductions")
            val viewModel = TaxViewModel(repository)
            type(viewModel, TaxField.SALARY, "1800000")

            viewModel.onEvent(TaxEvent.Estimate)
            assertEquals(AppError.Validation("deductions").code, viewModel.uiState.value.errorCode)
            assertNull(viewModel.uiState.value.estimate)
            assertFalse(viewModel.uiState.value.isEstimating)

            viewModel.onEvent(TaxEvent.DismissError)
            assertNull(viewModel.uiState.value.errorCode)
        }

    private fun type(
        viewModel: TaxViewModel,
        field: TaxField,
        text: String,
    ) = viewModel.onEvent(TaxEvent.FieldChanged(field, text))
}
