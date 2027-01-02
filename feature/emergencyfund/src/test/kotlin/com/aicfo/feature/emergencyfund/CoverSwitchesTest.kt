package com.aicfo.feature.emergencyfund

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.EmergencyCoverChoice
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Two switches moved one after the other, over the real screen and ViewModel (ADR-0094).
 * Why:    the fund takes a moment to be worked out again. Until then the screen still shows the old
 *         switches, and each tap saved all three as shown, so the second undid the first.
 * Changelog: 2027-01-02 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class CoverSwitchesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val repository = FakeEmergencyFundRepository()

    @Test
    fun `a second switch keeps the first`() =
        runTest {
            repository.emit(FakeEmergencyFundRepository.plan(cover = FakeEmergencyFundRepository.COVER))
            val viewModel = EmergencyFundViewModel(repository, FakeBillRepository())
            compose.setContent { CfoTheme { EmergencyFundScreen({}, {}, viewModel) } }

            compose.onNodeWithText("Wants, ₹9,000.00 a month").performScrollTo().performClick()
            compose.onNodeWithText("Investments, ₹10,000.00 a month").performScrollTo().performClick()
            compose.waitForIdle()

            assertEquals(EmergencyCoverChoice(wants = true, investments = true), repository.stored)
        }
}
