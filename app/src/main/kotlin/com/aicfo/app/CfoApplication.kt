package com.aicfo.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.aicfo.app.cloud.CloudAssistGate
import com.aicfo.app.di.ProfileZoneProvider
import com.aicfo.app.notification.CfoNotifications
import com.aicfo.app.sms.SmsConsentWatcher
import com.aicfo.app.widget.WidgetBlurWatcher
import com.aicfo.app.work.BalanceIntegrityWorker
import com.aicfo.app.work.BudgetAlertWorker
import com.aicfo.app.work.CardAlertWorker
import com.aicfo.app.work.InsightRefreshWorker
import com.aicfo.app.work.MarketPriceWorker
import com.aicfo.app.work.NetWorthSnapshotWorker
import com.aicfo.app.work.ScheduledTransactionWorker
import com.aicfo.app.work.SmsScanWorker
import com.aicfo.app.work.WidgetRefreshWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application entry point and Hilt dependency-injection root.
 *
 * Why:  §21.2 / ARC-003 — the app is a single-Activity Compose host whose object graph is built by
 *       Hilt; `@HiltAndroidApp` bootstraps that graph once at process start.
 * What: the custom [Application], plus the one piece of startup work the app must do: begin
 *       tracking the profile time zone.
 * Result: constructor injection everywhere, and a `Clock` that resolves in the user's zone.
 * Changelog: 2026-07-19 — Created for issue 1.1.
 *            2026-07-25 — Issue 1.10: starts [ProfileZoneProvider].
 *            2026-08-01 — Issue 2.6: became a `Configuration.Provider` and schedules the daily
 *            net-worth snapshot — the app's first background work.
 *
 * Starting the collector here rather than in the provider's constructor keeps object construction
 * free of side effects — Hilt may build the graph earlier than the app is ready, and a test must be
 * able to create the provider without also launching a coroutine.
 */
@HiltAndroidApp
class CfoApplication : Application(), Configuration.Provider {
    @Inject
    lateinit var profileZoneProvider: ProfileZoneProvider

    /**
     * Erases pending SMS drafts when the consent is withdrawn (issue 3.9; P-01).
     *
     * Started here rather than called from each revoke site, so a future screen that revokes cannot
     * forget — see `SmsConsentWatcher` for the argument.
     */
    @Inject
    lateinit var smsConsentWatcher: SmsConsentWatcher

    /**
     * Masks the home-screen widget when the privacy blur goes on (issue 5.5; P-01).
     *
     * Started here for the same reason [smsConsentWatcher] is: the widget must hide whichever
     * screen turned the flag on, including screens not written yet — and it must hide while the
     * app is locked, which is why it is a watcher of its own and not part of the refresh worker.
     */
    @Inject
    lateinit var widgetBlurWatcher: WidgetBlurWatcher

    /**
     * Keeps the cloud-assistant consent in memory (ADR-0088; P-01).
     *
     * Started here so the answer is known before the first chat question, and so a consent
     * withdrawn on any screen stops the next cloud call.
     */
    @Inject
    lateinit var cloudAssistGate: CloudAssistGate

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    /**
     * WorkManager's configuration, using Hilt's worker factory (issue 2.6).
     *
     * Why: `NetWorthSnapshotWorker` takes constructor dependencies, which WorkManager's default
     *      factory cannot supply — it only knows the two-argument constructor. Providing the
     *      factory here is what lets a worker be injected like everything else (ARC-003).
     */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    /**
     * Input:  none. Output: none (starts the profile-zone collector and schedules the daily jobs).
     *
     * Scheduling on every launch is safe and deliberate: each request is enqueued as unique work
     * with `KEEP`, so an existing job survives untouched and a user who has never had one gets it.
     *
     * Changelog: 2026-08-02 — Issue 2.7 added the balance-integrity job beside the snapshot one.
     *            They are independent and carry separate unique names; sharing one would mean only
     *            whichever was enqueued first ever ran.
     *            2026-08-03 — Issue 3.4 added the scheduled-transaction posting job (FR-TXN-010).
     *            Unlike the other two it is not load-bearing: balances derive from the booked date,
     *            so if this job never ran the figures would still be right.
     *            2026-08-13 — Issue 4.5 added the budget-alert job (FR-BUD-004), and the notification
     *            channel it posts into. Also not load-bearing: the band shows in-app regardless, so a
     *            job that never ran would cost the interruption, not the information.
     *            2026-08-17 — Issue 6.1 added the card-payment alert job (FR-ACC-002). Load-bearing
     *            in a way none of the others are: a run that never happens is a reminder the user
     *            never got, and the cost of that is a late fee plus interest on a whole statement.
     *            2026-08-17 — Issue 5.5 added the widget refresh, and it is the *least* load-bearing
     *            of the six: it writes no fact, only a display cache, so a run that never happened
     *            leaves a stale widget and nothing else. It is also the only one enqueued twice —
     *            `schedule` for the six-hourly cadence and `refreshNow` for this launch, because a
     *            widget six hours behind the app the user just closed is the case worth fixing.
     */
    override fun onCreate() {
        super.onCreate()
        profileZoneProvider.start()
        smsConsentWatcher.start()
        widgetBlurWatcher.start()
        cloudAssistGate.start()
        // Before any notification is sent, so the channel is in system settings for a user who wants
        // to turn it down in advance. Re-creating an existing channel is a no-op (issue 4.5).
        CfoNotifications.createChannels(this)
        NetWorthSnapshotWorker.schedule(this)
        BalanceIntegrityWorker.schedule(this)
        ScheduledTransactionWorker.schedule(this)
        SmsScanWorker.schedule(this)
        BudgetAlertWorker.schedule(this)
        CardAlertWorker.schedule(this)
        // Issue 9.5: §7.2's day-rollover trigger. The feed has to be true when the user next looks,
        // and a crunch day arriving is nobody's tap.
        InsightRefreshWorker.schedule(this)
        WidgetRefreshWorker.schedule(this)
        // The only scheduled job that can reach a network, and the only one carrying a constraint
        // (issue 6.5). In a shipping build it finds the market-data client unconfigured and does
        // nothing, so the app remains fully functional in airplane mode (P-04).
        MarketPriceWorker.schedule(this)
        WidgetRefreshWorker.refreshNow(this)
    }
}
