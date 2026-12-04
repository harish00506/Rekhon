# 2026-11-25 — the Rekhon redesign, and a colour the user picks

The owner shared a 40-screen UXPilot design ("Rekhon") and asked for two things: the app updated to
it on every screen, and a feature to change the app's colour with a hex code. Four choices were put
to them and all four recommendations taken: restyle the 25 screens that exist (not the 15 with no
engine), adopt the five-tab bar, bundle Outfit + Inter, make only the accent customisable.

## Decisions this session

Full argument in [ADR-0083](../adr/0083-the-rekhon-redesign-five-tabs-bundled-type-and-an-accent-the-user-chooses.md).

- **The design was read as HTML, not screenshots.** The share page renders each screen into an
  iframe `srcdoc`; reading those gave the design's own tokens. The 40 files are kept in
  `docs/design/uxpilot-rekhon/` with a map to the app screens.
- **15 design screens were not built.** Reports, Watchlist, Search/Alerts, Camera scanner,
  Investment performance, Savings opportunity, Tax vehicles, About, and the biometric/self-destruct
  security rows have no engine, and several show invented figures. P-03.
- **The accent is made readable, never refused.** The design's own mint is 1.86:1 on white, so a
  contrast gate would refuse the default. `AccentPalette` keeps the chosen colour for large fills and
  derives a readable variant, an on-colour and a soft tint; a 4,913-colour sweep in both themes
  proves every pair ≥ 4.5:1.
- **The sweep found a real bug on its first run.** Ink `#0F172A` is not black, so for mid blues
  (`#0070FF`) neither ink (4.41:1) nor white reaches 4.5. `textOn` falls back to pure black.
- **FR-TXN-002 outranks the design's "+".** Tap opens Add transaction (one tap); long-press opens
  the design's quick-actions sheet, which is also a named TalkBack action.
