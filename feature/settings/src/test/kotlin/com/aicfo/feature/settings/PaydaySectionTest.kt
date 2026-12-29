package com.aicfo.feature.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.designsystem.component.CfoPaydayPicker
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Payday
import com.aicfo.data.repository.PaydayRepository
import com.aicfo.data.repository.PaydayStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The payday setting, from the tap to the store (ADR-0094).
 * Why:    a salary paid on the last working day is the case the app could not express at all, so it is
 *         tested through the card a person touches and not only in the engine.
 * Changelog: 2026-12-28 — Created.
 *            2026-12-29 — A drag saves once, and the newest day wins.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class PaydaySectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val repository = FakePayday()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the last working day is one tap and shows the next payday`() {
        render(PaydayViewModel(repository))

        compose.onNodeWithText("Last working day of the month").performClick()

        assertEquals(Payday.LastWorkingDay, repository.status.value.payday)
        compose.onNodeWithText("Last working day of the month").assertIsSelected()
        compose.onNodeWithText("Next payday: 31 Dec 2026").assertIsDisplayed()
        compose.onNodeWithText("Bank holidays are not counted", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a fixed date starts at the 1st and the slider moves it`() {
        render(PaydayViewModel(repository))

        compose.onNodeWithText("The same date every month").performClick()
        assertEquals(Payday.DayOfMonth(1), repository.status.value.payday)
        compose.onNodeWithContentDescription("Day of the month")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(25f) }

        assertEquals(Payday.DayOfMonth(25), repository.status.value.payday)
    }

    @Test
    fun `with no salary the card asks for one instead of offering a control that fails`() {
        repository.status.value = PaydayStatus()
        render(PaydayViewModel(repository))

        compose.onNodeWithText("Save your monthly income above first.").assertIsDisplayed()
        compose.onNodeWithText("Last working day of the month").assertDoesNotExist()
    }

    @Test
    fun `a failed save says so until one works`() {
        val model = PaydayViewModel(repository)
        repository.failure = AppError.Storage("disk full")
        model.choose(Payday.LastWorkingDay)
        assertTrue(model.uiState.value.saveFailed)

        repository.failure = null
        model.choose(Payday.LastWorkingDay)
        assertFalse(model.uiState.value.saveFailed)
    }

    /** Output: the credit taken to be the salary is named, and nothing is claimed when there is none (P-02). */
    @Test
    fun `the card names the credit it reads the salary from`() {
        render(PaydayViewModel(repository))
        compose.onNodeWithText("Based on your monthly credit", substring = true).assertDoesNotExist()

        repository.status.value = PaydayStatus(true, Payday.DayOfMonth(30), "2026-12-30", salaryFrom = "Acme")

        compose.onNodeWithText("Based on your monthly credit from Acme.").assertIsDisplayed()
    }

    /** Output: nothing is written while the finger moves, and one day is when it lifts. */
    @Test
    fun `dragging the slider saves once, when the finger lifts`() {
        repository.status.value = PaydayStatus(true, Payday.DayOfMonth(1), "2027-01-01")
        render(PaydayViewModel(repository))
        val slider = compose.onNodeWithContentDescription("Day of the month")

        // Inside the track: at this width its left end lies past the edge of the test screen.
        slider.performTouchInput {
            down(percentOffset(0.1f, 0.5f))
            moveTo(center)
        }
        slider.performTouchInput { moveTo(percentOffset(0.9f, 0.5f)) }
        compose.waitForIdle()
        assertEquals(emptyList<Payday>(), repository.writes)

        slider.performTouchInput { up() }
        compose.waitForIdle()
        val day = (repository.writes.single() as Payday.DayOfMonth).day
        assertTrue("the last position was passed on, not the middle: $day", day > MIDDLE_OF_MONTH)
        slider.assert(hasStateDescription(day.toString()))
    }

    /** Input: a store that has not caught up. Output: going back to the old day is still handed over. */
    @Test
    fun `going back to the stored day is a choice too`() {
        val chosen = mutableListOf<Payday>()
        compose.setContent { CfoTheme { CfoPaydayPicker(Payday.DayOfMonth(5), chosen::add) } }

        listOf(6f, 5f).forEach { day ->
            compose.onNodeWithContentDescription("Day of the month")
                .performSemanticsAction(SemanticsActions.SetProgress) { it(day) }
        }

        assertEquals(listOf<Payday>(Payday.DayOfMonth(6), Payday.DayOfMonth(5)), chosen)
    }

    /** Input: three choices while the first is still being written. Output: the newest is written last. */
    @Test
    fun `a slow save never overwrites a newer choice`() {
        val model = PaydayViewModel(repository)
        val gate = CompletableDeferred<Unit>().also { repository.gate = it }

        listOf(6, 7, 5).forEach { model.choose(Payday.DayOfMonth(it)) }
        gate.complete(Unit)

        assertEquals(listOf<Payday>(Payday.DayOfMonth(6), Payday.DayOfMonth(5)), repository.writes)
        assertEquals(Payday.DayOfMonth(5), repository.status.value.payday)
    }

    /** Output: a day that did not reach disk does not stay on the slider. */
    @Test
    fun `a failed save puts the slider back on the stored day`() {
        repository.status.value = PaydayStatus(true, Payday.DayOfMonth(5), "2027-01-05")
        repository.failure = AppError.Storage("disk full")
        render(PaydayViewModel(repository))

        compose.onNodeWithContentDescription("Day of the month")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(25f) }

        compose.onNodeWithText("5").assertIsDisplayed()
        compose.onNodeWithText("25").assertDoesNotExist()
    }

    private fun render(model: PaydayViewModel) = compose.setContent { CfoTheme { PaydayCard(model) } }

    private class FakePayday : PaydayRepository {
        val status = MutableStateFlow(PaydayStatus(hasSalary = true))
        var failure: AppError? = null

        /** Every payday asked to be stored, in the order the writes began. */
        val writes = mutableListOf<Payday>()

        /** When set, a write waits for it. */
        var gate: CompletableDeferred<Unit>? = null

        override fun observePayday(): Flow<PaydayStatus> = status

        override suspend fun setPayday(payday: Payday): Result<Unit, AppError> {
            writes += payday
            gate?.await()
            failure?.let { return Err(it) }
            status.value = PaydayStatus(true, payday, "2026-12-31")
            return Ok(Unit)
        }
    }
}

/** A drag that ends near the right edge must save a day past this one. */
private const val MIDDLE_OF_MONTH = 20
