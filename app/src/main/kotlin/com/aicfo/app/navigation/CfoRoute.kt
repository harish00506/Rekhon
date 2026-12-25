package com.aicfo.app.navigation

import kotlinx.serialization.Serializable

/**
 * Every destination in the app (ARC-001).
 *
 * Why:  §21.2 forbids feature modules depending on each other — the dashboard must be able to send
 *       the user to the transaction list without importing `:feature:transactions`. Routes
 *       therefore live in `:app`, the one module that already sees them all. Declaring them as
 *       serializable types rather than strings means a destination cannot be reached with a
 *       mistyped path, and arguments are checked by the compiler instead of parsed at runtime.
 * What: the closed set of destinations, one object or data class each.
 * Result: adding a screen is a compile error until it is registered, which is the point.
 * Changelog: 2026-07-25 — Created for issue 1.10.
 *
 * A route with arguments becomes a `data class` with typed properties — never a string template.
 */
sealed interface CfoRoute {
    /**
     * First-run onboarding (issue 2.1). The start destination until it has been completed, after
     * which it is popped off the back stack so Back cannot return to it.
     */
    @Serializable
    data object Onboarding : CfoRoute

    /** The home screen: Safe-to-Spend and net worth. The start destination (issue 5.1). */
    @Serializable
    data object Dashboard : CfoRoute

    /** The transaction list (issue 3.1's recent window; issue 3.6 adds search, filters and paging). */
    @Serializable
    data object Transactions : CfoRoute

    /**
     * Capture one transaction (issue 3.1; FR-TXN-002).
     *
     * A destination rather than a bottom sheet inside a screen, though §5 calls add-transaction a
     * "modal flow": the FAB that opens it is global, so a sheet would have to be hoisted above the
     * whole graph and would then survive navigation it should not. A destination gets the back stack,
     * Back, and process-death restoration for free — and it costs the same one tap.
     *
     * No arguments: everything the screen needs it reads from the active profile.
     */
    @Serializable
    data object AddTransaction : CfoRoute

    /**
     * Scan a receipt and confirm what it says (issue 3.8; FR-OCR-001..006).
     *
     * **No arguments, and that is the design rather than a simplification.** The obvious shape would
     * have been `ReceiptReview(imageUri: String)` — capture on the previous screen, pass the URI.
     * But a content URI's read grant belongs to the activity that received it and does not survive
     * process death, so a route carrying one would work until the day Android killed the app behind
     * the camera. The screen launches the picker itself, so there is no URI to carry.
     */
    @Serializable
    data object ReceiptReview : CfoRoute

    /**
     * Review what the app read from bank alerts (issue 3.9; §18, §23, P-01).
     *
     * **No arguments, and the screen requests the OS permission itself.** A route that carried
     * "already granted" would be a claim made at navigation time about something Android can change
     * a moment later — from Settings, while this screen is open. The screen observes the two
     * permissions instead, so revoking either one empties it rather than leaving a stale list.
     */
    @Serializable
    data object SmsDrafts : CfoRoute

    /** The accounts list (issue 2.5; FR-ACC-001). */
    @Serializable
    data object Accounts : CfoRoute

    /**
     * Create or edit one account (issue 2.5).
     *
     * **The first route in this app to carry an argument**, and the shape this file's header
     * describes: a `data class` with a typed property, not a string template. [accountId] is `null`
     * when creating, which is what lets one destination serve both — and being nullable is checked
     * by the compiler here rather than parsed out of a path at runtime.
     */
    @Serializable
    data class AccountEditor(val accountId: String? = null) : CfoRoute

    /**
     * What one investment account holds (issue 6.3; §11).
     *
     * A typed property rather than a string template, like every route here (ARC-001). [accountId]
     * is required, unlike [AccountEditor]'s: there is no "holdings in general" screen — a holding
     * only means anything inside the account that holds it.
     */
    @Serializable
    data class Holdings(val accountId: String) : CfoRoute

    /**
     * How the whole portfolio is spread across asset classes (issue 6.4; FR-INV-002).
     *
     * A `data object` and not a `data class`, unlike [Holdings]: allocation is a question about
     * every investable account at once, so there is no id to scope it by. Reached from the accounts
     * list rather than from an account, for the same reason.
     */
    @Serializable
    data object Allocation : CfoRoute

