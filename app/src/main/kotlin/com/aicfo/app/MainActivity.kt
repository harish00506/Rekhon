package com.aicfo.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aicfo.app.lock.AppLockGate
import com.aicfo.app.navigation.CfoNavHost
import com.aicfo.app.navigation.CfoRoute
import com.aicfo.app.navigation.CfoTabChrome
import com.aicfo.app.navigation.OpenRequestedScreen
import com.aicfo.app.navigation.OpenTargetViewModel
import com.aicfo.app.navigation.TopLevelTab
import com.aicfo.app.tour.HomeTourHost
import com.aicfo.app.undo.UndoSnackbar
import com.aicfo.app.work.MarketPriceWorker
import com.aicfo.core.designsystem.component.CfoDemoBanner
import com.aicfo.core.designsystem.component.CfoTourTarget
import com.aicfo.core.designsystem.component.LocalCurrency
import com.aicfo.core.designsystem.component.LocalHeaderAction
import com.aicfo.core.designsystem.component.LocalPrivacyBlur
import com.aicfo.core.designsystem.component.cfoTourTarget
import com.aicfo.core.designsystem.theme.CfoDimens
import com.aicfo.core.designsystem.theme.CfoTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlin.system.exitProcess

/**
 * The single host Activity (ARC-001, ARC-004).
 *
 * Why:  §21.2 — one Activity hosts the whole app and the nav graph routes between features. It
 *       applies [CfoTheme] rather than a bare `MaterialTheme` so every screen inherits the design
 *       tokens from issue 1.8; a screen that themed itself would drift the moment a token changed.
 * What: an `@AndroidEntryPoint` activity hosting [CfoNavHost] inside a themed, edge-to-edge
 *       `Scaffold`.
 * Result: the app the user actually launches.
 * Changelog: 2026-07-19 — Created for issue 1.1 as a placeholder.
 *            2026-07-25 — Issue 1.10: real theme, edge-to-edge, and the typed nav graph.
 *            2026-07-25 — Issue 2.1: waits for the start destination, so a new install opens on
 *            onboarding rather than an empty dashboard.
 *            2026-07-26 — Issue 2.2: became a `FragmentActivity` and the graph moved inside
 *            [AppLockGate].
 *            2026-07-28 — Issue 2.4: the graph moved inside [AppContent], which labels it as a demo.
 *            2026-11-25 — Rekhon redesign: theme takes the stored mode and accent ([AppThemeViewModel]).
 *            2026-12-03 — UI audit: the Scaffold pads top and sides only; the bottom inset moved
 *            to whoever owns the bottom edge, so the tab bar is no longer inset twice.
 *            2026-12-25 — A notification or widget tap opens the screen it is about.
 *
 * `enableEdgeToEdge()` before `setContent`, with the `Scaffold`'s insets applied to the content —
 * drawing under the system bars without consuming their insets is how content ends up hidden
 * behind the status bar or the keyboard.
 *
 * **A `FragmentActivity`, not a `ComponentActivity` (issue 2.2).** AndroidX `BiometricPrompt`
 * requires one — it hosts itself in a fragment — and SEC-002 requires BiometricPrompt. Nothing else
 * about the activity is fragment-based; `FragmentActivity` extends `ComponentActivity`, so Compose,
 * Hilt and the nav graph are unaffected.
 */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val openTarget: OpenTargetViewModel by viewModels()

    /**
     * Input:  [savedInstanceState] — the saved UI state, if any.
     * Output: none (installs the Compose content).
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        // Issue 11.2: before anything is composed. The first frame of this app is the lock screen,
        // and a flag applied from inside a composition would miss it (§23, FR-PRIV-*).
        SecureWindow.applyTo(this)
        super.onCreate(savedInstanceState)
        // Only a fresh start: a recreated activity, or one reopened from Recents, is handed the old
        // intent again, and the user did not tap that notification a second time.
        val isReplayed = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !isReplayed) openTarget.request(intent.action)
        setContent {
            // Issue 10.8: the language wraps everything, the lock screen included — a PIN prompt in
            // a language the user does not read is a poor way to start. Its own state holder, so
            // nothing that opens the encrypted database is composed before the PIN (SEC-002).
            val languageViewModel: AppLanguageViewModel = hiltViewModel()
            val language by languageViewModel.language.collectAsStateWithLifecycle()
            // Rekhon redesign (ADR-0083): the stored light/dark choice and the user's accent hex,
            // read from settings alone so the lock screen is themed without opening the database.
            val themeViewModel: AppThemeViewModel = hiltViewModel()
            val appearance by themeViewModel.appearance.collectAsStateWithLifecycle()
            LocalisedContent(language) {
                CfoTheme(darkTheme = appearance.isDark(isSystemInDarkTheme()), accent = appearance.accent) {
                    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                        // Top and sides only. The bottom inset is applied below the graph by
                        // whoever owns the bottom edge: the tab bar fills the gesture area with its
                        // own surface, and every other screen pads itself (UI audit 2026-12-03 —
                        // padding here too left a grey strip under a bar that was inset twice).
                        val layoutDirection = LocalLayoutDirection.current
                        Box(
                            modifier =
                                Modifier.padding(
                                    start = innerPadding.calculateStartPadding(layoutDirection),
                                    top = innerPadding.calculateTopPadding(),
                                    end = innerPadding.calculateEndPadding(layoutDirection),
                                ),
                        ) {
                            // Everything below is composed only once the session is unlocked (SEC-002).
                            // The gate wraps the graph rather than being a destination inside it, so
                            // there is no navigation — deep link, restored back stack or otherwise —
                            // that reaches a screen without passing it. It covers onboarding too.
                            AppLockGate {
                                // API-002: one market-price refresh per open. Inside the gate, so it is
                                // composed exactly once per unlock and never on a locked device — and
                                // it enqueues work rather than fetching, so the activity never touches
                                // a repository. With no backend configured the job does nothing (6.5).
                                val context = LocalContext.current
                                LaunchedEffect(Unit) { MarketPriceWorker.refreshNow(context) }

                                // The graph is only built once the stored onboarding flag has been read.
                                // Until then the surface stays empty rather than guessing: a returning
                                // user must never see the welcome screen appear and vanish. This is a
                                // disk read of one small file, so it is a frame or two, not a splash.
                                val viewModel: MainViewModel = hiltViewModel()
                                RereadStartWhenLocked(viewModel)
                                StartedApp(viewModel, openTarget)
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * A notification or widget tap while the app is already running.
     * Result: the screen it names opens, after the lock if there is one.
     * Input:  [intent] — the tap's intent. Output: none. Changelog: 2026-12-25 — Created.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openTarget.request(intent.action)
    }
}

/**
 * The app from its first screen on, with amounts in the profile's currency (ADR-0093).
 * Why:    the currency goes around the undo message as well as the graph, because both show amounts.
 * Result: nothing until the stored onboarding flag has been read. Input: [viewModel]; [openTarget].
 * Output: none. Changelog: 2026-12-26 — Created. 2026-12-31 — The Home tour sits above the app.
 */
