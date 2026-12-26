package com.aicfo.app.notification

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import com.aicfo.app.navigation.OpenTarget
import com.aicfo.core.model.AppCurrency
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Money
import com.aicfo.core.model.RuleCitation
import com.aicfo.data.repository.CardAlertForAccount
import com.aicfo.data.repository.CategoryBudgetAlert
import com.aicfo.domain.engines.budget.BudgetAlert
import com.aicfo.domain.engines.budget.BudgetAlertBand
import com.aicfo.domain.engines.card.CardAlert
import com.aicfo.domain.engines.card.CardAlertKind
import com.aicfo.domain.engines.guardrail.GuardrailEngineFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/**
 * Where the budget and card notifications lead (NTF-003, P-02).
 * Why:    both used to open whatever screen the app was left on, not the one they were about.
 * What:   each alert posted for real, and the action its tap carries.
 * Result: a budget alert opens the budgets and a card alert opens the accounts.
 * Changelog: 2026-12-25 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class MoneyAlertTargetTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val guardrail = GuardrailEngineFactory.create()
    private val provenance =
        EngineProvenance(
            engineId = "test",
            engineVersion = "1.0",
            computedAtUtcMillis = 0L,
            evidence = listOf(RuleCitation("RULE-TEST", "1.0")),
        )

    /** Input: none. Output: the permission granted and the channels registered. */
    @Before
    fun setUp() {
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        CfoNotifications.createChannels(application)
    }

    /** Result: the action the one posted notification's tap carries. Output: the action. */
    private fun postedAction(): String? {
        val manager = application.getSystemService(NotificationManager::class.java)
        return shadowOf(shadowOf(manager).allNotifications.single().contentIntent).savedIntent.action
    }

    @Test
    fun `a budget alert opens the budgets`() {
        val alert =
            BudgetAlert(BudgetAlertBand.WARN, 8_000, Money(1_000_000L), Money(800_000L), null, provenance)
        val category = Category(id = "category:food", name = "Food", nature = CategoryNature.NEED)

        val posted =
            AndroidBudgetAlertNotifier(application, guardrail)
                .notify(
                    CategoryBudgetAlert("budget:food", category, alert),
                    blurAmounts = false,
                    currency = AppCurrency.INR,
                )

        assertTrue(posted)
        assertEquals(OpenTarget.BUDGETS.action, postedAction())
    }

    @Test
    fun `a card alert opens the accounts`() {
        val alert =
            CardAlert(
                kind = CardAlertKind.DUE_SOON,
                accountId = "account:1",
                cycleStartIsoDate = "2026-08-06",
                amount = Money(70_000_00L),
                creditLimit = Money(2_00_000_00L),
                minimumDue = Money(3_500_00L),
                daysUntilDue = 3,
                ratioBps = null,
                provenance = provenance,
            )

        val posted =
            AndroidCardAlertNotifier(application, guardrail)
                .notify(CardAlertForAccount("HDFC Card", alert), blurAmounts = false, currency = AppCurrency.INR)

        assertTrue(posted)
        assertEquals(OpenTarget.ACCOUNTS.action, postedAction())
    }
}
