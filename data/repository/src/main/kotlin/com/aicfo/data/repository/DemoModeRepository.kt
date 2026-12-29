package com.aicfo.data.repository

import androidx.room.withTransaction
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.Result
import com.aicfo.core.common.flatMap
import com.aicfo.core.common.getOrNull
import com.aicfo.core.common.runCatchingToResult
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.datastore.SettingsStore
import com.aicfo.core.model.AppCurrency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/**
 * Loads and erases the sample dataset (issue 2.4; FR-ONB-004, ARC-005, P-01).
 *
 * Why:  FR-ONB-004 asks for a demo "available without creating a profile", and two properties decide
 *       whether that is honest. It must be **isolated** — the sample data cannot touch, shadow or
 *       merge with anything real — and it must be **erasable without residue**, because data the app
 *       invented has no business outliving the user's interest in it. Both are achieved the same
 *       way: every row lives under a second profile id, so isolation is what the existing
 *       per-profile scoping already gives for free, and erasure is one `DELETE` per table.
 * What: the demo flag, the profile every read should currently resolve to, and the two transitions.
 * Result: a user can explore the app on realistic figures and leave with the database exactly as
 *       they found it.
 * Changelog: 2026-07-28 — Created for issue 2.4.
 *
 * **Nothing here is a settings write beyond the flag.** Entering the demo never sets a time zone, a
 * currency, a display name or the onboarding-completion timestamp — that is what "without creating
 * a profile" means in practice, and it is what guarantees a user who exits lands back on first-run
 * onboarding rather than on an empty dashboard belonging to a profile they never made.
 *
 * **Deliberately not consent-gated (P-01).** Consent governs data *leaving* the device or a feature
 * reading the user's own data; the demo does neither. It writes fabricated rows to local storage
 * and makes no network call on any path (P-04).
 */
interface DemoModeRepository {
    /**
     * Whether the app is currently showing the sample dataset.
     * Why:    a Flow because the banner labelling every screen is driven from it, and a snapshot
     *         read would leave the banner on screen after the user exited.
     * Result: emits `false` until [enter] succeeds, `true` until [exit] does.
     * Input:  none. Output: `Flow<Boolean>`.
     */
    val isActive: Flow<Boolean>

    /**
     * The profile every read should currently resolve to.
     * Why:    the one place the demo/real switch is expressed. A repository that asked
     *         "is demo active?" and picked an id itself would be a second copy of this rule, and the
     *         two would drift — which would show a demo user their own empty budget, or worse, show
     *         a real user the demo's.
     * Result: emits the demo profile while the demo is on, the real one otherwise.
     * Input:  none. Output: `Flow<String>`.
     */
    val activeProfileId: Flow<String>

    /**
     * The currency of [activeProfileId] (ADR-0093).
     * Why:    it switches with the demo, as the profile does, so it is expressed in the same place.
     * Result: emits rupees while the demo is on, the user's own currency otherwise.
     * Input:  none. Output: `Flow<AppCurrency>`. Changelog: 2026-12-26 — Created.
     */
    val activeCurrency: Flow<AppCurrency>

    /**
     * Loads the sample dataset and turns the demo on.
     * Why:    the rows land in **one transaction and the flag is set after it**. A half-written demo
     *         would be a dashboard of fragments; a flag set before a failed write would be a banner
     *         over the user's own data, which is the worst outcome this feature can produce.
     * What:   generates [DemoDataset], writes all six tables, then sets the flag.
     * Result: `Ok(Unit)` with the demo visible, or `Err(Storage)` with the flag still `false`.
     *         Idempotent — ids are derived, so a second call updates the same rows.
     * Input:  none. Output: `Result<Unit, AppError>`.
     */
    suspend fun enter(): Result<Unit, AppError>

    /**
     * Turns the demo off and erases every row it wrote.
     * Why:    **the flag is cleared first, and the wipe follows** — the opposite order to [enter],
     *         for the opposite reason. Both orders lose something if the second step fails, and the
     *         choice is between orphan rows nothing reads and an app still showing fabricated money
     *         with no banner over it. The first is recoverable; the second is a lie.
     * What:   clears the flag, and with it the emergency-fund choice made in the demo (ADR-0094), then
     *         hard-deletes the demo profile's rows in one transaction.
     * Result: `Ok(Unit)` with nothing left behind, or `Err(Storage)`. Safe to call when the demo was
     *         never entered — the deletes simply match nothing.
     * Input:  none. Output: `Result<Unit, AppError>`.
     */
    suspend fun exit(): Result<Unit, AppError>

    companion object {
        /**
         * The profile id every demo row carries.
         *
         * Why:    a constant, and a different one from [QuickSetupRepository.DEFAULT_PROFILE_ID], is
         *         the entire isolation mechanism (ADR-0006). Because every query in the app is
         *         already scoped by `profile_id`, no read can span the two and no wipe can reach the
         *         user's own rows. It must never be made configurable: an id that could be set to
         *         `local` would turn the demo wipe into a data-loss bug.
         */
        const val DEMO_PROFILE_ID = "demo"
    }
}

