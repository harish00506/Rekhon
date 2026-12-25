package com.aicfo.app.navigation

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * What a notification or widget tap opens (NTF-003, SEC-002).
 *
 * Why:  the activity is exported and the graph exists only after the PIN, so three things can go
 *       wrong: an unknown action reaching a screen, a request lost behind the lock, and a request
 *       that keeps firing.
 * What: the action list, waiting, opening once, Back, the lock closing late, and onboarding.
 * Result: a tap opens the screen it named, once.
 * Changelog: 2026-12-25 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class OpenRequestedScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val viewModel = OpenTargetViewModel()
    private lateinit var navController: NavHostController

    /** Whether the graph is composed, as `AppLockGate` decides in the app. */
    private var isUnlocked by mutableStateOf(true)

    /** Input: [start] — the first destination. Output: a graph of stand-in screens behind a gate. */
    private fun graph(start: CfoRoute = CfoRoute.Dashboard) =
        compose.setContent {
            if (isUnlocked) {
                navController = rememberNavController()
                OpenRequestedScreen(navController, viewModel)
                NavHost(navController, startDestination = start) {
                    composable<CfoRoute.Onboarding> { Text("onboarding") }
                    composable<CfoRoute.Dashboard> { Text("home") }
                    composable<CfoRoute.Budgets> { Text("budgets") }
                    composable<CfoRoute.AccountEditor> { Text("editor") }
                }
            }
        }

    /** Input: [text]. Output: asserts that stand-in screen is showing. */
    private fun assertShowing(text: String) {
        compose.waitForIdle()
        compose.onNodeWithText(text).assertIsDisplayed()
    }

    /** Input: none. Output: more time than a request takes to count as shown. */
    private fun settle() {
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
    }

    @Test
    fun `only the listed actions name a screen`() {
        assertEquals(OpenTarget.entries.size, OpenTarget.entries.map { it.action }.distinct().size)
        OpenTarget.entries.forEach { assertEquals(it, OpenTarget.fromAction(it.action)) }
        listOf(null, "", "android.intent.action.MAIN", "com.aicfo.app.action.OPEN_ERASE").forEach {
            assertNull(OpenTarget.fromAction(it))
        }
    }

    @Test
    fun `a request made before the unlock opens its screen after it, once`() {
        isUnlocked = false
        viewModel.request(OpenTarget.BUDGETS.action)
        graph()
        isUnlocked = true

        assertShowing("budgets")
        settle()
        assertNull(viewModel.target.value)
        compose.runOnUiThread { navController.popBackStack() }
        assertShowing("home")
    }

    @Test
    fun `a tap leaves the screen underneath one Back away`() {
        graph()
        compose.runOnUiThread { navController.navigate(CfoRoute.AccountEditor()) }
        assertShowing("editor")

        viewModel.request(OpenTarget.HOME.action)

        assertShowing("home")
        compose.runOnUiThread { navController.popBackStack() }
        assertShowing("editor")
    }

    @Test
    fun `a lock that closes just after the tap does not lose it`() {
        compose.mainClock.autoAdvance = false
        graph()
        compose.mainClock.advanceTimeBy(100)
        viewModel.request(OpenTarget.BUDGETS.action)
        compose.mainClock.advanceTimeBy(100)
        isUnlocked = false
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(OpenTarget.BUDGETS, viewModel.target.value)

        isUnlocked = true
        compose.mainClock.autoAdvance = true

        assertShowing("budgets")
    }

    @Test
    fun `during onboarding a request is dropped`() {
        viewModel.request(OpenTarget.BUDGETS.action)
        graph(start = CfoRoute.Onboarding)

        assertShowing("onboarding")
        assertNull(viewModel.target.value)
    }

    @Test
    fun `an ordinary launch does not cancel a waiting request, and a newer one replaces it`() {
        viewModel.request(OpenTarget.BUDGETS.action)
        viewModel.request("android.intent.action.MAIN")
        assertEquals(OpenTarget.BUDGETS, viewModel.target.value)

        viewModel.request(OpenTarget.GOALS.action)
        viewModel.opened(OpenTarget.BUDGETS)
        assertEquals(OpenTarget.GOALS, viewModel.target.value)
    }
}