@Composable
private fun StartedApp(
    viewModel: MainViewModel,
    openTarget: OpenTargetViewModel,
) {
    val startDestination by viewModel.startDestination.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalCurrency provides currency) {
        startDestination?.let { start ->
            val navController = rememberNavController()
            HomeTourHost(navController) { onTakeTour ->
                AppContent(start, navController, viewModel, openTarget, onTakeTour)
            }
        }
    }
}

/**
 * The navigation graph, with the demo label above it (issue 2.4; FR-ONB-004, P-02).
 *
 * Why:  **the banner wraps the graph rather than living inside a screen**, which is the same
 *       argument [AppLockGate] makes one level up: a per-screen label is one forgotten screen away
 *       from showing a user fabricated figures with nothing saying so. Composed here, no destination
 *       — existing, added later, or reached by a deep link — can render without it.
 *
 *       The `NavController` is created above this rather than inside [CfoNavHost] because the exit action
 *       has to navigate: leaving the demo returns to onboarding, and a controller owned by the graph
 *       would be out of reach of the banner sitting above it.
 * What: a column of the banner (when active) and the graph.
 * Result: the app is unmistakable as a demo while one is loaded, and one tap from leaving it.
 * Changelog: 2026-07-28 — Created for issue 2.4.
 *
 * Changelog: 2026-08-02 — Issue 3.1: the global add-transaction FAB sits here, over the graph.
 *            2026-11-25 — Rekhon redesign: the five-tab bottom bar and the quick-actions sheet.
 *            2026-12-03 — The Undo snackbar for a just-saved transaction (ADR-0085).
 *            2026-12-03 — UI audit: owns the bottom inset when no tab bar does; the privacy toggle
 *            moved into each screen's header ([LocalHeaderAction]) and stays off the forms.
 *
 * Input:  [startDestination] — decided by [MainViewModel]; [navController]; [onTakeTour] — replays the
 *         Home tour; [viewModel] — supplies the demo flag and
 *         the wipe; [openTarget] — the screen a notification or widget tap asked for.
 * Output: the rendered app.
 */
