package com.aicfo.feature.transactions

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime

/**
 * Compose tests for the add-transaction screen — **FR-TXN-002's tap budget** (issue 3.1, §21.5).
 *
 * Why:  FR-TXN-002 is a MUST with a number in it: "reachable in one tap (FAB) and completable in
 *       ≤ 3 taps for a common expense (amount → category suggestion → save)". A number in a
 *       requirement is only real if something counts it, so these tests count.
 *
 *       **The budget is asserted across two files, and neither is complete alone.** The FAB is in
 *       `:app` — a feature module cannot see it (ARC-001) — so `AddTransactionFabTest` there proves
 *       the first tap reaches this screen, and these tests prove what it costs to finish once here.
 *       The arithmetic is: 1 (FAB) + 1 (Save) = **2** for a common expense, 3 with a category. Both
 *       files name this sum so neither can be read as the whole assertion.
 * What: the tap count, what is preselected, and what is hidden when it has nothing to offer.
 * Result: a change that adds a required tap fails a test rather than a review.
 * Changelog: 2026-08-02 — Created for issue 3.1.
 *            2026-12-08 — Date chips, split in the fold: the tests that encoded the old controls moved with them.
 *
 * On the JVM via Robolectric, following `:feature:accounts`'s `AccountsFlowTest`: the flow is
 * checked on every `test` run rather than only when an emulator happens to be up.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1200dp")
class AddTransactionFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Result: a string from this module's resources. Input: [id]. Output: the resolved text. */
    private fun text(id: Int): String = compose.activity.getString(id)

    // --- the tap budget ----------------------------------------------------------------------------

    @Test
    fun `a common expense is one tap on this screen — typing the amount, then Save`() {
        // Tap 1 of the budget was the FAB (AddTransactionFabTest). This is tap 2, and there is no
        // tap 3: the account is preselected and the category row is absent for a real profile.
        var taps = 0
        val events = mutableListOf<AddTransactionEvent>()
        setContent(
            state = loadedState(amountText = "250"),
            onEvent = { events += it },
        )

        compose.onNodeWithText(text(R.string.add_txn_save)).performClick().also { taps++ }

        assertEquals("one tap on this screen, two with the FAB — FR-TXN-002 allows three", 1, taps)
        assertTrue(events.contains(AddTransactionEvent.Save))
    }

    @Test
    fun `typing the amount costs no tap, and the field is there to type into`() {
        val events = mutableListOf<AddTransactionEvent>()
        setContent(state = loadedState(), onEvent = { events += it })

        // performTextInput, not performClick: the field takes focus on entry (see AmountField), so
        // reaching it is free. If the autofocus were removed this would still pass — which is why
        // `the amount field takes focus on entry` below asserts the focus directly.
        compose.onNodeWithText(text(R.string.add_txn_amount)).performTextInput("250")

        assertEquals(listOf(AddTransactionEvent.AmountChanged("250")), events)
    }

    @Test
    fun `the amount field takes focus on entry, so the keypad is already up`() {
        // The autofocus is what makes the test above honest: without it the user's first tap goes on
        // the field and the common expense costs three taps before anything is chosen. Asserted
        // directly rather than inferred, because `performTextInput` focuses the node itself and
        // would pass either way.
        setContent(state = loadedState())

        compose.onNodeWithText(text(R.string.add_txn_amount)).assertIsFocused()
    }

    @Test
    fun `choosing a category is the third tap, and only when there is one to choose`() {
        var taps = 0
        val events = mutableListOf<AddTransactionEvent>()
        setContent(
            state =
                loadedState(amountText = "1200")
                    .copy(categories = listOf(Category("category:fuel", "Fuel", CategoryNature.NEED))),
            onEvent = { events += it },
        )

        compose.onNodeWithText("Fuel").performClick().also { taps++ }
        compose.onNodeWithText(text(R.string.add_txn_save)).performClick().also { taps++ }

        assertEquals("two taps here plus the FAB is exactly FR-TXN-002's three", 2, taps)
        assertEquals(AddTransactionEvent.CategorySelected("category:fuel"), events.first())
    }

    // --- what is hidden ----------------------------------------------------------------------------

    @Test
    fun `the category row is absent for a profile with no categories`() {
        // Every real profile until issue 4.1. An empty picker reads as a broken one, and a control
        // with no options must not sit in the tap budget.
        setContent(state = loadedState())

        compose.onNodeWithText(text(R.string.add_txn_category)).assertDoesNotExist()
    }

    @Test
    fun `the account picker is absent when there is only one account`() {
        // The state most users are in after FR-ONB-001's fourth step. The ViewModel has preselected
        // it either way, so hiding the picker changes nothing about what is saved.
        setContent(state = loadedState())

        compose.onNodeWithText(text(R.string.add_txn_account)).assertDoesNotExist()
    }

    @Test
    fun `the account picker appears, and is tappable, when there are two`() {
        val events = mutableListOf<AddTransactionEvent>()
        val two =
            listOf(
                account { copy(id = "account:1") },
                account { copy(id = "account:2", name = "Cash") },
            )
        setContent(
            state = loadedState(amountText = "250").copy(accounts = two),
            onEvent = { events += it },
        )

        compose.onNodeWithText(text(R.string.add_txn_account)).assertIsDisplayed()
        compose.onNodeWithText("Cash").performClick()

        assertEquals(AddTransactionEvent.AccountSelected("account:2"), events.single())
    }

    // --- states ------------------------------------------------------------------------------------

    @Test
    fun `Save is disabled until there is an amount`() {
        setContent(state = loadedState())

        compose.onNodeWithText(text(R.string.add_txn_save)).assertIsNotEnabled()
    }

    @Test
    fun `Save is enabled once the amount is a real figure`() {
        setContent(state = loadedState(amountText = "250"))

        compose.onNodeWithText(text(R.string.add_txn_save)).assertIsEnabled()
    }

    @Test
    fun `a profile with no account is told so, and cannot save`() {
        setContent(state = AddTransactionUiState(isLoading = false, amountText = "250"))

        compose.onNodeWithText(text(R.string.add_txn_no_account)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.add_txn_save)).assertIsNotEnabled()
    }

    @Test
    fun `an error shows its message, not its code`() {
        // P-01 and §21.6: the state carries `AppError.code` and the wording comes from strings.xml.
        // A screen that rendered "not_found" would have told the user nothing and leaked an
        // internal name.
        setContent(state = loadedState().copy(errorCode = "not_found"))

        compose.onNodeWithText(text(R.string.add_txn_error_not_found)).assertIsDisplayed()
        compose.onNodeWithText("not_found").assertDoesNotExist()
    }

    @Test
    fun `an unrecognised error code falls back to the generic message`() {
        setContent(state = loadedState().copy(errorCode = "something_new"))

        compose.onNodeWithText(text(R.string.add_txn_error_unknown)).assertIsDisplayed()
    }

    @Test
    fun `Cancel leaves without saving`() {
        var cancelled = false
        val events = mutableListOf<AddTransactionEvent>()
        setContent(state = loadedState(amountText = "250"), onEvent = { events += it }, onCancel = { cancelled = true })

        // ADR-0085: the close control is the only cancel; it is announced by this label.
        compose.onNodeWithContentDescription(text(R.string.add_txn_cancel)).performClick()

        assertTrue(cancelled)
        assertTrue(events.isEmpty())
    }

    // --- transfers (issue 3.2; FR-TXN-003) ---------------------------------------------------------

    @Test
    fun `the transfer option is offered, and does not disturb the expense default`() {
        // FR-TXN-002 is specified "for a common expense", so the third option must not change what
        // the form does when the user just wants to record spending.
        setContent(state = twoAccountState())

        compose.onNodeWithText(text(R.string.add_txn_transfer)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.add_txn_expense)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.add_txn_to_account)).assertDoesNotExist()
    }

    @Test
    fun `choosing transfer reveals a To picker and hides categories`() {
        val state =
            twoAccountState(amountText = "5000")
                .copy(
                    direction = TransactionDirection.TRANSFER,
                    categories = listOf(Category("category:fuel", "Fuel", CategoryNature.NEED)),
                )
        setContent(state = state)

        compose.onNodeWithText(text(R.string.add_txn_to_account)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.add_txn_from_account)).assertIsDisplayed()
        // A transfer is not spending, so it has no category to pick (FR-TXN-003).
        compose.onNodeWithText(text(R.string.add_txn_category)).assertDoesNotExist()
        compose.onNodeWithText("Fuel").assertDoesNotExist()
    }

    @Test
    fun `the To picker does not offer the account the money is leaving`() {
        setContent(
            state = twoAccountState(amountText = "5000").copy(direction = TransactionDirection.TRANSFER),
        )

        // Both names appear under "From"; only the other one appears under "To". Asserting the
        // source is offered exactly once is what shows it was filtered out of the destinations.
        compose.onAllNodesWithText("HDFC Savings").assertCountEquals(1)
        compose.onAllNodesWithText("Cash Wallet").assertCountEquals(2)
    }

    @Test
    fun `picking a destination is one tap`() {
        val events = mutableListOf<AddTransactionEvent>()
        setContent(
            state = twoAccountState(amountText = "5000").copy(direction = TransactionDirection.TRANSFER),
            onEvent = { events += it },
        )

        compose.onAllNodesWithText("Cash Wallet").onLast().performClick()

        assertEquals(AddTransactionEvent.DestinationSelected("account:2"), events.single())
    }

    @Test
    fun `Save stays disabled until a transfer has a destination`() {
        setContent(
            state = twoAccountState(amountText = "5000").copy(direction = TransactionDirection.TRANSFER),
        )

        compose.onNodeWithText(text(R.string.add_txn_save)).assertIsNotEnabled()
    }

    @Test
    fun `Save is enabled once a transfer has both accounts and an amount`() {
        setContent(
            state =
                twoAccountState(amountText = "5000")
                    .copy(direction = TransactionDirection.TRANSFER, toAccountId = "account:2"),
        )

        compose.onNodeWithText(text(R.string.add_txn_save)).assertIsEnabled()
    }

    @Test
    fun `transfer is not offered to a profile with one account`() {
        // There is nowhere to move money to. Disabled rather than absent, so the option is
        // discoverable and its unavailability is explained by the account list beside it.
        setContent(state = loadedState(amountText = "250"))

        compose.onNodeWithText(text(R.string.add_txn_transfer)).assertIsNotEnabled()
    }

    // --- splits (issue 3.3; FR-TXN-004) ------------------------------------------------------------

    @Test
    fun `the split toggle is absent until there is an amount to divide`() {
        // FR-TXN-002's two-tap expense is asserted above; a split control the user must scroll past
        // before there is anything to split would be clutter in the middle of that budget.
        setContent(state = loadedState())

        compose.onNodeWithText(text(R.string.add_txn_split)).assertDoesNotExist()
    }

    @Test
    fun `the split toggle is never offered for a transfer`() {
        // Moving money between your own accounts is not spending, so there is nothing to attribute
        // across categories (FR-TXN-003 vs FR-TXN-004).
        setContent(
            state = twoAccountState(amountText = "1000").copy(direction = TransactionDirection.TRANSFER),
        )

        compose.onNodeWithText(text(R.string.add_txn_split)).assertDoesNotExist()
    }

    @Test
    fun `the split toggle is offered in the fold once an amount is entered`() {
        setContent(state = loadedState(amountText = "1000"))

        // Screen review 2026-12-08: the rarest choice waits in the fold, which names it.
        compose.onNodeWithText(text(R.string.add_txn_split)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.add_txn_details_split)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.add_txn_split)).performScrollTo().assertIsDisplayed()
        // Off by default — splitting is opt-in, so the common expense is untouched.
        compose.onNodeWithText(text(R.string.add_txn_split_remaining)).assertDoesNotExist()
    }

    @Test
    fun `turning splitting on is one tap and reveals the editor`() {
        val events = mutableListOf<AddTransactionEvent>()
        setContent(state = loadedState(amountText = "1000"), onEvent = { events += it })

        compose.onNodeWithText(text(R.string.add_txn_details_split)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.add_txn_split)).performScrollTo().performClick()

        assertEquals(SplitEvent.SplitToggled(true), events.single())
    }

    @Test
    fun `the editor shows a line per input, the running remainder, and both actions`() {
        setContent(state = splitState(lines = listOf("600", "")))

        compose.onAllNodesWithText(text(R.string.add_txn_split_line_amount)).assertCountEquals(2)
        compose.onNodeWithText(text(R.string.add_txn_split_remaining)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.add_txn_split_add_line)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.add_txn_split_evenly)).assertIsDisplayed()
    }

    @Test
    fun `the remainder is rendered as a formatted amount, not a raw figure`() {
        // P-06: Indian digit grouping stays in MoneyFormatter, and the remainder is a label plus a
        // CfoAmountText rather than an amount interpolated into a sentence.
        setContent(state = splitState(amountText = "123456.78", lines = listOf("", "")))

        // The amount box shows the same grouped figure since 2026-12-25, so it is left out here.
        compose.onNode(hasText("₹1,23,456.78", substring = true) and hasSetTextAction().not()).assertIsDisplayed()
    }

    @Test
    fun `a balanced split shows nothing remaining and enables Save`() {
        setContent(state = splitState(lines = listOf("600", "400")))

        compose.onNodeWithText("₹0.00", substring = true).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.add_txn_save)).assertIsEnabled()
    }

    @Test
    fun `an unbalanced split disables Save`() {
        setContent(state = splitState(lines = listOf("600", "300")))

        compose.onNodeWithText(text(R.string.add_txn_save)).assertIsNotEnabled()
        compose.onNodeWithText("₹100.00", substring = true).assertIsDisplayed()
    }

    @Test
    fun `typing in a line hands up its index`() {
        val events = mutableListOf<AddTransactionEvent>()
        setContent(state = splitState(lines = listOf("600", "")), onEvent = { events += it })

        compose.onAllNodesWithText(text(R.string.add_txn_split_line_amount)).onLast().performTextInput("4")

        assertEquals(SplitEvent.SplitLineAmountChanged(1, "4"), events.single())
    }

    @Test
    fun `each action on the editor is one tap`() {
        val events = mutableListOf<AddTransactionEvent>()
        setContent(state = splitState(lines = listOf("600", "400")), onEvent = { events += it })

        compose.onNodeWithText(text(R.string.add_txn_split_add_line)).performClick()
        compose.onNodeWithText(text(R.string.add_txn_split_evenly)).performClick()
        compose.onAllNodesWithContentDescription(text(R.string.add_txn_split_remove_line)).onFirst().performClick()

        assertEquals(
            listOf(
                SplitEvent.SplitLineAdded,
                SplitEvent.SplitEvenly,
                SplitEvent.SplitLineRemoved(0),
            ),
            events,
        )
    }

    @Test
    fun `splitting hides the parent's category row and gives each line its own`() {
        // The lines carry the categories now (FR-TXN-004). One chip row per line, and none for the
        // parent — which for two lines and one category means the chip appears exactly twice.
        setContent(
            state =
                splitState(lines = listOf("600", "400"))
                    .copy(categories = listOf(Category("category:fuel", "Fuel", CategoryNature.NEED))),
        )

        compose.onNodeWithText(text(R.string.add_txn_category)).assertDoesNotExist()
        compose.onAllNodesWithText("Fuel").assertCountEquals(2)
    }

    @Test
    fun `picking a category on a line hands up that line's index`() {
        val events = mutableListOf<AddTransactionEvent>()
        setContent(
            state =
                splitState(lines = listOf("600", "400"))
                    .copy(categories = listOf(Category("category:fuel", "Fuel", CategoryNature.NEED))),
            onEvent = { events += it },
        )

        compose.onAllNodesWithText("Fuel").onLast().performClick()

        assertEquals(SplitEvent.SplitLineCategorySelected(1, "category:fuel"), events.single())
    }

    // --- fixtures ----------------------------------------------------------------------------------

    /**
     * Result: a loaded state with splitting on and [lines] typed into the editor.
     * Input:  [amountText]; [lines] — one entry per line. Output: [AddTransactionUiState].
     */
    private fun splitState(
        amountText: String = "1000",
        lines: List<String>,
    ) = loadedState(amountText = amountText).copy(
        isSplit = true,
        splitLines = lines.map { SplitLineInput(amountText = it) },
    )

    /**
     * Result: the loaded state for a profile with two accounts — the minimum a transfer needs.
     * Input:  [amountText]. Output: [AddTransactionUiState].
     */
    private fun twoAccountState(amountText: String = "") =
        AddTransactionUiState(
            amountText = amountText,
            isLoading = false,
            accounts =
                listOf(
                    account { copy(id = "account:1", name = "HDFC Savings") },
                    account { copy(id = "account:2", name = "Cash Wallet") },
                ),
            selectedAccountId = "account:1",
        )

    /**
     * Renders the stateless body.
     * Why:    the body rather than [AddTransactionScreen], so no Hilt, no database and no navigator
     *         stand between the assertion and the layout.
     * Result: the composition is set. Input: [state], [onEvent], [onCancel]. Output: none.
     */
    private fun setContent(
        state: AddTransactionUiState,
        onEvent: (AddTransactionEvent) -> Unit = {},
        onCancel: () -> Unit = {},
    ) {
        compose.setContent {
            CfoTheme {
                AddTransactionContent(uiState = state, onEvent = onEvent, onCancel = onCancel)
            }
        }
    }

    // --- future dating (issue 3.4; FR-TXN-010) -----------------------------------------------------

    @Test
    fun `the date reads Today and costs the common expense no tap`() {
        // The whole bargain of this field: a user who wants next Tuesday pays two taps for it, and
        // everybody else pays nothing. The tap-count test above is the other half of the guard.
        setContent(state = loadedState(amountText = "250"))

        compose.onNodeWithText(text(R.string.add_txn_date)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.add_txn_date_today)).assertIsDisplayed()
    }

    @Test
    fun `Other day asks to open the picker rather than changing anything`() {
        val events = mutableListOf<AddTransactionEvent>()
        setContent(state = loadedState(amountText = "250"), onEvent = { events += it })

        compose.onNodeWithText(text(R.string.add_txn_date_other)).performClick()

        assertEquals(listOf<AddTransactionEvent>(ScheduleEvent.DatePickerOpened), events)
    }

    @Test
    fun `Yesterday and Today are one tap each, with no calendar`() {
        // Screen review 2026-12-08 (Hick, Fitts): yesterday's spend typed the next morning is the
        // common back-dated entry. Today sends today, which the reducer folds back to `null`.
        val events = mutableListOf<AddTransactionEvent>()
        val today = LocalDate.parse("2026-08-02")
        setContent(
            state = loadedState(amountText = "250").copy(todayInProfileZone = today),
            onEvent = { events += it },
        )

        compose.onNodeWithText(text(R.string.add_txn_date_yesterday)).performClick()
        compose.onNodeWithText(text(R.string.add_txn_date_today)).performClick()

        assertEquals(
            listOf<AddTransactionEvent>(
                ScheduleEvent.DateSelected(LocalDate.parse("2026-08-01")),
                ScheduleEvent.DateSelected(today),
            ),
            events,
        )
    }

    @Test
    fun `a chosen date replaces Today with a readable date, not the ISO string`() {
        // The same formatter the list headers use, so the button and the header agree (TIM-002).
        setContent(
            state = loadedState(amountText = "25000").copy(bookedOn = LocalDate.parse("2026-08-10")),
        )

        // Today and Yesterday stay offered; the third chip names the chosen day instead of "Other day".
        compose.onNodeWithText(text(R.string.add_txn_date_other)).assertDoesNotExist()
        compose.onNodeWithText("2026-08-10").assertDoesNotExist()
        compose.onNodeWithText(TransactionLabels.dayHeader("2026-08-10")).assertIsDisplayed()
    }

    @Test
    fun `the picker is not rendered until the user asks for it`() {
        setContent(state = loadedState(amountText = "250"))

        compose.onNodeWithText(text(R.string.add_txn_date_confirm)).assertDoesNotExist()
    }

    @Test
    fun `the picker renders when the state says it is open`() {
        setContent(
            state =
                loadedState(amountText = "250").copy(
                    isDatePickerOpen = true,
                    todayInProfileZone = LocalDate.parse("2026-08-02"),
                ),
        )

        compose.onNodeWithText(text(R.string.add_txn_date_confirm)).assertIsDisplayed()
    }

    // --- merchant and time of day (FR-TXN-001) -----------------------------------------------------

    @Test
    fun `the merchant field is on the form, so a row can say what it was`() {
        // Before this, `merchant` was written only by the demo dataset, so a real profile's rows fell
        // through to "Uncategorised" unless the user typed a note.
        val events = mutableListOf<AddTransactionEvent>()
        setContent(state = loadedState(amountText = "250"), onEvent = { events += it })

        // ADR-0085: the optional details open with one tap first.
        compose.onNodeWithText(text(R.string.add_txn_details_split)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.add_txn_merchant)).performTextInput("Big Bazaar")

        assertTrue(events.any { it == AddTransactionEvent.MerchantChanged("Big Bazaar") })
    }

    @Test
    fun `a transfer is offered no merchant field`() {
        setContent(
            state = loadedState(amountText = "10000").copy(direction = TransactionDirection.TRANSFER),
        )

        compose.onNodeWithText(text(R.string.add_txn_merchant)).assertDoesNotExist()
    }

    @Test
    fun `the time reads Now beside the date, and costs no tap`() {
        setContent(state = loadedState(amountText = "250"))

        compose.onNodeWithText(text(R.string.add_txn_date_today)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.add_txn_time_now)).assertIsDisplayed()
    }

    @Test
    fun `a picked time replaces Now with a localised clock time`() {
        setContent(state = loadedState(amountText = "250").copy(bookedAt = LocalTime.of(8, 30)))

        compose.onNodeWithText(text(R.string.add_txn_time_now)).assertDoesNotExist()
        compose.onNodeWithText(TransactionLabels.timeOfDay(LocalTime.of(8, 30))).assertIsDisplayed()
    }

    @Test
    fun `a future day shows its own midnight rather than Now`() {
        // "Now" would be a lie on a day that has not happened; midnight is the instant it will be
        // stamped with, and it is fixed, so it can be shown.
        setContent(
            state = loadedState(amountText = "250").copy(bookedOn = LocalDate.parse("2026-08-10")),
        )

        compose.onNodeWithText(text(R.string.add_txn_time_now)).assertDoesNotExist()
        compose.onNodeWithText(TransactionLabels.timeOfDay(LocalTime.MIDNIGHT)).assertIsDisplayed()
    }

    @Test
    fun `tapping the time asks to open its picker`() {
        val events = mutableListOf<AddTransactionEvent>()
        setContent(state = loadedState(amountText = "250"), onEvent = { events += it })

        compose.onNodeWithText(text(R.string.add_txn_time_now)).performClick()

        assertEquals(listOf<AddTransactionEvent>(ScheduleEvent.TimePickerOpened), events)
    }

    @Test
    fun `the time picker is not rendered until the user asks for it`() {
        setContent(state = loadedState(amountText = "250"))

        compose.onNodeWithText(text(R.string.add_txn_time_confirm)).assertDoesNotExist()
    }

    // --- Stage-1 auto-categorisation (issue 4.2; SRS §8.1, P-02, P-07) -----------------------------

    /**
     * P-02 on the screen that needs it most.
     * Input:  a state carrying a suggestion for Fuel.
     * Output: the chip is selected **and** the reason is on screen, naming the rule by its id. The
     *         id is asserted verbatim because that is the point of it — a citation into the
     *         knowledge base, not a paraphrase.
     */
    @Test
    fun `a suggested category shows which rule proposed it`() {
        setContent(state = suggestedState())

        compose.onNodeWithText(text(R.string.add_txn_category_suggested).format("Fuel"))
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("How is this worked out?").performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.add_txn_category_rule).format("CLS-MER-008"))
            .performScrollTo().assertIsDisplayed()
    }

    /**
     * P-07 on the screen that needs it most.
     * Input:  a tap on the dismiss action beside the suggestion.
     * Output: the event that withdraws it. A proposal the user cannot refuse is a decision, and this
     *         is the control that makes it a proposal.
     */
    @Test
    fun `the suggestion can be refused`() {
        val events = mutableListOf<AddTransactionEvent>()
        setContent(state = suggestedState(), onEvent = { events += it })

        compose.onNodeWithText(text(R.string.add_txn_category_suggestion_dismiss)).performClick()

        assertEquals(listOf<AddTransactionEvent>(AddTransactionEvent.SuggestionDismissed), events)
    }

    /**
     * Input:  the ordinary state, where Stage 1 has proposed nothing.
     * Output: no suggestion row at all. An unfamiliar merchant is the common case, so silence — not
     *         an empty line reserving space — is what it has to look like.
     */
    @Test
    fun `no suggestion renders no suggestion row`() {
        setContent(
            state =
                loadedState(amountText = "1200")
                    .copy(categories = listOf(Category("category:fuel", "Fuel", CategoryNature.NEED))),
        )

        compose.onNodeWithText(text(R.string.add_txn_category_suggestion_dismiss)).assertDoesNotExist()
    }

    /**
     * Result: the state after Stage 1 proposed Fuel for a fuel merchant and pre-selected its chip.
     *         Input: none. Output: [AddTransactionUiState].
     */
    private fun suggestedState() =
        loadedState(amountText = "1200").copy(
            categories = listOf(Category("category:fuel", "Fuel", CategoryNature.NEED)),
            selectedCategoryId = "category:fuel",
            merchant = "IOCL PETROL PUMP",
            suggestion = CategorySuggestionUi("category:fuel", "Fuel", "CLS-MER-008"),
        )

    /**
     * Result: the state a user sees after the screen loads with one account and no categories — what
     *         every real profile has today. Input: [amountText]. Output: [AddTransactionUiState].
     */
    private fun loadedState(amountText: String = "") =
        AddTransactionUiState(
            amountText = amountText,
            isLoading = false,
            accounts = listOf(account()),
            selectedAccountId = "account:1",
            // Issue 3.4: the bound the ViewModel supplies from the injected clock. Fixed here so the
            // date assertions cannot drift with the wall clock (P-08).
            todayInProfileZone = LocalDate.parse("2026-08-02"),
        )
}