    /**
     * Income, consents and the app lock (FR-SET-001).
     *
     * **The route FR-SET-001 always specified and the app never had.** Five strings across three
     * feature modules used to tell the user to change something "in Settings" while no such
     * destination existed; worse, the SMS consent could be granted at onboarding and never revoked,
     * which P-01 forbids. Reached from the dashboard.
     */
    @Serializable
    data object Settings : CfoRoute

    /** The app lock's page, opened from Settings (2026-12-25), like the four below. */
    @Serializable
    data object SettingsAppLock : CfoRoute

    /** The monthly income, rent and savings. */
    @Serializable
    data object SettingsMonthlyMoney : CfoRoute

    /** Light or dark, and the accent colour. */
    @Serializable
    data object SettingsAppearance : CfoRoute

    /** The app's language. */
    @Serializable
    data object SettingsLanguage : CfoRoute

    /** The encrypted backup, and restoring one. */
    @Serializable
    data object SettingsBackup : CfoRoute

    /**
     * The consents dashboard (issue 11.3; §23, P-01, DPDP).
     *
     * **Its own destination rather than a section**, because what it holds is a record and not a
     * control panel: what each consent is for, what stops without it, and when it was given. The
     * settings switches remain the shortcut; this is the page a user — or a DPDP request — reads.
     * Reached from Settings.
     */
    @Serializable
    data object Consents : CfoRoute

    /**
     * Erase everything (issue 11.4; §34, SEC-003).
     *
     * **Its own destination, deliberately pushed rather than shown as a dialog.** A dialog can be
     * dismissed by a tap outside it and can appear over whatever screen was below; the one
     * irreversible action in this app gets a page the user navigated to on purpose, with room for
     * the paragraph explaining what cannot be undone. Reached from Settings.
     */
    @Serializable
    data object Erase : CfoRoute

    /**
     * The category taxonomy editor (issue 4.1; FR-SET-001).
     *
     * **No arguments, and it is reached from the transaction list rather than from Settings.**
     * FR-SET-001 files this editor under Settings, but no settings screen exists — the requirement's
     * other items are separate issues (11.3 consents, 11.4 erase-all) and the shell itself has none.
     * Hanging the editor off the list where categories are actually used gets it in front of the
     * user now; moving the entry point when the shell lands is a one-line change here, and the
     * destination itself does not move.
     */
    @Serializable
    data object Categories : CfoRoute

    /**
     * The per-category budget screen (issue 4.4; FR-BUD-001/002/003).
     *
     * **No arguments, and no month in the route.** The obvious shape would have been
     * `Budgets(month: String)` — but a month in a route is a claim made at navigation time about
     * *now*, and the app is expected to survive midnight with the screen open. The screen resolves
     * the current month from the injected `Clock` on every emission instead, so a month boundary
     * moves the figures rather than leaving a stale route arguing with them.
     *
     * Reached from the dashboard, beside the 50/30/20 bar: the bar is the plan at the nature level
     * and this is the plan at the category level, so a user who wants to change what the bar shows
     * is one tap from the place to do it.
     */
    @Serializable
    data object Budgets : CfoRoute

    /**
     * What the user is saving for, and what it takes each month (issue 7.1; §15, AI-GOAL).
     *
     * **No arguments**, for the reason [Budgets] has none: a goals list is a question about every
     * goal at once, and the day it is reckoned from comes from the injected `Clock` on every
     * emission rather than from a route argument fixed at navigation time. The app is expected to
     * survive midnight with the screen open, and a required monthly that changes at a month boundary
     * should change on screen rather than argue with a stale route.
     *
     * Reached from the dashboard beside the budgets button: a budget is the plan for this month and
     * a goal is the plan for the years after it, so the two belong within a tap of each other.
     */
    @Serializable
    data object Goals : CfoRoute