@Composable
private fun AppContent(
    startDestination: CfoRoute,
    navController: NavHostController,
    viewModel: MainViewModel,
    openTarget: OpenTargetViewModel,
    onTakeTour: () -> Unit,
) {
    OpenRequestedScreen(navController, openTarget)
    // Walked back from the context rather than taken from `LocalActivity`, which this project's
    // Compose version does not have. Issue 10.8 established the walk: `LocalContext` here may be a
    // wrapper rather than the Activity itself.
    val activity = LocalContext.current.findActivity()
    val isDemoActive by viewModel.isDemoActive.collectAsStateWithLifecycle()
    val isBlurred by viewModel.isPrivacyBlurred.collectAsStateWithLifecycle()
    val currentEntry by navController.currentBackStackEntryAsState()
    // Rekhon redesign (ADR-0083): the bottom bar shows on the five tab roots only.
    val tab = TopLevelTab.of(currentEntry?.destination)
    var tabBarHeight by remember { mutableIntStateOf(0) }

    // The capture guard is not here any more. Issue 5.3 tied FLAG_SECURE to this toggle, which
    // meant the window was capturable whenever the blur was off — the default. Issue 11.2 made the
    // policy always-on and moved it to `onCreate` (`SecureWindow`); the blur still masks the text.

    // With no tab bar to own the bottom edge, the screen keeps clear of the gesture area itself.
    val bottomInset = if (tab == null) Modifier.windowInsetsPadding(BottomSystemInset) else Modifier
    Column(modifier = Modifier.fillMaxSize().then(bottomInset)) {
        if (isDemoActive) DemoBanner(viewModel, navController)
        // A Box rather than a second Scaffold: MainActivity's already owns the window insets, and
        // nesting one inside it would apply them twice and push the FAB above the gesture bar.
        // The bar already keeps the graph clear of the bottom edge, so a screen that pads for the
        // keyboard must not add the bar's height again: it left a gap above the keys (2026-12-27).
        Box(modifier = Modifier.weight(1f).consumeWindowInsets(WindowInsets(bottom = tabBarHeight))) {
            // Issue 5.3: provided around the graph rather than inside a screen — the argument the
            // demo banner above makes, for the same reason. No destination, existing or added
            // later, can render an amount outside this provider.
            // UI audit 2026-12-03: the privacy toggle goes into each screen's header rather than
            // floating over the graph, where scrolled content slid underneath it. Not on the
            // full-screen forms, where it read as one of the form's own controls.
            val headerAction =
                headerActionFor(currentEntry, isBlurred, viewModel::setPrivacyBlur) {
                    navController.navigate(CfoRoute.Settings)
                }
            CompositionLocalProvider(LocalPrivacyBlur provides isBlurred, LocalHeaderAction provides headerAction) {
                CfoNavHost(
                    startDestination = startDestination,
                    navController = navController,
                    onEraseComplete = { endProcessAfterErase(activity) },
                    onTakeTour = onTakeTour,
                )
            }
            // On a tab root the bar's centre button is the one-tap add (FR-TXN-002), so the FAB
            // would be a second copy of the same control; elsewhere it stays.
            // Only on the screens that are about transactions (UI audit 2026-12-03, Fitts): elsewhere
            // it covered the screen's own button or its closing line. See showsFloatingAdd().
            if (tab == null && currentEntry.showsAddTransactionFab() && currentEntry.showsFloatingAdd()) {
                CfoAddTransactionFab(
                    onClick = { navController.navigate(CfoRoute.AddTransaction) },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(CfoDimens.spaceMd),
                )
            }
            // ADR-0085: "Saved · Undo" after Add transaction closes, above the bottom bar.
            UndoSnackbar(modifier = Modifier.align(Alignment.BottomCenter).padding(CfoDimens.spaceMd))
        }
        Box(modifier = Modifier.onSizeChanged { tabBarHeight = it.height }) {
            CfoTabChrome(tab = tab, navController = navController)
        }
    }
}

