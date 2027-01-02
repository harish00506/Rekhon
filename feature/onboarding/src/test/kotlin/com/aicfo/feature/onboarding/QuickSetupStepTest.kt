package com.aicfo.feature.onboarding

import androidx.lifecycle.SavedStateHandle
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.Result
import com.aicfo.core.model.Account
import com.aicfo.core.model.Money
import com.aicfo.data.repository.AccountDraft
import com.aicfo.data.repository.AccountRepository
import com.aicfo.data.repository.QuickSetupRepository
import com.aicfo.domain.engines.quicksetup.QuickSetupEngineFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneId

/**
 * First-run setup keeps what was typed, once (FR-ONB-001, FR-ONB-002).
 * Why:    a rent the app could not read was left out without a word, figures typed after a Skip were
 *         thrown away, a very long one crashed the app, and Finish could save the account twice.
 * Changelog: 2027-01-02 — Created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class QuickSetupStepTest {
    private val settings = FakeSettingsStore()
    private val quickSetup = FakeQuickSetupRepository()
    private val accounts = FakeAccountRepository()
    private val demoMode = FakeDemoModeRepository()
    private val clock = FakeClock(initialZone = ZoneId.of("Asia/Kolkata"))

    /** Pins `viewModelScope` to a test dispatcher. Input: none. Output: none. */
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    /** Releases the main dispatcher. Input: none. Output: none. */
    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Result: the real ViewModel over the fakes. Input: [setup]; [accountStore]. */
    private fun viewModel(
        setup: QuickSetupRepository = quickSetup,
        accountStore: AccountRepository = accounts,
    ) = OnboardingViewModel(
        OnboardingWriter(settings, FakeConsentStore()),
        AppLockSetup(FakePinVerifier(), FakeAppLockStore()),
        FinancialSetupCoordinator(QuickSetupEngineFactory.create(), setup, accountStore, clock),
        demoMode,
        clock,
        SavedStateHandle(),
    )

    /** Result: the ViewModel on [target]. Input: the receiver; [target]. */
    private fun OnboardingViewModel.goTo(target: OnboardingStep) = apply { repeat(target.ordinal) { next() } }

    /** Presses Next. Input: the receiver. Output: none. */
    private fun OnboardingViewModel.next() = onEvent(OnboardingEvent.Next)

    /** Result: where the flow is. Input: the receiver. */
    private fun OnboardingViewModel.step() = uiState.value.step

    /** A budget worked out without the rent just typed would be wrong, so none is shown. */
    @Test
    fun `no budget is shown beside a figure that cannot be read`() {
        val viewModel = viewModel().goTo(OnboardingStep.QUICK_SETUP)
        viewModel.onEvent(OnboardingEvent.MonthlyIncomeChanged("85000"))
        assertNotNull(viewModel.uiState.value.quickSetupPlan)

        viewModel.onEvent(OnboardingEvent.RentOrEmiChanged("2.5.0"))

        assertNull(viewModel.uiState.value.quickSetupPlan)
    }

    /** Each figure that cannot be read keeps the user on the step and is the one marked. */
    @Test
    fun `a figure that cannot be read is asked about, never dropped`() {
        val events =
            mapOf<QuickSetupField, (String) -> OnboardingEvent>(
                QuickSetupField.INCOME to OnboardingEvent::MonthlyIncomeChanged,
                QuickSetupField.RENT to OnboardingEvent::RentOrEmiChanged,
                QuickSetupField.SAVINGS to OnboardingEvent::TypicalSavingsChanged,
            )
        events.forEach { (field, event) ->
            listOf("2.5.0", "1.234", ".", "-500", "about 25k", "9".repeat(40)).forEach { typed ->
                val viewModel = viewModel().goTo(OnboardingStep.QUICK_SETUP)
                viewModel.onEvent(event(typed))

                viewModel.next()

                assertEquals("$field '$typed'", OnboardingStep.QUICK_SETUP, viewModel.step())
                assertEquals(setOf(field), viewModel.uiState.value.quickSetupProblems)
            }
        }
    }

    /** Typing alone marks nothing; correcting one figure clears only its own mark. */
    @Test
    fun `a corrected figure lets the step through`() {
        val viewModel = viewModel().goTo(OnboardingStep.QUICK_SETUP)
        viewModel.onEvent(OnboardingEvent.MonthlyIncomeChanged("85000..0"))
        viewModel.onEvent(OnboardingEvent.RentOrEmiChanged("2.5.0"))
        assertTrue(viewModel.uiState.value.quickSetupProblems.isEmpty())
        viewModel.next()

        viewModel.onEvent(OnboardingEvent.MonthlyIncomeChanged("85000"))
        assertEquals(setOf(QuickSetupField.RENT), viewModel.uiState.value.quickSetupProblems)
        viewModel.onEvent(OnboardingEvent.RentOrEmiChanged("25000"))
        viewModel.next()

        assertEquals(OnboardingStep.ACCOUNT, viewModel.step())
    }

    /** Skip is the way past the step, readable or not, and blank and zero are answers. */
    @Test
    fun `skip, blank and zero are never refused`() {
        val skipped = viewModel().goTo(OnboardingStep.QUICK_SETUP)
        skipped.onEvent(OnboardingEvent.RentOrEmiChanged("2.5.0"))
        skipped.onEvent(OnboardingEvent.SkipQuickSetup)
        assertEquals(OnboardingStep.ACCOUNT, skipped.step())

        listOf("", "  ", "0").forEach {
            val viewModel = viewModel().goTo(OnboardingStep.QUICK_SETUP)
            viewModel.onEvent(OnboardingEvent.RentOrEmiChanged(it))
            viewModel.next()
            assertEquals("'$it'", OnboardingStep.ACCOUNT, viewModel.step())
        }
    }

    /** Skip, Back, then a typed income and Next: the income counts. */
    @Test
    fun `figures typed after a skip are saved`() {
        val viewModel = viewModel().goTo(OnboardingStep.QUICK_SETUP)
        viewModel.onEvent(OnboardingEvent.SkipQuickSetup)
        viewModel.onEvent(OnboardingEvent.Back)
        viewModel.onEvent(OnboardingEvent.MonthlyIncomeChanged("85000"))
        viewModel.next()
        viewModel.next()

        assertNotNull(quickSetup.savedPlan)
        assertEquals(Money(85_000_00L), settings.savedProfile?.quickSetup?.monthlyIncome)
    }

    /** Every length of figure can be typed beside an ordinary one without a crash. */
    @Test
    fun `a very long figure does not crash the step`() {
        val viewModel = viewModel().goTo(OnboardingStep.QUICK_SETUP)
        viewModel.onEvent(OnboardingEvent.MonthlyIncomeChanged("85000"))
        (1..25).forEach { viewModel.onEvent(OnboardingEvent.RentOrEmiChanged("9".repeat(it))) }
        assertNull(viewModel.uiState.value.quickSetupPlan)
        (1..25).forEach { viewModel.onEvent(OnboardingEvent.MonthlyIncomeChanged("9".repeat(it))) }
    }

    /** The screen takes a moment to leave; a tap in that moment saves nothing more. */
    @Test
    fun `a second tap on Finish saves one account`() {
        val viewModel = viewModel().goTo(OnboardingStep.ACCOUNT)
        viewModel.onEvent(OnboardingEvent.AccountNameChanged("Savings"))
        viewModel.next()
        viewModel.next()
        viewModel.onEvent(OnboardingEvent.SkipQuickSetup)
        viewModel.onEvent(OnboardingEvent.Back)

        assertEquals(1, accounts.createdDrafts.size)
        assertEquals(1, settings.completeCallCount)
        assertEquals(OnboardingStep.ACCOUNT, viewModel.step())
    }

    /** The same for the sample data. */
    @Test
    fun `a second tap on the demo loads it once`() {
        val viewModel = viewModel()
        repeat(2) { viewModel.onEvent(OnboardingEvent.StartDemo) }
        viewModel.next()

        assertEquals(1, demoMode.enterCallCount)
        assertEquals(OnboardingStep.WELCOME, viewModel.step())
    }

    /** The account was saved and the step after it failed: trying again corrects that account. */
    @Test
    fun `trying again after a failure does not add the account twice`() {
        var attachFails = true
        val failsToAttach =
            object : QuickSetupRepository by quickSetup {
                override suspend fun attachAccountToSeededRules(
                    profileId: String,
                    accountId: String,
                ): Result<Unit, AppError> =
                    if (attachFails) {
                        Err(AppError.Storage("attach"))
                    } else {
                        quickSetup.attachAccountToSeededRules(profileId, accountId)
                    }
            }
        val updated = mutableListOf<Pair<String, AccountDraft>>()
        val recordsUpdates =
            object : AccountRepository by accounts {
                override suspend fun update(
                    id: String,
                    draft: AccountDraft,
                ): Result<Account, AppError> = accounts.find(id).also { updated += id to draft }
            }
        val viewModel = viewModel(failsToAttach, recordsUpdates).goTo(OnboardingStep.ACCOUNT)
        viewModel.onEvent(OnboardingEvent.AccountNameChanged("Savngs"))
        viewModel.next()
        assertNotNull(viewModel.uiState.value.errorCode)

        attachFails = false
        viewModel.onEvent(OnboardingEvent.AccountNameChanged("Savings"))
        viewModel.next()

        assertEquals(1, accounts.createdDrafts.size)
        assertEquals(listOf("account:1" to "Savings"), updated.map { (id, draft) -> id to draft.name })
        assertEquals("account:1", quickSetup.attachedAccountId)
        assertTrue(viewModel.uiState.value.isComplete)
    }
}
