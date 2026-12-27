package com.aicfo.feature.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.Account
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.AssetClass
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.RuleCitation
import com.aicfo.domain.engines.card.BillingCycle
import com.aicfo.domain.engines.card.CardStatus
import com.aicfo.domain.engines.card.Utilisation
import com.aicfo.domain.engines.card.UtilisationBasis
import com.aicfo.domain.engines.investment.AllocationSlice
import com.aicfo.domain.engines.investment.PortfolioAllocation
import com.aicfo.domain.engines.loan.AmortisationRow
import com.aicfo.domain.engines.networth.NetWorthResult
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/**
 * The accounts screens with crore amounts and long names, at 100% and 200% font (ACC-*, §21.5).
 *
 * Why:    every other baseline here holds five-figure amounts and names that fit on one line. An amount
 *         never wraps (`CfoAmountText`), so one that does not fit is cut, and a cut balance is a wrong
 *         balance. A home loan and a flat are ordinary in India, so crores are the ordinary case.
 * What:   the net worth card and rows, the balance panel, the paired card fields and the allocation
 *         legend.
 * Result: a figure that loses its last digits, or a label squeezed to nothing, fails the build.
 * Changelog: 2026-12-27 — Created for the design skill pass.
 */
class LargeAmountScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: crores owned and owed, and a loan with its next EMI. Output: the baseline. */
    @Test
    fun accounts_light() {
        paparazzi.snapshot { Accounts(darkTheme = false) }
    }

    /** Input: the same list at 200% font. Output: every figure whole, each name on as few lines as fit. */
    @Test
    fun accounts_largeFont() {
        useLargeFont()
        paparazzi.snapshot { Accounts(darkTheme = false) }
    }

    /** Input: a flat's balance being corrected at 200% font. Output: both figures on screen, whole. */
    @Test
    fun correcting_largeFont() {
        useLargeFont()
        val open = ReconcileState(account = flat(), statementText = "120000000")
        paparazzi.snapshot { Padded { ReconcilePanel(state = open, onEvent = {}) } }
    }

    /** Input: a refused card's terms at 200% font. Output: the two days stacked, labels and errors whole. */
    @Test
    fun cardTerms_largeFont() {
        useLargeFont()
        val typed =
            AccountEditorUiState(
                id = "account:icici",
                name = "ICICI Amazon Pay",
                type = AccountType.CREDIT_CARD,
                creditLimitText = "200000",
                statementDayText = "45",
            )
        val refused = typed.refused(typed.findProblems())
        paparazzi.snapshot { Padded { CardFields(uiState = refused, onEvent = {}) } }
    }

    /** Input: five asset classes worth crores. Output: each legend line keyed to its bar segment. */
    @Test
    fun allocation_light() {
        paparazzi.snapshot { Allocation() }
    }

    /** Input: the same split at 200% font. Output: a name and its amount wrap apart, neither is cut. */
    @Test
    fun allocation_largeFont() {
        useLargeFont()
        paparazzi.snapshot { Allocation() }
    }

    /** Result: the next snapshot is drawn at 200% font. Input: none. Output: none. */
    private fun useLargeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
    }

    /** Result: the list with crores in it. Input: [darkTheme]. Output: the composition. */
    @Composable
    private fun Accounts(darkTheme: Boolean) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                AccountsContent(uiState = loaded(), onEvent = {}, actions = AccountsActions({}, {}, {}, {}))
            }
        }
    }

    /** Result: the allocation screen. Input: none. Output: the composition. */
    @Composable
    private fun Allocation() {
        CfoTheme(darkTheme = false) {
            Surface { AllocationContent(uiState = split(), onDone = {}) }
        }
    }

    /** Result: [content] with the screen's own padding and gaps, for a part too far down to be in a shot. */
    @Composable
    private fun Padded(content: @Composable () -> Unit) {
        CfoTheme(darkTheme = false) {
            Surface {
                Column(
                    modifier = Modifier.padding(CfoDimens.spaceMd),
                    verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceMd),
                ) { content() }
            }
        }
    }

    /** Result: a flat worth ₹12,34,56,789. Input: none. Output: [Account]. */
    private fun flat(): Account =
        account {
            copy(
                id = "account:flat",
                name = "Prestige Lakeside Habitat, Tower 14",
                type = AccountType.PROPERTY,
                institution = null,
                balance = Money(12_34_56_789_00L),
            )
        }

    /** Result: a home loan owing ₹2,84,00,000. Input: none. Output: [Account]. */
    private fun loan(): Account =
        account {
            copy(
                id = "account:loan",
                name = "State Bank of India Home Loan",
                type = AccountType.LOAN,
                institution = "State Bank of India",
                balance = Money(-2_84_00_000_00L),
            )
        }

    /** Result: a card owing ₹4,12,500. Input: none. Output: [Account]. */
    private fun card(): Account =
        account {
            copy(
                id = "account:card",
                name = "Axis Magnus",
                type = AccountType.CREDIT_CARD,
                institution = "Axis Bank",
                balance = Money(-4_12_500_00L),
            )
        }

    /** Result: the flat, its loan, a card and a net worth. Input: none. Output: [AccountsUiState]. */
    private fun loaded(): AccountsUiState =
        AccountsUiState(
            isLoading = false,
            netWorth =
                NetWorthResult(
                    asOfIsoDate = "2026-12-27",
                    assets = Money(12_34_56_789_00L),
                    liabilities = Money(2_88_12_500_00L),
                    netWorth = Money(9_46_44_289_00L),
                    provenance = provenance("net-worth"),
                ),
            accounts = listOf(flat(), loan(), card()),
            cards = mapOf(card().id to cardStatus(card().id)),
            loans = mapOf(loan().id to nextEmi()),
        )

    /** Result: the loan's next instalment, mostly interest. Input: none. Output: [AmortisationRow]. */
    private fun nextEmi() =
        AmortisationRow(
            number = 3,
            dueIsoDate = "2027-01-05",
            amount = Money(2_46_472_00L),
            principal = Money(45_305_00L),
            interest = Money(2_01_167_00L),
            openingBalance = Money(2_84_00_000_00L),
            closingBalance = Money(2_83_54_695_00L),
        )

    /** Result: a card with ₹4,12,500 of its ₹10,00,000 limit in use. Input: [id]. Output: [CardStatus]. */
    private fun cardStatus(id: String): CardStatus {
        val used = Money(4_12_500_00L)
        return CardStatus(
            accountId = id,
            creditLimit = Money(10_00_000_00L),
            live = Utilisation(UtilisationBasis.LIVE, used, ratioBps = 4_125),
            statement = Utilisation(UtilisationBasis.STATEMENT, used, ratioBps = 4_125),
            unbilled = Money.ZERO,
            available = Money(5_87_500_00L),
            cycle =
                BillingCycle(
                    statementDate = LocalDate.of(2026, 12, 5),
                    dueDate = LocalDate.of(2026, 12, 25),
                    nextStatementDate = LocalDate.of(2027, 1, 5),
                    daysUntilDue = 0,
                ),
            minimumDue = null,
            provenance = provenance("card"),
        )
    }

    /** Result: five classes adding up to ₹10 crore. Input: none. Output: [AllocationUiState]. */
    private fun split(): AllocationUiState {
        val slices =
            listOf(
                AllocationSlice(AssetClass.EQUITY, Money(4_00_00_000_00L), 4_000),
                AllocationSlice(AssetClass.REAL_ESTATE, Money(2_50_00_000_00L), 2_500),
                AllocationSlice(AssetClass.DEBT, Money(1_50_00_000_00L), 1_500),
                AllocationSlice(AssetClass.CASH, Money(1_00_00_000_00L), 1_000),
                AllocationSlice(AssetClass.GOLD, Money(1_00_00_000_00L), 1_000),
            )
        return AllocationUiState(
            allocation =
                PortfolioAllocation(
                    total = Money(10_00_00_000_00L),
                    slices = slices,
                    flags = emptyList(),
                    valuedCount = 9,
                    unvaluedCount = 0,
                    unavailable = null,
                    provenance = provenance("investment-xirr"),
                ),
            isLoading = false,
        )
    }

    /** Result: a fixed provenance. Input: [engineId]. Output: [EngineProvenance]. */
    private fun provenance(engineId: String) =
        EngineProvenance(
            engineId = engineId,
            engineVersion = "1.0",
            computedAtUtcMillis = 1L,
            evidence = listOf(RuleCitation("RULE-GOLD-CAP", "1.0")),
        )

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f
    }
}
