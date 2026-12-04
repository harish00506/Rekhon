# 2026-12-03 — UI audit: the header toggle, the bottom inset, and a tab that would not scroll

The user asked to "fix all the UI and UX issues". The app sets `FLAG_SECURE` on every window
(issue 11.2), so its screens can't be captured. For this audit only, on a local debug build, the
`SecureWindow.applyTo(this)` line was commented out (with the user's agreement). Every tab, Add
transaction and Your debts were then screenshotted on the `CfoTest` emulator, and the line was
restored before any test run. `git diff` shows it unchanged.

## Decisions this session

1. **The privacy toggle moves into the screen header.** It used to float over the nav graph at
   top-end, which caused three faults. The first card on Home, Plan and Settings started 4px under
   it. Scrolled content slid underneath it: on Home it covered "See all", and in Settings the end
   of a text field. On Add transaction it sat beside Cancel, where it read as one of the form's
   controls. Pinning it harder would not fix this, because the problem is the floating itself. So
   `:core:designsystem` gains `LocalHeaderAction`, a nullable composable defaulting to `null`.
   `CfoScreenHeader` renders it at its trailing edge. `CfoTopBar` renders it only when the screen
   passes no `action`, because chat uses that slot. `:app` provides the toggle around `CfoNavHost`,
   or `null` on Onboarding and Add transaction (the predicate the FAB already used). A composition
   local, not a parameter on 33 call sites, because the toggle needs the settings store that only
   `:app` holds. ARC-001 forbids `:core:designsystem` depending on `:app`.
   *Rejected:* hiding the floating toggle when a screen scrolls (`:app` cannot see each screen's
   scroll state) and adding a parameter to every header (33 sites, every feature would need to know
   about the toggle).

2. **Eye glyphs, not Search / Lock.** Amounts-visible drew a magnifying glass, which reads as
   search, and the control's job is show/hide. `CfoIcons.AmountsVisible` / `AmountsHidden` map to
   Material Rounded `Visibility` / `VisibilityOff`. `material-icons-extended` is already a
   `:core:designsystem` dependency (DECISIONS, Rekhon redesign), so no dependency changes. The glyphs
   differ in shape, so the state reads in greyscale.

3. **The bottom edge belongs to whoever draws there.** The activity Scaffold padded all four
   insets, and Material's `NavigationBar` padded the bottom inset again. The result was a bar inset
   twice, with a strip of background grey under it. The Scaffold now pads top and sides only.
   `CfoBottomBar` fills the gesture area with its own surface. `AppContent` pads the bottom when no
   tab bar shows, and `AppLockGate` pads the lock screen. The bar also gains an 8dp side margin, so
   the first and last tabs' selected pill no longer touches the screen edge.

4. **`CfoListRow` drops its horizontal padding.** Every row sits in a container that already pads
   its sides (a card, a sheet or a screen column). The second inset pushed icons 16dp in from the
   card's own title. Checked across all 36 call sites by file (cards, `QuickActionsSheet` with
   `spaceLg`, screen columns with `spaceMd`).

5. **The Accounts tab scrolls as one column.** Its list was a `LazyColumn` under a fixed block of
   hero, buttons and links. On a phone that left the list a sliver, and the account's Edit /
   Reconcile / Close / Delete buttons sat under the tab bar, unreachable. A household has a handful
   of accounts, so a plain `Column` in a `verticalScroll` costs nothing.

6. **Reports sections group visually** (first as cards; the unslop pass below swapped those for spacing). Each section emitted its header and lines straight
   into the screen column, so a header sat as far from its own body as from the next section, and
   nothing grouped. Each section now wraps its body in `CfoCard`, keeping its early returns.

7. **Smaller fixes.**
   - English `setup_progress` "one" form: "1 of 3 step done" is now "1 of 3 steps done". The plural
     quantity stays the done count, which hi/kn/ta agree with.
   - Label tracking (`labelSmall` 0.8sp, `labelMedium` 0.6sp) drops to 0.1sp in the theme. Those values were for all-caps overlines, and after the unslop pass no label is uppercase. This fixes the bottom-bar names, the "Rules …" lines and every other mixed-case label at once.
   - The Accounts and account-editor switches move after their labels, as in Settings.
   - The hero's outlined button is filled with the card colour, so the shield watermark no longer
     shows through it.
   - "Nothing has been paid or moved — this is arithmetic." is now muted `bodySmall` instead of
     the overline style.
   - Reports' needs/wants/savings empty line is now `bodyMedium`, like the other section text.

