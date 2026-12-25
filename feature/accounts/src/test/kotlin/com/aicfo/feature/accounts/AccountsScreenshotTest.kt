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
 * Screenshot tests for the accounts list — light, dark and 200% font (ADR-0082; §21.5).
 *
 * Why:  this screen is where FR-ACC-001's eleven account types meet one list, and where P-03's
 *       "absence is a prompt, never a zero" is a *visual* claim: a card with no terms and a card
 *       at 0% utilisation are the same row to a state test and completely different pictures to a
 *       user. There is no emulator here, so a render is the only way anyone sees which one shipped.
 * What: a loaded list spanning an asset, a liability and an investment account, plus the empty
 *       invitation a new user actually meets first.
 * Result: a visual diff fails the build when the list's layout, theming or prompts change
 *         unintentionally, and `docs/screens/SCREENS.md` has a current picture of the screen.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 *
 * Record with `./gradlew :feature:accounts:recordPaparazziDebug`; verify with `verifyPaparazziDebug`.
 * Baselines are committed — **a screenshot test with no committed baseline checks nothing.** The
 * rules that make re-recording safe are in `docs/testing/screenshot-tests.md`.
 */
class AccountsScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned for the reason the dashboard's test records: the renderer's platform version
            // decides the pixels, so leaving it floating would make baselines change under an
            // unrelated SDK update — a diff nobody caused and nobody can review.
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: three accounts of three different natures. Output: records/verifies the baseline. */
    @Test
    fun loaded_light() {
        paparazzi.snapshot { Screen(loaded(), darkTheme = false) }
    }

    /**
     * Input:  the same list in dark mode.
     * Output: proves the rows are genuinely themed — a balance colour falling back to a default
     *         looks fine until the two renders sit side by side.
     */
    @Test
    fun loaded_dark() {
        paparazzi.snapshot { Screen(loaded(), darkTheme = true) }
    }

    /**
     * Input:  the same list at a 2x font scale.
     * Output: the accessibility case §21.5 and the Definition of Done ask for. Each row carries a
     *         name, an institution and an amount on one line, which is the shape that clips first.
     */
    @Test
    fun loaded_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(loaded(), darkTheme = false) }
    }

    /** Input: a balance being corrected. Output: the panel under the account it belongs to. */
    @Test
    fun correcting_light() {
        val list = loaded()
        val open = ReconcileState(account = list.accounts.first(), statementText = "75000")
        paparazzi.snapshot { Screen(list.copy(reconciling = open), darkTheme = false) }
    }

    /** Input: a card's debt being corrected. Output: a sentence instead of a signed figure. */
    @Test
    fun correctingDebt_light() {
        val list = loaded()
        val open = ReconcileState(account = list.accounts[1], statementText = "18000")
        paparazzi.snapshot { Screen(list.copy(reconciling = open), darkTheme = false) }
    }

    /**
     * Input:  a user with no accounts at all.
     * Output: the first screen a new user meets after onboarding. It must read as an invitation
     *         rather than as a screen that failed to load, which is a judgement only a picture
     *         settles.
     */
    @Test
    fun empty_light() {
        paparazzi.snapshot { Screen(AccountsUiState(isLoading = false), darkTheme = false) }
    }

    /**
     * A loaded list spanning the three natures FR-ACC-005 distinguishes.
     *
     * Why:    one of each kind, because the row renders differently for each: an asset shows its
     *         derived balance, a credit card with no terms entered shows a prompt rather than a 0%
     *         bar (P-03), and an investment account with nothing priced shows a prompt rather than
     *         ₹0 across 0 holdings.
     * Result: the state. Input: none. Output: [AccountsUiState].
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun loaded(): AccountsUiState =
        AccountsUiState(
            isLoading = false,
            accounts =
                listOf(
                    account {
                        copy(
                            id = "account:hdfc",
                            name = "HDFC Savings",
                            institution = "HDFC Bank",
                            openingBalance = Money(1_00_000_00L),
                            balance = Money(75_480_00L),
                        )
                    },
                    account {
                        copy(
                            id = "account:icici-card",
                            name = "ICICI Amazon Pay",
                            type = AccountType.CREDIT_CARD,
                            institution = "ICICI Bank",
                            openingBalance = Money.ZERO,
                            balance = Money(-18_240_00L),
                        )
                    },
                    account {
                        copy(
                            id = "account:zerodha",
                            name = "Zerodha",
                            type = AccountType.INVESTMENT,
                            institution = "Zerodha Broking",
                            openingBalance = Money(2_50_000_00L),
                            balance = Money(2_50_000_00L),
                        )
                    },
                ),
        )

    /**
     * The screen under one theme.
     * Why:    no wrapping `Column` and no padding of its own — `AccountsContent` already applies
     *         `fillMaxWidth().padding(CfoDimens.spaceMd)` and its own arrangement. Wrapping it
     *         renders a screen the app never draws, which is the mistake issue 5.1 made and fixed.
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: AccountsUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                AccountsContent(
                    uiState = uiState,
                    onEvent = {},
                    actions = AccountsActions({}, {}, {}, {}),
                )
            }
        }
    }

    private companion object {
        /** 200%, which is what §21.5 and the Definition of Done mean by the large-font case. */
        const val LARGE_FONT_SCALE = 2.0f
    }
}
