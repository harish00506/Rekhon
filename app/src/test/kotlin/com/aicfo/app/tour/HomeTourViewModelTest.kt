package com.aicfo.app.tour

import app.cash.turbine.test
import com.aicfo.app.FakeAppSettingsStore
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Result
import com.aicfo.core.common.getOrNull
import com.aicfo.core.datastore.SettingsSnapshot
import com.aicfo.core.datastore.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Tests for [HomeTourViewModel]: the tour shows once, and again only when asked for.
 *
 * Why:  a tour that comes back after Skip, or that cannot be closed, is worse than no tour.
 * What: the flag from settings, closing, replaying, and a write that fails.
 * Result: each way the tour could nag or trap a user fails here.
 * Changelog: 2026-12-31 — Created for the Home tour.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeTourViewModelTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `it is not due for someone who already uses the app`() =
        runTest {
            HomeTourViewModel(FakeAppSettingsStore()).isDue.test {
                assertFalse(awaitItem())
                expectNoEvents()
            }
        }

    @Test
    fun `closing it ends it for good, on disk too`() =
        runTest {
            val store = FakeAppSettingsStore(SettingsSnapshot(homeTourPending = true))
            val viewModel = HomeTourViewModel(store)
            viewModel.isDue.test {
                assertTrue(awaitItem())
                viewModel.finish()
                assertFalse(awaitItem())
                expectNoEvents()
            }
            assertEquals(false, store.observe().first().getOrNull()?.homeTourPending)
            // The next launch.
            HomeTourViewModel(store).isDue.test {
                assertFalse(awaitItem())
                expectNoEvents()
            }
        }

    @Test
    fun `it can be asked for again in the same session`() =
        runTest {
            val viewModel = HomeTourViewModel(FakeAppSettingsStore(SettingsSnapshot(homeTourPending = true)))
            viewModel.isDue.test {
                assertTrue(awaitItem())
                viewModel.finish()
                assertFalse(awaitItem())
                viewModel.replay()
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    /** Found on a device: a tour closed in the demo hid the one that onboarding then made due. */
    @Test
    fun `a tour made due later in the same session still shows`() =
        runTest {
            val store = FakeAppSettingsStore(SettingsSnapshot(homeTourPending = true))
            val viewModel = HomeTourViewModel(store)
            viewModel.isDue.test {
                assertTrue(awaitItem())
                viewModel.finish()
                assertFalse(awaitItem())
                // What finishing onboarding does, without going through this view model.
                store.setHomeTourPending(true)
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `it closes even when the write fails`() =
        runTest {
            val viewModel = HomeTourViewModel(ReadOnlySettingsStore())
            viewModel.isDue.test {
                assertTrue(awaitItem())
                viewModel.finish()
                assertFalse(awaitItem())
                expectNoEvents()
            }
        }

    /** A store whose tour flag is set and cannot be cleared: a full disk. */
    private class ReadOnlySettingsStore(
        inner: SettingsStore = FakeAppSettingsStore(SettingsSnapshot(homeTourPending = true)),
    ) : SettingsStore by inner {
        override suspend fun setHomeTourPending(pending: Boolean): Result<Unit, AppError> =
            Err(AppError.Storage("full"))
    }
}