- **Amounts are Inter, never Outfit** — Outfit has no ₹ glyph (checked in its cmap).
- **Fonts bundled, not downloaded** (P-01/P-04: a font request would be a network call on the lock
  screen's first frame).
- **Gain/loss/warning stay fixed** so a red accent cannot hide a loss (P-02).
- **Mint is stored as "no accent"**, so a future default reaches everyone who never chose.
- **Found and fixed along the way:** the stored light/dark preference was never applied —
  `MainActivity` called `CfoTheme {}` with the system default. `AppThemeViewModel` now applies it.
- **ADR numbering:** the 2026-11-22 session left "the next ADR number is 0083" for the module-boundary
  guard's ADR, which was not written. This redesign took 0083; the guard's ADR is now 0084.
- **Two justified detekt suppressions**, with the reason beside each, following the `CfoDatabase`
  precedent: `SettingsStore` (one setter per stored setting — the eleventh is the accent) and
  `CfoAmountText` (optional, defaulted Compose slots).

## Flow changed this session

See [`FLOW.md` §2.33](../../FLOW.md).

```
MainActivity → AppThemeViewModel.appearance (SettingsStore: theme + accent_hex)
             → CfoTheme(darkTheme, accent) → AccentPalette.derive → ColorScheme
SettingsScreen → AppearanceSection → AppearanceActions → SettingsStore.setTheme / setAccentHex
AppContent → TopLevelTab.of(destination) → CfoTabChrome → CfoBottomBar | QuickActionsSheet
           + tap → AddTransaction · long-press → sheet → AddTransaction | ReceiptReview | AccountEditor | Goals | Chat
```

## Code changed this session

| Path | What it does now |
|---|---|
| `core/designsystem/.../theme/accent/HexColor.kt`, `HexColorError.kt` | parses a typed hex code, or says why not |
| `core/designsystem/.../theme/accent/ContrastMath.kt` | WCAG luminance, ratio, colour mix |
| `core/designsystem/.../theme/accent/AccentPalette.kt`, `AccentRoles.kt` | any accent → fill / onFill / readable / soft; the six presets |
| `core/designsystem/.../theme/RekhonPalette.kt` | the design's neutrals as plain values |
| `core/designsystem/.../theme/Color.kt` | light/dark schemes as functions of the accent; ink = `secondary` |
| `core/designsystem/.../theme/Type.kt`, `res/font/*.ttf` | Outfit headings, Inter body and amounts; hero amount style |
| `core/designsystem/.../theme/CfoTheme.kt`, `CfoDimens.kt` | `accent` parameter, rounded shapes, new radii |
| `core/designsystem/.../component/Components.kt` | white bordered cards, ink buttons, icon-tile rows |
| `core/designsystem/.../component/CfoHeroCard.kt`, `CfoSectionHeader.kt`, `CfoAccentButtons.kt`, `CfoStatusPill.kt`, `CfoTone.kt`, `CfoProgressBar.kt`, `CfoIconTile.kt`, `CfoIcons.kt`, `CfoNavRow.kt` | the Rekhon component kit |
| `core/designsystem/.../component/CfoAmountText.kt` | optional style and colour (hero figures) |
| `core/datastore/.../cfo_settings.proto`, `Model.kt`, `SettingsStore.kt` | `accent_hex` (field 19), `setAccentHex` |
| `app/.../AppAppearance.kt`, `AppThemeViewModel.kt`, `MainActivity.kt` | the stored mode and accent theme the whole app, lock screen included |
| `app/.../navigation/TopLevelTab.kt`, `CfoBottomBar.kt`, `CfoTabChrome.kt`, `QuickActionsSheet.kt` | the five-tab bar and the quick-actions sheet |
| `app/.../lock/LockScreen.kt` | the design's lock header, centred |
| `feature/settings/.../AppearanceUiState.kt`, `AppearanceActions.kt`, `AppearanceSection.kt`, `AppearanceLabels.kt` | the Appearance card: mode, swatches, hex field, live sample, Apply/Reset |
| `feature/dashboard/...` | safe-to-spend hero with "Can I afford this?" / "Ask your CFO", section headers, destination icon rows |
| `feature/budgets/.../BudgetProgress.kt` | progress track per budget |
| `feature/goals/.../GoalProgress.kt` | progress track per goal |
| `feature/emergencyfund/.../EmergencyFundScreen.kt` | runway hero card |
| `feature/accounts/.../AccountIcons.kt`, `AccountRow.kt` | account-kind icon tiles |
| `feature/transactions/.../TransactionsScreen.kt` | icon tiles on ledger rows |
| `*/res/values{,-hi,-kn,-ta}/strings.xml` | every new string in all four languages |
| `docs/design/uxpilot-rekhon/` | the design's 40 screens and the screen map |
| `licenses/OFL-1.1-*.txt`, `NOTICE` | the font licences |

## Verification

- **Baseline before any change:** `./gradlew unitTests` exit 0 — 5,818 test results, 0 failures, 4 skipped.
- **Run and passing during the session (per module):** `:core:designsystem` all tests (incl. 22 new accent
  tests and `ColorContrastTest` on the new palette); `:core:datastore` tests; `SettingsViewModelTest` (33,
  8 new); `AppearanceSectionTest` (8); `CfoBottomBarTest` (6); `AppAppearanceTest` (4); `AddTransactionFabTest`.
- **ktlint + detekt:** clean for every touched module; the only findings left are four line lengths in
  `ml/llm/.../ModelTrialTest.kt`, an untracked file from before this session, not touched.
- **Screenshots:** every module re-recorded and looked at in contact sheets (light, dark, custom accents).
- **NOT verified:** the full `unitTests` run after the change was stopped by Claude Code for low system
  memory. It found one compile error before it stopped (`BudgetProgress.kt` import — fixed, not re-compiled).
  Also not run after the final edits: `lintDebug`, `:lint`, `verifyPaparazziDebug`, SonarQube, the
  `DashboardScreen.kt` → `SafeToSpendHero.kt` split, and an emulator run (`/run`, `/verify`).
- **Over the 500-line rule:** `TransactionsScreen.kt` (523 before, 527 now) and
  `SettingsViewModelTest.kt` (was over before; 736 now) — pre-existing, not split here.

## Second pass — every screen on the same principles

The owner asked that every other page follow the same design principles and way of presenting
content. The rules are now written down in [`docs/design/rekhon-principles.md`](../design/rekhon-principles.md)
(seven rules, one component each) and applied: all 23 screen titles are `CfoScreenHeader`; intros
under them are muted (`CfoScreenIntro`, new); section labels in budgets, goal detail and the
recurring/scheduled transaction lists are `CfoSectionHeader`; the advisor's verdict and a goal's
saved total lead as hero cards (the ghost-progress warning moved to its own card, because red on an
arbitrary accent has no contrast guarantee); Settings opens Privacy and Erase with icon rows
(`CfoIcons.Erase`, new). The opportunity screen keeps one card per holding — it has no single answer.
Verified: all 13 feature modules re-recorded (which runs each module's unit tests — all passed),
`:core:designsystem` tests, ktlint and detekt clean on every changed module.
