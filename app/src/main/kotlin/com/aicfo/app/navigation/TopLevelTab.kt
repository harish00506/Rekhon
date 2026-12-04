package com.aicfo.app.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.aicfo.app.R
import com.aicfo.core.designsystem.component.CfoIcons
import kotlin.reflect.KClass

/**
 * The four tabs of the Rekhon bottom bar (ADR-0083; ARC-001).
 *
 * Why:  the design organises the app as Home · Money · Plan · Reports · You. Each tab is an
 *       existing destination — the redesign moves no feature and adds no screen; it gives the
 *       destinations that already exist a permanent way to reach each other.
 * What: the closed set of top-level tabs, each with its route, label and icon.
 * Result: read by [CfoBottomBar]; adding a tab is one entry here.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 *            2026-12-03 — UI audit: "You" left the bar for a button in the Home header. Five tabs
 *            and the add button made a crowded row of six; four tabs and a round add read as
 *            four places and one action.
 *
 * Input:  [route] — the destination; [routeClass] — its type, for matching the back stack;
 *         [labelRes]; [icon]. Output: the enum.
 */
enum class TopLevelTab(
    val route: CfoRoute,
    val routeClass: KClass<out CfoRoute>,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    /** Safe to spend, what needs you, this month — the dashboard. */
    HOME(CfoRoute.Dashboard, CfoRoute.Dashboard::class, R.string.tab_home, CfoIcons.Home),

    /** Net worth and accounts. */
    MONEY(CfoRoute.Accounts, CfoRoute.Accounts::class, R.string.tab_money, CfoIcons.Money),

    /** Budgets (and from there goals and the forecast). */
    PLAN(CfoRoute.Budgets, CfoRoute.Budgets::class, R.string.tab_plan, CfoIcons.Plan),

    /** The month's analysis — cash flow, plan vs outcome, forecast, health (ADR-0085). */
    REPORTS(CfoRoute.Reports, CfoRoute.Reports::class, R.string.tab_reports, CfoIcons.Reports),

    ;

    companion object {
        /**
         * The tab a destination belongs to, if it is a tab's root.
         * Why:    the bar shows only on the five roots; a detail screen pushed on top (an account,
         *         a goal) has its own back arrow and the global add button instead.
         * Result: the matching tab, or `null`. Input: [destination] — may be null before the
         *         graph is built. Output: [TopLevelTab]?.
         */
        fun of(destination: NavDestination?): TopLevelTab? =
            destination?.let { d -> entries.firstOrNull { d.hasRoute(it.routeClass) } }
    }
}