8. **A list row stacks its amount under the text at large font scales.** Re-recording the goldens
   showed the Accounts 200%-font baseline with the account name crushed to "HDF / C / Savi / ngs".
   That baseline was not in git: it came with uncommitted work already in the tree, so the fault
   predates this session. The cause is in `CfoListRow`: the trailing amount is measured first, at
   full width, and the text column gets the remainder. From a font scale of 1.5 the trailing slot
   now goes under the text. `ListRowLayoutTest` pins both layouts.

9. **Three section tests get a taller window, and the goldens are re-recorded.** `HealthSectionTest`,
   `ForecastSectionTest` and `StreamLoadSectionTest` render in Robolectric's default window, which
   does not scroll. The card's padding pushed their last lines below the fold ("The component is not
   displayed!"). The text still renders. They now run at `w400dp-h1600dp`, the pattern
   `AddTransactionFabTest` uses. The behaviour under test is unchanged. Paparazzi baselines were
   re-recorded for the 11 modules that render the changed shared components (ADR-0066: deliberate,
   only the modules touched, images inspected). 64 baselines had failed against the old pictures.

10. **Not changed, on purpose.**
   - The hero's "Add this month's income" button duplicates the checklist row.
     `DashboardFlowLawsTest` asserts the pair ("Twice on purpose", ADR-0085), so this is a recorded
     decision, not a slip.
   - The category chips' left indent is `CfoFieldRow`'s icon column (the emulator's floating
     keyboard toolbar hid the icon).

### The /unslop-design pass

The user then asked for the same audit through `/unslop-design`. Its scanner reads web files only,
so it ran over scratch copies: every English `strings.xml` (the copy) and every Compose source,
renamed to extensions it reads. It found 71 candidates in 6 patterns. 19 remain, each kept on
purpose.

| Pattern | Found | Done |
|---|---|---|
| 2 · dots between words | 35 strings, 13 Kotlin joins | Commas for lists ("Received ₹0.00, spent ₹0.00"), a colon for label and value ("Step 1: …", "Transfer: A → B", "Money available: Fine"), parentheses for a qualifier ("Suggested: Rent (rule R-12)", "Groceries (Default)"), and a word where one reads better ("₹40,000 to go by 1 Mar"). hi/kn/ta take the same separator per key. The tax screen's list bullet stays (`tax_bullet`, a real list) |
| 3 · eyebrows | Hero labels, stat tiles, Own/Owe, the lock line, the fund target, all `.uppercase()` with tracked label styles | Sentence case in untracked styles, by the user's choice (asked, because the Rekhon design set them). The lock screen's "LOCKED • ALL ON THIS PHONE" repeated its own "Locked" title, so it became "Everything stays on this phone." under the body |
| 6 · sparkle icons | `CfoIcons.Assistant` = `AutoAwesome` | Deleted; nothing used it |
| 7 · everything in a card | The Reports sections (boxed earlier this session), and the one-paragraph empty states on Plan and Your debts | Reports sections group by spacing (4dp within a section, 24dp between). Both empty states sit on the page. Onboarding's pledge and consent cards stay: they are disclosures the user reads before agreeing |
| 16 · "real" | 5 | "You have a real cushion" lost the filler word in all four locales. Kept: "real cover", "real tax" and "a real movement" (actual against shown), and "Nothing really" (an answer choice) |
| 8, 17, 18 | "quiet hours", "40%", 13 short sentences | Kept: do-not-disturb hours; `RULE-EMI-40` in `ai/rules/rulebook.md`; status confirmations ("Saved.") and error retries ("Try again.") |