    /**
     * What one goal's progress is made of (issue 7.4; §15, FR-GOAL-002, FR-GOAL-004).
     *
     * A `data class` and not a `data object`, unlike [Goals]: linking a movement is a question about
     * *one* goal, so the id has to come from somewhere and the back stack is the one place that
     * survives process death. The precedent is [Holdings], whose account id is required for the same
     * reason — there is no "contributions in general" screen.
     *
     * The **day** is still not an argument. Every figure this screen shows is recomputed from the
     * injected `Clock` on each emission, as [Goals] documents, so the screen survives midnight
     * rather than arguing with a stale route.
     */
    @Serializable
    data class GoalDetail(val goalId: String) : CfoRoute

    /**
     * How long the user could live on what they have liquid (issue 7.2; §10.1, AI-EMF).
     *
     * **No arguments**, for the reason [Goals] has none: there is exactly one emergency fund
     * per profile, and the day it is reckoned from comes from the injected `Clock` on every
     * emission rather than from the back stack.
     *
     * Sits beside [Goals] in the graph because §10.1's coach suggests pausing goals when the
     * runway is thin — the two screens are the two halves of one decision.
     */
    @Serializable
    data object EmergencyFund : CfoRoute

    /**
     * The full Financial Order of Operations (issue 7.5; §36, AI-FOO, FOO-002).
     *
     * **No arguments**: there is one ranking per profile, recomputed from the injected `Clock` on
     * every emission, like [EmergencyFund]. Reached from the dashboard's next-best-rupee card; it
     * moves to the Advisor hub when Epic 10 builds one (ADR-0037).
     */
    @Serializable
    data object OrderOfOperations : CfoRoute

    /**
     * §13's Purchase Advisor (issue 10.1; FR-AI-003).
     *
     * **No arguments**: the question is typed on the screen rather than carried in the route, and a
     * past verdict is reopened by its id *within* the screen — a back stack full of half-asked
     * questions would be a worse history than the one §13.2 already keeps.
     */
    @Serializable
    data object PurchaseAdvisor : CfoRoute

    /**
     * §36's and §40.2's what-if simulators (issue 10.3).
     *
     * **No arguments**: the debts come from the profile, and what the user types is the screen's
     * state rather than the back stack's — a half-typed lump sum is not a place to navigate to.
     */
    @Serializable
    data object Simulators : CfoRoute

    /**
     * §12's vehicles and their maintenance (issue 10.4).
     *
     * **No arguments**: the vehicles come from the profile, and which card is expanded is the
     * screen's own state — an opened log is not a place to navigate back to.
     */
    @Serializable
    data object Vehicles : CfoRoute

    /**
     * The things you own and your yearly renewals (ADR-0090).
     *
     * **No arguments**: the list comes from the profile, and an open form is the screen's own state.
     */
    @Serializable
    data object Owned : CfoRoute

    /**
     * §19's assistant (issue 10.5).
     *
     * **No arguments**: the conversation is the profile's, and a half-typed question is the
     * screen's state rather than a place to navigate to.
     */
    @Serializable
    data object Chat : CfoRoute

    /**
     * §30's Opportunity screen (issue 10.7).
     *
     * **No arguments**: the instruments are the ones the profile holds, and the scoring is of
     * today — there is nothing about this screen a back-stack entry could usefully carry.
     */
    @Serializable
    data object Opportunity : CfoRoute

    /**
     * Everything owed and what the minimums cost (gap report 2026-11-28 §3.1; ADR-0085).
     *
     * **No arguments**: the debts are the profile's; there is nothing to carry.
     */
    @Serializable
    data object Debts : CfoRoute

    /**
     * §38's old-versus-new regime comparison (ADR-0084).
     *
     * **No arguments**: a typed salary is the screen's state, not a place to navigate to.
     */
    @Serializable
    data object Tax : CfoRoute

    /**
     * The Reports tab: the month's analysis, moved off the home screen (ADR-0085).
     *
     * **No arguments**: every figure is of the current profile and month.
     */
    @Serializable
    data object Reports : CfoRoute

    /**
     * §5.10's plain-data export and import, moved off the home screen (ADR-0085).
     *
     * **No arguments**: the file is chosen in the system picker, not carried by the route.
     */
    @Serializable
    data object DataExport : CfoRoute
}