/**
 * The Room-backed [DemoModeRepository].
 * Why:    ARC-003 — one public interface, an internal implementation, assembled by the DI graph.
 * Result: the implementation injected into the onboarding and shell ViewModels.
 * Changelog: 2026-07-28 — Created for issue 2.4.
 *
 * Input:  [database] — needed whole rather than as DAOs, because both transitions rest on
 *         `withTransaction`; [settingsStore] — holds the flag; [clock] — anchors the dataset to the
 *         user's today and stamps every row, never the wall clock (TIM-001); [dispatchers] — keeps
 *         the flag's Flow off the caller's thread.
 * Output: a working repository.
 */
internal class RoomDemoModeRepository(
    private val database: CfoDatabase,
    private val settingsStore: SettingsStore,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : DemoModeRepository {
    override val isActive: Flow<Boolean> =
        settingsStore.observe()
            // A settings read that failed is not evidence of a demo. Falling back to `false` keeps
            // the app showing the user's own data, which is the safe direction: the worst case is a
            // missing banner over data that is real anyway, never a banner over data that is not.
            .map { result -> result.getOrNull()?.demoModeActive == true }
            .distinctUntilChanged()
            .flowOn(dispatchers.io)

    override val activeProfileId: Flow<String> =
        isActive.map { active ->
            if (active) DemoModeRepository.DEMO_PROFILE_ID else QuickSetupRepository.DEFAULT_PROFILE_ID
        }

    override val activeCurrency: Flow<AppCurrency> =
        settingsStore.observe()
            .map { result -> result.getOrNull()?.displayCurrency ?: AppCurrency.DEFAULT }
            .distinctUntilChanged()
            .flowOn(dispatchers.io)

    override suspend fun enter(): Result<Unit, AppError> =
        runCatchingToResult {
            val rows = DemoDataset.build(clock)
            // withTransaction supplies its own dispatcher, so this is already off the caller's
            // thread. Parents before children: the profile exists before anything is scoped to it.
            database.withTransaction {
                database.profileDao().upsert(rows.profile)
                rows.accounts.forEach { database.accountDao().upsert(it) }
                database.categoryDao().upsertAll(rows.categories)
                rows.transactions.forEach { database.transactionDao().upsert(it) }
                database.budgetDao().upsertAll(rows.budgets)
                database.recurringRuleDao().upsertAll(rows.recurring)
            }
            // Last, and outside the transaction, because DataStore is a different store with its own
            // atomicity. If this fails the rows are orphaned under a profile nothing reads — which
            // the next enter() overwrites and the next exit() erases.
        }.flatMap { settingsStore.setDemoModeActive(true) }

    /**
     * Epic 10's tables, wiped children-first (issues 10.1–10.7).
     * Why:    split out when [exit] reached detekt's length limit — and they belong together: the
     *         first four were written by 10.1 and 10.2 and **never wiped at all** until 10.4 found
     *         them, which is the failure this grouping now makes visible.
     * Result: the advisor's traces, the buy list, the vehicles and the cached closes are gone.
     * Input:  [demo]. Output: none (suspends).
     * Changelog: 2026-09-27 — Extracted for issue 10.7.
     */
    private suspend fun wipeEpicTen(demo: com.aicfo.core.database.dao.DemoDao) {
        // Gates before traces and answers before wishes, on the children-first rule [exit] follows.
        demo.deletePurchaseTraceGates(DemoModeRepository.DEMO_PROFILE_ID)
        demo.deletePurchaseTraces(DemoModeRepository.DEMO_PROFILE_ID)
        demo.deleteInterviewAnswers(DemoModeRepository.DEMO_PROFILE_ID)
        demo.deleteWishlistItems(DemoModeRepository.DEMO_PROFILE_ID)
        // Readings, services and renewals are children of a vehicle (issue 10.4).
        demo.deleteVehicleOdometer(DemoModeRepository.DEMO_PROFILE_ID)
        demo.deleteVehicleServices(DemoModeRepository.DEMO_PROFILE_ID)
        demo.deleteVehicleRenewals(DemoModeRepository.DEMO_PROFILE_ID)
        demo.deleteVehicles(DemoModeRepository.DEMO_PROFILE_ID)
        // Issue 10.7: a demo session's cached closes are the sample household's, not the user's,
        // and a series that survived the wipe would be scored as theirs.
        demo.deleteMarketCloses(DemoModeRepository.DEMO_PROFILE_ID)
        // Issue 10.5 shipped `chat_message` without a wipe at all: every question asked in the demo
        // — and every answer, which quotes the sample household's figures — survived the exit.
        demo.deleteChatMessages(DemoModeRepository.DEMO_PROFILE_ID)
        // Issue 13.2's three tables, likewise never wiped. Children first.
        demo.deleteApplianceServices(DemoModeRepository.DEMO_PROFILE_ID)
        demo.deleteApplianceConsumables(DemoModeRepository.DEMO_PROFILE_ID)
        demo.deleteAppliances(DemoModeRepository.DEMO_PROFILE_ID)
        demo.deleteYearlyRenewals(DemoModeRepository.DEMO_PROFILE_ID)
    }

    override suspend fun exit(): Result<Unit, AppError> =
        settingsStore.setDemoModeActive(false).flatMap {
            runCatchingToResult {
                val demo = database.demoDao()
                database.withTransaction {
                    // Children before the parent: if this fails part-way, what is left is rows under
                    // a profile that still exists, rather than orphans no query can reach to clean up.
                    // Issue 4.5: not written by enter(), but produced while the user browses if a
                    // demo budget crosses a band. Called before deleteBudgets for the ordering reason
                    // above — an alert is a child of a budget. This call was missing until issue 4.6
                    // noticed it while wiring the analogous budget_review table below: a table the
                    // wipe cannot reach is residue ADR-0006 forbids, and it had been reachable but
                    // unreached since 4.5 shipped.
                    // Issue 9.5: the orchestrator raises these while the user browses the demo.
                    demo.deleteInsights(DemoModeRepository.DEMO_PROFILE_ID)
                    // Issue 9.6: the demo's sends must not count against the real profile's caps.
                    demo.deleteNotificationLog(DemoModeRepository.DEMO_PROFILE_ID)
                    wipeEpicTen(demo)
                    demo.deleteBudgetAlerts(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteCardAlerts(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteCreditCards(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteLoans(DemoModeRepository.DEMO_PROFILE_ID)
                    // Issues 6.3 and 7.1 both shipped tables the wipe never reached, and 7.4's
                    // countRowsFor is what finally said so: lots before holdings, and both link
                    // tables before the goal they hang off, on the children-first rule above.
                    demo.deleteInvestmentLots(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteInvestmentHoldings(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteGoalContributions(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteGoalFundingAccounts(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteGoals(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteBudgets(DemoModeRepository.DEMO_PROFILE_ID)
                    // Issue 4.6: no ordering requirement against deleteBudgets — budget_review carries
                    // no budget_id, since it claims a whole reviewed month rather than one budget
                    // (ADR-0020) — but still profile-scoped residue the wipe must reach.
                    demo.deleteBudgetReviews(DemoModeRepository.DEMO_PROFILE_ID)
                    // Issue 2.6: not written by enter(), but produced while the user browses — the
                    // daily job snapshots whichever profile is active. A profile-scoped table the
                    // wipe does not reach is the residue ADR-0006 forbids.
                    demo.deleteNetWorthSnapshots(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteRecurringRules(DemoModeRepository.DEMO_PROFILE_ID)
                    // Issue 3.3: lines before their parents, for the same reason the profile row
                    // goes last — a failure in between must not strand children behind (ADR-0006).
                    demo.deleteTransactionSplits(DemoModeRepository.DEMO_PROFILE_ID)
                    // Issue 3.6: the tag links before either row they join, then the tags. The demo
                    // dataset seeds none, but a user who tags a demo transaction while browsing
                    // creates both — and a table the wipe cannot reach is residue (ADR-0006).
                    // Issue 3.9: same reasoning as the snapshot above — the daily SMS scan writes
                    // drafts against whichever profile is active, so a demo session on a phone whose
                    // owner opted in leaves inferences drawn from their real inbox behind.
                    // Issue 3.8's table, never wiped by the exit until `ProfileWipeCallSitesTest`
                    // said so — the restore's wipe has always deleted it. The demo dataset seeds no
                    // attachments, but a user who scans a real receipt while browsing the demo
                    // creates one, and it is a photo of their own bill.
                    //
                    // **The rows go; the encrypted blobs do not.** `DemoDao.attachmentFileNames`
                    // exists to list them and has never had a caller — see ADR-0078's open finding.
                    demo.deleteAttachments(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteSmsDrafts(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteTransactionTags(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteTags(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteTransactions(DemoModeRepository.DEMO_PROFILE_ID)
                    // After the transactions: they are what point at a batch (ADR-0078).
                    demo.deleteImportBatches(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteCategories(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteAccounts(DemoModeRepository.DEMO_PROFILE_ID)
                    demo.deleteProfile(DemoModeRepository.DEMO_PROFILE_ID)
                    // The deletes return row counts nobody acts on — "how many rows did the demo
                    // have?" is not a question with a consequence. What matters is that none are
                    // left, and DemoDao.countRowsFor is what asserts that.
                    Unit
                }
            }
        }
}
