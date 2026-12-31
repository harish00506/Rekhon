package com.aicfo.app.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.aicfo.feature.dashboard.DataExportScreen
import com.aicfo.feature.settings.ConsentsScreen
import com.aicfo.feature.settings.EraseScreen
import com.aicfo.feature.settings.SettingsActions
import com.aicfo.feature.settings.SettingsPage
import com.aicfo.feature.settings.SettingsPageScreen
import com.aicfo.feature.settings.SettingsScreen

/**
 * Settings and the two pages reached from it (issues 11.3, 11.4; ARC-001).
 *
 * Why:    settings, the consents dashboard and the erase page used to sit inside
 *         `accountsDestinations`, which was never where they belonged — they were there because
 *         settings was once one screen and the group had room. Issue 11.4 added the third and pushed
 *         that function past detekt's length limit, which is the honest moment to split by subject
 *         rather than trim a line.
 * What:   the three privacy-and-preferences destinations.
 * Result: a group whose name says what is in it.
 * Input:  [navController]; [onEraseComplete] — issue 11.4, see [CfoNavHost]; [onTakeTour] —
 *         replays the Home tour, which then needs Home on screen. Output: none
 *         (registers destinations).
 * Changelog: 2026-10-01 — Created for issue 11.4.
 *            2026-12-25 — Moved out of `CfoNavHost.kt`, with a destination per settings page.
 *            2026-12-31 — "Take the tour" goes back to Home.
 */
internal fun NavGraphBuilder.settingsDestinations(
    navController: NavHostController,
    onEraseComplete: () -> Unit,
    onTakeTour: () -> Unit,
) {
    composable<CfoRoute.Settings> {
        // popBackStack for the reason every pushed screen here gives: settings went on top.
        SettingsScreen(
            onDone = { navController.popBackStack() },
            actions =
                SettingsActions(
                    onOpenPage = { page -> navController.navigate(page.route()) },
                    onNavigateToConsents = { navController.navigate(CfoRoute.Consents) },
                    onNavigateToErase = { navController.navigate(CfoRoute.Erase) },
                    onNavigateToDataExport = { navController.navigate(CfoRoute.DataExport) },
                    onNavigateToCategories = { navController.navigate(CfoRoute.Categories) },
                    onTakeTour = {
                        onTakeTour()
                        navController.popBackStack<CfoRoute.Dashboard>(inclusive = false)
                    },
                ),
        )
    }
    settingsPages(navController)
    composable<CfoRoute.DataExport> {
        DataExportScreen(onDone = { navController.popBackStack() })
    }
    composable<CfoRoute.Consents> {
        ConsentsScreen(onDone = { navController.popBackStack() })
    }
    composable<CfoRoute.Erase> {
        // Issue 11.4: `onErased` ends the process rather than navigating. Every handle this process
        // holds points at a database whose key no longer exists, so going back to a dashboard would
        // be a sequence of crashes dressed up as navigation. The app starts clean next launch, which
        // is exactly what the user asked for.
        EraseScreen(
            onDone = { navController.popBackStack() },
            onErased = onEraseComplete,
        )
    }
}

/**
 * One destination per settings page.
 * Why:    routes, not a state inside Settings, so Back and process death work as everywhere else.
 * Result: five destinations. Input: [navController]. Output: none (registers destinations).
 * Changelog: 2026-12-25 — Created.
 */
private fun NavGraphBuilder.settingsPages(navController: NavHostController) {
    val onDone: () -> Unit = { navController.popBackStack() }
    composable<CfoRoute.SettingsAppLock> { SettingsPageScreen(SettingsPage.APP_LOCK, onDone) }
    composable<CfoRoute.SettingsMonthlyMoney> { SettingsPageScreen(SettingsPage.MONTHLY_MONEY, onDone) }
    composable<CfoRoute.SettingsAppearance> { SettingsPageScreen(SettingsPage.APPEARANCE, onDone) }
    composable<CfoRoute.SettingsLanguage> { SettingsPageScreen(SettingsPage.LANGUAGE, onDone) }
    composable<CfoRoute.SettingsBackup> { SettingsPageScreen(SettingsPage.BACKUP, onDone) }
}

/**
 * The route of a settings page.
 * Why:    a `when`, so a page added to [SettingsPage] cannot ship without a destination.
 * Result: the route. Input: the receiver. Output: [CfoRoute]. Changelog: 2026-12-25 — Created.
 */
private fun SettingsPage.route(): CfoRoute =
    when (this) {
        SettingsPage.APP_LOCK -> CfoRoute.SettingsAppLock
        SettingsPage.MONTHLY_MONEY -> CfoRoute.SettingsMonthlyMoney
        SettingsPage.APPEARANCE -> CfoRoute.SettingsAppearance
        SettingsPage.LANGUAGE -> CfoRoute.SettingsLanguage
        SettingsPage.BACKUP -> CfoRoute.SettingsBackup
    }