/**
 * The controls a screen header shows at its trailing edge (UI audit 2026-12-03).
 *
 * Why:  the privacy toggle belongs in every header, and Home's header also carries the way into
 *       Settings now that "You" is no longer a tab. Built here, outside [AppContent], to keep that
 *       function within the 40-line guide (§21.6).
 * What: `null` on Onboarding and Add transaction; on Home, the You button and the toggle; on every
 *       other screen, the toggle alone.
 * Result: the value handed to `LocalHeaderAction`.
 * Changelog: 2026-12-03 — Created for the UI audit.
 * Input:  [entry] — the current back-stack entry; [blurred] — the blur state; [onToggleBlur] — flips
 *         it; [onOpenYou] — opens Settings. Output: the composable, or `null`.
 */
private fun headerActionFor(
    entry: NavBackStackEntry?,
    blurred: Boolean,
    onToggleBlur: (Boolean) -> Unit,
    onOpenYou: () -> Unit,
): (@Composable () -> Unit)? {
    if (!entry.showsAddTransactionFab()) return null
    val onHome = entry?.destination?.hasRoute(CfoRoute.Dashboard::class) == true
    return {
        Row(horizontalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm)) {
            if (onHome) CfoYouButton(onClick = onOpenYou, modifier = Modifier.cfoTourTarget(CfoTourTarget.SETTINGS))
            CfoPrivacyBlurToggle(blurred = blurred, onToggle = onToggleBlur)
        }
    }
}

/**
 * Whether the floating add button belongs on the current pushed screen (UI audit 2026-12-03).
 * Why:    the walk-through found it over the chat's Ask button, over the tax screen's Compare button
 *         and closing line, over the calculator's footer, the account form's last option and the
 *         money-order's disclaimer. Excluding screens one by one kept missing the next one, so this
 *         is an allow-list: the screens that are about transactions. Every tab root has the bar's
 *         round add, so recording a spend stays one tap from any tab (FR-TXN-002).
 * Result: `true` on the transaction list and an account's holdings.
 * Changelog: 2026-12-03 — Created for the UI audit (first as an exclusion list).
 * Input:  the receiver — the current back-stack entry. Output: [Boolean].
 */
private fun NavBackStackEntry?.showsFloatingAdd(): Boolean {
    val destination = this?.destination ?: return false
    return destination.hasRoute(CfoRoute.Transactions::class) || destination.hasRoute(CfoRoute.Holdings::class)
}

/**
 * Whether the add-transaction FAB belongs over the current destination (issue 3.1; FR-TXN-002).
 *
 * Why:    FR-TXN-002 says add-transaction is reachable in **one tap**, and the honest reading of
 *         that is a FAB the user does not first have to navigate to — so it lives above the graph
 *         rather than inside one screen. Two destinations have to opt out. **Onboarding**, because a
 *         user who has no profile yet has no account to spend from and the flow must not be
 *         escapable sideways. **The capture screen itself**, because a FAB that reopens the screen
 *         it is already on is a button that does nothing, and it would sit over the Save button.
 *
 *         It needs no check for the lock screen: this whole composable is inside `AppLockGate`, so a
 *         locked session never composes it at all.
 * Result: `true` on the dashboard, the transaction list, accounts and the account editor; `false` on
 *         onboarding, on the capture screen, and before the first destination has resolved.
 * Input:  the receiver — the current back-stack entry, `null` until the graph settles.
 * Output: [Boolean].
 * Changelog: 2026-08-02 — Created for issue 3.1.
 */
private fun NavBackStackEntry?.showsAddTransactionFab(): Boolean {
    val destination = this?.destination ?: return false
    // `NavDestination.Companion.hasRoute` — the typed overload. Without that import it resolves to
    // the String one and the check silently compares a route object against a path.
    return !destination.hasRoute(CfoRoute.Onboarding::class) &&
        !destination.hasRoute(CfoRoute.AddTransaction::class)
}

/**
 * The one-tap entry to capture (issue 3.1; FR-TXN-002).
 *
 * Why:    a named composable rather than a `FloatingActionButton` inline in [AppContent], so a test
 *         can render and click it without standing up the whole app — half of FR-TXN-002's tap
 *         budget is asserted against this function, and the other half against
 *         `AddTransactionContent`.
 *
 *         The content description is what a screen reader announces; an icon-only button without one
 *         is announced as "button" and is unusable (§21.6's accessibility line).
 * Result: the composition. Input: [onClick]; [modifier]. Output: none.
 * Changelog: 2026-08-02 — Created for issue 3.1.
 */
