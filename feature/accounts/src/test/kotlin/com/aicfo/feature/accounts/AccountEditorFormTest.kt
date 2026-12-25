package com.aicfo.feature.accounts

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.DateFormatter
import com.aicfo.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * How the account form shows errors, a changed balance and the type (UX review 2026-12-24).
 * Why:    on a short screen, because every one of these was a thing out of the user's sight.
 * Changelog: 2026-12-24 — Created.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h600dp")
class AccountEditorFormTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val existing =
        AccountEditorUiState(
            id = "account:1",
            name = "HDFC Savings",
            openingBalanceText = "500",
            loadedBalance = Money(1_000_00L),
            hasMovement = true,
        )

    /** Result: a string from this module's resources. Input: [id]; [args]. Output: the resolved text. */
    private fun text(
        id: Int,
        vararg args: Any,
    ): String = compose.activity.getString(id, *args)

    @Test
    fun `a refused Save scrolls to the field that is wrong`() {
        val state = mutableStateOf(AccountEditorUiState(name = "Card", type = AccountType.CREDIT_CARD))
        render(state)
        compose.onNodeWithText(text(R.string.account_editor_save)).performScrollTo()

        state.value = state.value.refused(mapOf(CardField.STATEMENT_DAY to FieldProblem.DAY))
        compose.waitForIdle()

        // No scrolling by the test: being on screen already is the behaviour.
        compose.onNodeWithText(text(R.string.account_editor_problem_day)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.account_editor_error_validation)).assertDoesNotExist()
    }

    @Test
    fun `an error with no field is shown beside Save`() {
        val state = mutableStateOf(existing)
        render(state)

        state.value = existing.copy(errorCode = "storage")
        compose.waitForIdle()

        compose.onNodeWithText(text(AccountLabels.errorMessage("storage"))).assertIsDisplayed()
    }

    @Test
    fun `a changed balance says what saving will do`() {
        val state = mutableStateOf(existing)
        render(state)
        compose.onNodeWithText("500.00", substring = true).performScrollTo().assertIsDisplayed()

        state.value = existing.copy(hasMovement = false)
        compose.waitForIdle()
        compose.onNodeWithText(text(R.string.account_editor_change_corrects)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `an existing account shows its type on one line until Change is tapped`() {
        val events = mutableListOf<AccountEditorEvent>()
        render(mutableStateOf(existing), events)
        val cash = text(AccountLabels.typeLabel(AccountType.CASH))
        compose.onNodeWithText(cash).assertDoesNotExist()

        compose.onNodeWithText(text(R.string.account_editor_type_change)).performClick()
        compose.onNodeWithText(cash).performScrollTo().performClick()

        assertEquals(listOf(AccountEditorEvent.TypeChanged(AccountType.CASH)), events)
        compose.onNodeWithText(text(R.string.account_editor_type_change)).assertIsDisplayed()
    }

    @Test
    fun `a new account asks which day the balance is from once there is one`() {
        val state = mutableStateOf(AccountEditorUiState(balanceDateText = "2026-12-22", todayIsoDate = "2026-12-25"))
        render(state)
        compose.onNodeWithText(text(R.string.account_editor_balance_date)).assertDoesNotExist()

        state.value = state.value.copy(openingBalanceText = "50000")
        compose.waitForIdle()

        compose.onNodeWithText(text(R.string.account_editor_balance_date)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(DateFormatter.day("2026-12-22")).assertIsDisplayed()
    }

    @Test
    fun `an existing account is never asked for the day`() {
        render(mutableStateOf(existing))

        compose.onNodeWithText(text(R.string.account_editor_balance_date)).assertDoesNotExist()
    }

    @Test
    fun `discarding a form is the user's choice`() {
        val chosen = mutableListOf<String>()
        compose.setContent { CfoTheme { DiscardDialog({ chosen += "discard" }, { chosen += "keep" }) } }

        compose.onNodeWithText(text(R.string.account_editor_discard_keep)).performClick()
        compose.onNodeWithText(text(R.string.account_editor_discard_confirm)).performClick()

        assertEquals(listOf("keep", "discard"), chosen)
    }

    /** Result: the form on screen. Input: [state]; [events] — collects what goes up. Output: none. */
    private fun render(
        state: androidx.compose.runtime.State<AccountEditorUiState>,
        events: MutableList<AccountEditorEvent> = mutableListOf(),
    ) = compose.setContent {
        CfoTheme { AccountEditorContent(uiState = state.value, onEvent = { events += it }, onCancel = {}) }
    }
}