**Removing the uppercase exposed a duplicate on the emergency-fund screen.** The status ("Building
up") and the target showed in both the hero and the card below it. The uppercase styling had hidden
the repetition from the tests' case-sensitive matcher and from the eye. The card now keeps only what
the hero doesn't show. The same card formatted its amounts with `MoneyFormatter.format`, so they
stayed visible under "Hide amounts". They now go through `maskedAmount`, as the hero does.

**It also exposed a real bug in the hero: "Target ₹0.00" for a fund that cannot be sized.** The
hero rendered the target line whatever the status. As "TARGET ₹0.00" it slipped past
`EmergencyFundFlowTest`'s `assertDoesNotExist("Target ₹0.00")`, which is case-sensitive. That is the
exact claim the test exists to forbid ("would tell somebody with nothing saved that their emergency
fund is complete"). The hero now hides the line while the status is `UNKNOWN`, as the card did.

**The two new app test classes skip the release variant.** `ComponentActivity` exists only in the debug
manifest (`ui-test-manifest` is `debugImplementation`). They join the exclusion list in
`app/build.gradle.kts` with `AddTransactionFabTest` and `CfoBottomBarTest`.

**New translations need a native read.** `lock_all_local` in hi/kn/ta ("सब इसी फ़ोन पर रहता है।",
"ಎಲ್ಲವೂ ಈ ಫೋನಿನಲ್ಲೇ ಇರುತ್ತದೆ.", "அனைத்தும் இந்த ஃபோனிலேயே இருக்கும்.") was built from the existing
fragments plus a verb.

### The navigation bar and the text weight

The user then said the bar needed fixing and that the app read "text heavy". Asked what bothered them
about the bar, they picked all three: too crowded, a label on every tab, and the odd + square. For the
text they picked folding the working **and** shortening the copy everywhere.

**The bar: four tabs, one round action, one label.** "You" left the bar. Five tabs and the add button
made a row of six. Settings is opened rarely, so it moved to a `CfoYouButton` beside the privacy toggle
in the Home header, and `SettingsScreen` gained a `CfoTopBar` back arrow (its bottom "Done" button, now
a duplicate, is gone). `NavigationBarItem(alwaysShowLabel = false)` leaves the name under the selected
tab only. The label stays in the semantics tree, so TalkBack still reads every tab. The add button is a
52dp round button in the accent colour with a 4dp shadow, instead of a dark rounded square. Settings
and its pages are no longer tab roots, so `isSettingsArea()` keeps the add FAB off them.

**The working folds behind one shared control.** `CfoWorking` (`:core:designsystem`) is a "How is this
worked out?" / "Hide the working" button, the pattern the Safe-to-spend hero has used since ADR-0085.
P-02 still holds: nothing is removed, only collapsed. What stays in view is what a person acts on:

| Screen | Stays in view | Folds |
|---|---|---|
| Reports, Every month typically | the three figures | the estimate note, the rules |
| Reports, Next 90 days | the lowest point, the crunch warning | components, seasonal terms, next items, provenance |
| Reports, Financial health | the score, the biggest lever | each pillar, the coverage, the rules |
| Home, Where should spare money go? | the step, the amount | the reason, the rule |
| Home, each insight | the finding, what to do | the engine and rule line |
| Emergency fund | (already folded) | the rules line joined the existing working |

**Copy shortened, 23 strings in four languages.** The empty states, intros, coaching lines, Settings
bodies and form help text, about half their length on average (the card-help text went from 393
characters to about 180). The hi/kn/ta versions were made by trimming each existing translation, so
the terms stay the same. They still need a native read. Kept at full length on purpose, because every
clause carries weight: the erase warning, the backup passphrase warning, the import warning, the SEBI
disclaimer, and the consent texts (`consents_intro`, onboarding's consent and pledge).

### Every page reviewed, Reports charted, and the flows checked against the Laws of UX

The user asked for a review of every page, graphics on Reports, and the flows checked against the
Laws of UX. The full write-up, with the 30-law scorecard, the fixes and the open items, is
[docs/report/2026-12-03-laws-of-ux-flow-review.md](../report/2026-12-03-laws-of-ux-flow-review.md).
In short:

- **Reports charts.** `CfoMeterBar`, `CfoLegendItem` and `CfoBandChart` were added to
  `:core:designsystem`, and `ReportsCharts.kt` in `:feature:dashboard`. Received against spent
  is drawn as bars; needs/wants/savings (plan) and needs/wants/kept (actual) as proportion bars
  with legends; the typical month as one bar in three shades of the accent; the 90 days as an
  expected line inside its p10–p90 band; health as a ring plus a bar per pillar. Every value comes
  from an engine. The only arithmetic is the drawing ratio, which is pixels, not money (P-03,
  MNY-001). The sentences stay beside the charts. Needs moved off red (it read as "bad"). The
  buffer line is drawn only near the band (`bufferNearBand`, unit-tested at its edge). The score
  sentence moved into the ring's screen-reader description.
- **The floating add became an allow-list** (Transactions, Holdings). The walk-through found it
  over Chat's Ask button, Tax's Compare button and four footers. Excluding screens one at a time
  kept missing the next one.
- **Row delete moved to a ⋮ menu** on Transactions. `RowTrailing` moved to its own file, which
  took `TransactionsScreen.kt` back under 500 lines (it was 531 before this session).
- **The calculator shows fields only when there is something to compute.** **Goals and Settings**
  have back arrows instead of stray buttons. **The account type** is asked first.
- **One `CfoFootnote`** for every P-07 closing line. **Categories** is one card with dividers.
  **Top-bar titles** keep a gap from the tiles. **The money order** cites rules inline only for
  the active step and folds the rest. **Market's** duplicate "never buys anything" was dropped in
  four locales.

## Flow changed this session

```
MainActivity.setContent
└─ Scaffold { innerPadding → Box(padding start/top/end only) }        bottom no longer padded here
   └─ AppLockGate
      ├─ LOCKED → Box(windowInsetsPadding(navigationBars.bottom)) { LockScreen }
      └─ AppContent
         ├─ Column(+ bottom inset only when tab == null)
         ├─ headerAction = showsAddTransactionFab ? { CfoPrivacyBlurToggle } : null
         ├─ CompositionLocalProvider(LocalPrivacyBlur, LocalHeaderAction provides headerAction)
         │    └─ CfoNavHost → CfoScreenHeader / CfoTopBar → LocalHeaderAction.current?.invoke()
         └─ CfoTabChrome → CfoBottomBar(windowInsets = navigationBars.bottom + 8dp sides)
```

## Code changed this session

| Path | What it does now |
|------|------------------|
| `core/designsystem/.../component/LocalHeaderAction.kt` | New: the app-wide trailing header control, `null` by default |
| `core/designsystem/.../component/CfoSectionHeader.kt` | `CfoScreenHeader` is a row: title column, then `LocalHeaderAction`; min height 48dp |
| `core/designsystem/.../component/CfoTopBar.kt` | Trailing slot falls back to `LocalHeaderAction` when no `action` is passed |
| `core/designsystem/.../component/CfoIcons.kt` | `AmountsVisible` / `AmountsHidden` eye glyphs |
| `core/designsystem/.../component/Components.kt` | `CfoListRow` pads vertically only; trailing slot under the text from font scale 1.5 |
| `core/designsystem/.../component/CfoHeroCard.kt` | Secondary hero button filled with the card colour |
| `app/.../MainActivity.kt` | Scaffold pads top and sides; `AppContent` pads the bottom off-tab and provides the toggle via `LocalHeaderAction`; the floating toggle is gone |
| `app/.../lock/AppLockGate.kt` | Lock screen pads the bottom system inset |
| `app/.../navigation/CfoBottomBar.kt` | Bar fills the gesture area and has 8dp side margins |
| `core/designsystem/.../theme/Type.kt` | `labelSmall` / `labelMedium` tracking 0.1sp |
| `feature/accounts/src/main/res/values/strings.xml` | `accounts_row_supporting_no_institution` starts lower-case (it follows a comma) |
| `app/.../PrivacyBlurToggle.kt` | Eye / struck-eye glyphs |
| `feature/accounts/.../AccountsScreen.kt` | Whole tab scrolls; list is a `Column`; switch after label |
| `feature/accounts/.../AccountEditorScreen.kt` | Net-worth switch after its label |
| `feature/dashboard/.../ReportsSections.kt`, `StreamLoadSection.kt`, `ForecastSection.kt`, `HealthSection.kt` | Each section renders in a `CfoCard` |
| `feature/dashboard/src/main/res/values/strings.xml` | English "one" form says "steps" |
| `feature/advisor/.../DebtOverviewScreen.kt`, `SimulatorsScreen.kt` | "Nothing moved" footnote is muted body text |
| `app/src/test/.../ListRowLayoutTest.kt` | New: amount beside the text at 1.0×, under it at 2.0× |
| `feature/dashboard/src/test/.../HealthSectionTest.kt`, `ForecastSectionTest.kt`, `StreamLoadSectionTest.kt` | Run in a 400×1600dp window |
| `*/src/test/snapshots/images/*.png` (11 modules) | Re-recorded baselines |
| `app/src/test/.../HeaderActionTest.kt` | New: header slot, top-bar precedence, toggle label/state/callback, glyphs differ |
| `feature/dashboard/src/test/.../DashboardFlowLawsTest.kt` | New case: one step done reads "1 of 3 steps done" |
| `*/src/main/res/values*/strings.xml` | Separators replaced (35 keys × 4 locales); `lock_all_local` rewritten; "real" dropped from `emf_coach_building`; `advisor_history_row` uses a colon |
| Kotlin joins in accounts, advisor, categories, chat, market, transactions, vehicle | `", "` / `": "` / parentheses instead of `" · "` |
| `CfoHeroCard.kt`, `CfoStatTile.kt`, `AccountsScreen.kt` (HeroFigure), `LockScreen.kt`, `EmergencyFundHero.kt` | Labels in sentence case, untracked |
| `feature/emergencyfund/.../EmergencyFundHero.kt` | Target line hidden while the fund cannot be sized |
| `app/build.gradle.kts` | `HeaderActionTest`, `ListRowLayoutTest` excluded from release unit tests |
| `feature/emergencyfund/.../EmergencyFundScreen.kt` | Card drops the repeated status and target; amounts masked |
| `feature/budgets/.../BudgetsScreen.kt`, `feature/advisor/.../DebtOverviewScreen.kt` | Empty states unboxed |
| Tests in categories, chat, dashboard, advisor, tax, vehicle, transactions, designsystem | Expected text follows the new copy |
| `app/.../navigation/TopLevelTab.kt` | Four tabs; YOU removed |
| `app/.../YouButton.kt` | New: the round person button that opens Settings from Home |
| `app/.../navigation/CfoBottomBar.kt` (again) | Selected-only labels; 52dp round accent add button |
| `app/.../MainActivity.kt` (again) | `headerActionFor()` (You button on Home), `isSettingsArea()` keeps the FAB off Settings |
| `feature/settings/.../SettingsScreen.kt` | `CfoTopBar` with back; Done button and `settings_done` removed |
| `core/designsystem/.../component/CfoWorking.kt` | New: the shared fold, with `cfo_show_working` / `cfo_hide_working` in four locales |
| `feature/dashboard/...` StreamLoad, Forecast, Health, NextBestRupee, InsightFeed | Working folded |
| `feature/emergencyfund/.../EmergencyFundScreen.kt` (again) | Rules line inside the working |
| 23 strings × 4 locales | Shortened |
| `feature/dashboard/.../HealthLabels.kt` | New: band, pillar and lever names moved out of `HealthSection.kt` (detekt's 11-function limit after the Lever/Notes split) |
| Dashboard, emergency-fund tests | Open the fold before asserting the working |
| `core/designsystem/.../chart/CfoMeterBar.kt`, `CfoBandChart.kt` | New: meter bar + legend item; band chart with optional threshold |
| `core/designsystem/.../chart/CfoBandColors.kt`, `CfoBandSeries.kt` | New: the band chart's palette and its three daily series, one class per file (detekt LongParameterList, MatchingDeclarationName) |
| `feature/dashboard/.../ReportsCharts.kt` | New: every Reports chart and its palette; `bufferNearBand` |
| `feature/dashboard/src/test/.../ReportsChartsTest.kt` | New: the buffer rule at its edges |
| `core/designsystem/.../component/CfoFootnote.kt` | New: the P-07 closing line |
| `feature/transactions/.../TransactionRowTrailing.kt` | New: amount + ⋮ menu with Delete (moved from TransactionsScreen.kt) |
| `app/.../MainActivity.kt` (again) | FAB allow-list `showsFloatingAdd()` |
| `feature/advisor/.../SimulatorsScreen.kt`, `feature/goals/.../GoalsScreen.kt`, `feature/accounts/.../AccountEditorScreen.kt`, `feature/categories/.../CategoriesScreen.kt`, `feature/dashboard/.../OrderOfOperationsScreen.kt`, `core/designsystem/.../CfoTopBar.kt` | The flow-review fixes listed above |
| `docs/report/2026-12-03-laws-of-ux-flow-review.md` | New: the second Laws-of-UX review |
| `FLOW.md`, `DECISIONS.md` | Header-action path and bottom-inset ownership; two decision rows |