@Composable
internal fun CfoAddTransactionFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FloatingActionButton(onClick = onClick, modifier = modifier) {
        Icon(imageVector = Icons.Filled.Add, contentDescription = stringResource(R.string.add_transaction))
    }
}

/**
 * The label that says the figures on screen are invented (issue 2.4; FR-ONB-004, P-02).
 * Why:    lifted out of [AppContent] by issue 11.4, which pushed that function past detekt's length
 *         limit. It is one unit of behaviour — the banner and the only thing it does — so it reads
 *         better named than inline.
 * Result: the banner, and on exit a return to onboarding with the demo's dashboard unreachable by
 *         Back: the user is going back to a flow they never completed, and the app must look to them
 *         exactly as it did before they tapped into the demo.
 * Input:  [viewModel] — clears the demo; [navController] — navigates. Output: the composition.
 * Changelog: 2026-10-01 — Extracted from [AppContent] for issue 11.4.
 */
@Composable
private fun DemoBanner(
    viewModel: MainViewModel,
    navController: NavHostController,
) {
    CfoDemoBanner(
        message = stringResource(R.string.demo_banner_message),
        actionText = stringResource(R.string.demo_banner_exit),
        onExit = {
            viewModel.exitDemo()
            navController.navigate(CfoRoute.Onboarding) {
                popUpTo<CfoRoute.Dashboard> { inclusive = true }
            }
        },
    )
}

/**
 * Closes the app once an erase has destroyed this installation's keys (issue 11.4).
 * Why:    `finishAndRemoveTask` clears the task so the recents entry cannot reopen into a dead
 *         graph, and the process is ended because every handle it holds — the Room database, the
 *         Tink primitives, the DataStore — points at a key that no longer exists. Navigating back
 *         to onboarding instead would mean each of those failing one at a time in front of a user
 *         who has just been told the operation succeeded. The next launch is a fresh install, which
 *         is what they asked for.
 * Result: the task is gone and the process exits; this function does not return.
 * Input:  [activity] — the host, or `null` if it could not be resolved, in which case the process
 *         still ends: that is the half that matters.
 * Output: none.
 * Changelog: 2026-10-01 — Created for issue 11.4.
 */
private fun endProcessAfterErase(activity: Activity?) {
    activity?.finishAndRemoveTask()
    exitProcess(0)
}

/**
 * Walks a context chain back to the Activity that owns it (issue 11.4).
 * Why:    `LocalContext` is not necessarily the Activity — issue 10.8 wrapped it in a
 *         `ContextWrapper` so the app could change language without recreating, and a `as?` cast
 *         against that wrapper returns null. The erase needs the real Activity to clear its task.
 * Result: the Activity, or `null` if this context has none — in which case the erase still ends
 *         the process, which is the part that matters.
 * Input:  the receiver. Output: [Activity]`?`.
 * Changelog: 2026-10-01 — Created for issue 11.4.
 */
private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

/** The bottom system-bar inset alone: the sides are already applied by the activity's Scaffold. */
internal val BottomSystemInset: WindowInsets
    @Composable get() = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)

/**
 * Asks [MainViewModel] to re-read where the app starts whenever the lock hides the graph.
 *
 * Why:  [AppLockGate] removes everything inside it while locked and composes a fresh graph on
 *       unlock. The graph's start destination was read once at cold start, so someone who finished
 *       onboarding in this process was put back on onboarding at every unlock (device report
 *       2026-12-09). Leaving composition is the moment there is no graph to disturb.
 * What: a `DisposableEffect` placed inside the gate; its `onDispose` runs when the lock appears.
 * Result: the next graph starts from what is on disk now. A configuration change (rotation,
 *       language) is skipped: the same destination still applies and the back stack is restored.
 * Changelog: 2026-12-09 — Created.
 * Input:  [viewModel] — the activity-scoped view model that owns the start destination.
 * Output: none; composes nothing.
 */
@Composable
private fun RereadStartWhenLocked(viewModel: MainViewModel) {
    // The same walk as [AppContent]: `LocalContext` may be a wrapper rather than the Activity.
    val activity = LocalContext.current.findActivity()
    DisposableEffect(viewModel) {
        onDispose {
            if (activity?.isChangingConfigurations != true) viewModel.refreshStartDestination()
        }
    }
}
