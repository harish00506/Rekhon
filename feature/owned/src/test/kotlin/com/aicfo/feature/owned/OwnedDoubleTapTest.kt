package com.aicfo.feature.owned

import com.aicfo.core.common.FakeClock
import com.aicfo.domain.engines.ownership.types.ItemKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * A second tap while the first save is still running (ADR-0090; ARC-004).
 * Why:    every other test lets a save finish before the next event, so none could see a thing stored twice.
 * Changelog: 2027-01-02 — Created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OwnedDoubleTapTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeOwnershipRepository().apply { writeMillis = SLOW_MILLIS }
    private val buyList = FakeBuyList()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `each form is stored once however often Save is tapped`() =
        runTest(dispatcher) {
            val forms =
                listOf(
                    OwnedForm.Item(null, "Laptop", ItemKind.LAPTOP, "2026-01-05"),
                    OwnedForm.Renewal(label = "example.in", dueOn = "2027-03-01"),
                    OwnedForm.Care(OwnedFixtures.HEADSET_ID, doneOn = "2026-12-01"),
                )
            val model = viewModel()
            forms.forEachIndexed { index, form ->
                model.onEvent(OwnedEvent.Open(form))
                repeat(2) { model.onEvent(OwnedEvent.Save) }
                advanceUntilIdle()

                assertEquals("$form", index + 1, repository.writes.size)
                assertNull(model.uiState.value.form)
            }
        }

    @Test
    fun `a replacement goes on the buy list once`() =
        runTest(dispatcher) {
            val model = viewModel()
            advanceUntilIdle()

            repeat(2) { model.onEvent(OwnedEvent.PutOnBuyList(OwnedFixtures.HEADSET_ID)) }
            advanceUntilIdle()

            assertEquals(1, buyList.added.size)
        }

    @Test
    fun `two different actions both happen`() =
        runTest(dispatcher) {
            val model = viewModel()

            model.onEvent(OwnedEvent.RemoveCare("care:1"))
            model.onEvent(OwnedEvent.RemoveItem("item:1"))
            advanceUntilIdle()

            assertEquals(listOf<Any>("removeCare:care:1", "removeItem:item:1"), repository.writes)
        }

    /** Result: the screen's state holder over the slow fake. */
    private fun viewModel() = OwnedViewModel(repository, buyList, FakeClock())

    private companion object {
        const val SLOW_MILLIS = 100L
    }
}
