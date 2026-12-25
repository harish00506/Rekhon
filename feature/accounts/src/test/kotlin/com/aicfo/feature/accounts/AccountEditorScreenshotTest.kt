package com.aicfo.feature.accounts

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.Money
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for the account editor — light, dark and 200% font (ADR-0082; §21.5).
 *
 * Why:  this is the longest form in the app and the only one that **grows a section when the type
 *       changes** (issues 6.1 and 6.2): picking CREDIT_CARD adds six fields, LOAN adds five. A
 *       form that is correct field by field can still be unusable as a whole — the editor's own
 *       comment says it scrolls because at 200% font it is taller than any phone, and a render is
 *       what checks that claim rather than restating it.
 * What: the blank create form, and the loan form filled in, in the three configurations.
 * Result: a visual diff fails the build when the form's layout or its type-specific sections move
 *         unintentionally, and `docs/screens/SCREENS.md` has a current picture of both states.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 *
 * Record with `./gradlew :feature:accounts:recordPaparazziDebug`; the rules that make re-recording
 * safe are in `docs/testing/screenshot-tests.md`.
 */
class AccountEditorScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: the blank create form. Output: records/verifies the baseline. */
    @Test
    fun create_light() {
        paparazzi.snapshot { Screen(AccountEditorUiState(), darkTheme = false) }
    }

    /** Input: the blank create form in dark mode. Output: proves the fields are genuinely themed. */
    @Test
    fun create_dark() {
        paparazzi.snapshot { Screen(AccountEditorUiState(), darkTheme = true) }
    }

    /**
     * Input:  the blank create form at a 2x font scale.
     * Output: the accessibility case. A text field whose label and value share a line is the shape
     *         that breaks first at 200%, and this screen has eleven of them.
     */
    @Test
    fun create_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(AccountEditorUiState(), darkTheme = false) }
    }

    /**
     * Input:  an existing loan with its terms entered (FR-ACC-003).
     * Output: the type-specific section, which no other screen in the app has. It is rendered
     *         because the type is LOAN and for no other reason — `showsLoanFields` is an exact type
     *         match, deliberately not `type.isLiability`, which would hand a credit card a tenure.
     */
    @Test
    fun loanTerms_light() {
        paparazzi.snapshot { Screen(loanEditor(), darkTheme = false) }
    }

    /** Input: an edit whose balance was changed. Output: the one-line type and what saving will do. */
    @Test
    fun balanceChanged_light() {
        paparazzi.snapshot { Screen(bankEditor(), darkTheme = false) }
    }

    /** Input: a new account with a balance typed. Output: the day it is from, and the commas. */
    @Test
    fun createWithBalance_light() {
        val typed =
            AccountEditorUiState(
                name = "HDFC Savings",
                openingBalanceText = "4500000",
                balanceDateText = "2026-12-22",
                todayIsoDate = "2026-12-25",
            )
        paparazzi.snapshot { Screen(typed, darkTheme = false) }
    }

    /** Input: a card refused at Save. Output: each problem on its own field. */
    @Test
    fun cardProblems_light() {
        val refused = cardEditor().run { refused(findProblems()) }
        paparazzi.snapshot { Screen(refused, darkTheme = false) }
    }

    /** Input: the same card at a 2x font scale. Output: the error sentences wrap rather than clip. */
    @Test
    fun cardProblems_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        val refused = cardEditor().run { refused(findProblems()) }
        paparazzi.snapshot { Screen(refused, darkTheme = false) }
    }

    /** Result: a bank account holding ₹45,00,000, retyped as ₹44,99,500. Input: none. Output: the state. */
    private fun bankEditor(): AccountEditorUiState =
        AccountEditorUiState(
            id = "account:hdfc",
            name = "HDFC Savings",
            institution = "HDFC Bank",
            openingBalanceText = "4499500",
            loadedBalance = Money(45_00_000_00L),
            hasMovement = true,
        )

    /** Result: an existing card with a bad day and a missing one. Input: none. Output: the state. */
    private fun cardEditor(): AccountEditorUiState =
        AccountEditorUiState(
            id = "account:icici",
            name = "ICICI Amazon Pay",
            type = AccountType.CREDIT_CARD,
            openingBalanceText = "18240",
            creditLimitText = "200000",
            statementDayText = "45",
        )

    /**
     * An existing home loan, mid-edit.
     *
     * Why:    the rate is typed in **percent** here and stored in basis points at save (MNY-002),
     *         and the amounts are held as text because `"8."` is a legitimate thing to have on
     *         screen and is not a number yet. The fixture states exactly what a user would have
     *         typed, so the render is a picture of the real form rather than of a parsed model.
     * Result: the state. Input: none. Output: [AccountEditorUiState].
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun loanEditor(): AccountEditorUiState =
        AccountEditorUiState(
            id = "account:sbi-home",
            name = "SBI Home Loan",
            type = AccountType.LOAN,
            institution = "State Bank of India",
            openingBalanceText = "4500000",
            principalText = "4500000",
            annualRateText = "8.5",
            tenureMonthsText = "240",
            firstEmiDateText = "2026-11-05",
            isLoading = false,
        )

    /**
     * The screen under one theme.
     * Why:    no wrapping `Column` and no padding — `AccountEditorContent` applies its own, and
     *         wrapping renders a screen the app never draws (ADR-0066 §3).
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: AccountEditorUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                AccountEditorContent(uiState = uiState, onEvent = {}, onCancel = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f
    }
}
