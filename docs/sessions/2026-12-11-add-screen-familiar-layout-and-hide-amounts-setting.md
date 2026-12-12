# 2026-12-11 — Add screen in the familiar-app layout; "Hide amounts" in Settings

Requirements: FR-TXN-002 (add ≤ 3 taps), FR-TXN-001, issue 5.3 / FR-PRIV-* (privacy blur), P-01, P-02.

## 1. Decisions this session

- **The add screen takes the layout common to Indian payment and expense apps.** The user asked for
  it to "feel similar to other apps". The order is now: type tabs (centred) → one large borderless
  amount → two small capture chips → category tiles → one details card (account, date, notes). Before,
  it was an outlined amount box with ₹ pinned to its far edge, two full-width capture buttons above it,
  and three separately bordered boxes.
- **The amount is tinted by direction** (negative role for an expense, positive for income, ink for a
  transfer). The tabs above still name the direction, so colour never carries meaning alone (P-02).
- **₹ is drawn by a `VisualTransformation` (`RupeePrefix`), not a `prefix` slot.** The slot pins the
  sign to the field's edge while the digits centre. Drawing it keeps "₹1250" one centred figure, and
  the sign can't be deleted or parsed. The first attempt sized the inner field with
  `IntrinsicSize.Min`, and that clipped the typed digits. The Paparazzi render caught it.
- **Category chips became a grid of round tiles**, initial-letter avatars because `Category` has no
  icon. The selected tile shows a tick, so the choice reads without colour. Tapping it again still
  clears it.
- **Account and destination pickers became chips** instead of one radio row per account. Hiding the
  picker with one account and always showing "From" for a transfer still behave as before.
- **The capture shortcuts stay above the fold** (ADR-0085, serial position), now as icon chips under
  the amount. They wrap at 200% font.
- **"Hide amounts" in Settings is a second door onto the existing blur flag, not a new setting.** It
  writes `SettingsStore.setPrivacyBlurEnabled` exactly as the header eye does, so the two can't
  disagree. It sits beside "Lock the app", since both keep figures from other eyes.
- **The switch card got its own file** (`HideAmountsSection.kt`). Adding it to `AppearanceSection.kt`
  tripped detekt's TooManyFunctions, and it's a separate card anyway.
- **Category tiles show a picture** (follow-up request: "add icons to category for easier entry").
  `Category` has no icon column, and a migration for a display choice wasn't worth it. So
  `CategoryGlyph` works out the icon:
  1. the seed key at the end of a seeded id (`<profile>:category:fuel`), which survives a rename;
  2. otherwise, words in the name. Stems of three letters or fewer must match the whole word, so
     "Business" isn't Transport and "Coffee" isn't Education.

  When nothing matches, the tile keeps the initial, because a wrong picture misleads. The glyphs
  live in `:core:designsystem` (`CfoCategoryIcons`), since only that module may import the icon
  library. When selected, the circle fills **and** gets a tick badge, so the choice reads in
  greyscale (P-02).

- **The device smoke tests now look for "Home"** (follow-up, 2026-12-12). `CfoSmokeTest` and
  `OfflineEndToEndTest` still waited for "Dashboard" and tapped "View transactions". The Rekhon
  redesign (`e75049c`) removed both, so the tests timed out before checking anything. They now wait
  for "Home" and open the ledger through Recent activity's "See all". Home has two "See all" links
  (budgets is the other), and in the merged semantics tree the header `Row` has no node of its own,
  so a sibling matcher can't tell them apart. Instead the header carries a test tag,
  `TAG_RECENT_ACTIVITY` in `:feature:dashboard`; `:app` copies the literal, as it already does for
  every string.
  The tests also wait for the link to exist before scrolling to it, because Home draws its title
  before the ledger loads. `pm clear` printing "Failed" between runs was harmless: Gradle uninstalls
  the app after each connected run, so every run is a clean install.
- **Open:** the recurring-proposal wait failed 1 run in 5 after reaching the Transactions screen.
  That is the step this test's history calls flaky, and it is not caused by the anchors. It is not
  investigated yet.

- **Portrait only** (user decision, 2026-12-12). `android:screenOrientation="portrait"` is set on
  `MainActivity`, which hosts every screen (single-activity navigation), with
  `tools:ignore="LockedOrientationActivity"`. The library activities in the merged manifest are not
  locked:
  - Glance's trampolines and `GoogleApiActivity` are translucent, and a fixed orientation on a
    translucent activity crashes on API 26.
  - `PreviewActivity` and the test host are debug-only.

  **Known limit:** with `targetSdk` 36, Android 16 ignores orientation locks on large screens
  (smallest width ≥ 600dp, such as tablets and unfolded foldables). Phones honour the lock. A
  temporary opt-out exists, but no decision has been made to use it.

## 2. Flow changed this session

```
Settings → HideAmountsSection switch → AppearanceEvent.HideAmountsChanged(enabled)
         → AppearanceActions → SettingsStore.setPrivacyBlurEnabled()     (same write as the header eye)
SettingsStore.observe() → AppearanceActions.onStored → appearance.hideAmounts → the switch
```

Added to `FLOW.md` §2.0. The add screen's call paths are unchanged: same events, same ViewModel.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `feature/transactions/.../AddTransactionPickers.kt` (new) | `AmountHero` + `RupeePrefix`, category tile grid, account/destination chips, `DetailRow` |
| `feature/transactions/.../AddTransactionScreen.kt` | Skeleton only: top bar, form order, centred type tabs, pinned Save |
| `feature/transactions/.../CaptureRoutes.kt` | Capture shortcuts as wrapping icon chips; folded details open from a card row |
| `feature/transactions/.../ScheduleField.kt` | The date row is a `DetailRow` inside the details card |
| `feature/transactions/src/test/.../RupeePrefixTest.kt` (new) | Displayed text and caret mapping, both directions and clamps |
| `feature/settings/.../HideAmountsSection.kt` (new) | The "Hide amounts" switch card |
| `feature/settings/.../AppearanceUiState.kt` / `AppearanceActions.kt` | `hideAmounts` state, `HideAmountsChanged` event, store read/write |
| `feature/settings/.../SettingsScreen.kt` | Places the card after "Lock the app" |
| `feature/settings/src/main/res/values{,-hi,-kn,-ta}/strings.xml` | Title and body for the switch |
| `feature/settings/src/test/...` | VM: starts off, shows stored, writes both ways. UI: state shown, row toggles |
| `core/designsystem/.../CfoCategoryIcons.kt` (new) | 18 category glyphs: 15 seeded categories plus recharge, gifts, personal care |
| `feature/transactions/.../CategoryGlyph.kt` (new) | Category → glyph, by seed key, then by name words, else none |
| `feature/transactions/.../AddTransactionCategoryPicker.kt` (new) | The category grid, tile, icon-or-initial mark and tick badge (moved out for detekt) |
| `feature/transactions/src/test/.../CategoryGlyphTest.kt` (new) | All 15 KB keys mapped, rename-proof, name matching, short-stem guard, fallbacks |
| `feature/dashboard/.../DashboardScreen.kt` | Recent activity header tagged `TAG_RECENT_ACTIVITY` (no visual change; snapshots verify) |
| `app/src/androidTest/.../CfoSmokeTest.kt`, `OfflineEndToEndTest.kt` | Wait for "Home"; open the ledger via the tagged "See all", waiting for it first |
| `app/src/main/AndroidManifest.xml` | `MainActivity` locked to portrait |
| `app/src/test/.../PortraitOnlyTest.kt` (new) | Asserts `MainActivity`'s merged-manifest orientation is PORTRAIT |
| Snapshots | Add-transaction (5) and Settings (4) re-recorded |

Checks run: `:feature:transactions` and `:feature:settings` `testDebugUnitTest` (447 tests, 0
failures), `verifyPaparazziDebug`, `ktlintCheck`, `detekt`, `lintDebug`, `:app:compileDebugKotlin`.
All passed. Not run: SonarQube (§8.1, which is a pre-commit step, and nothing was committed).

## Verification log (emulator `CfoTest`, Android 16, debug build) — 2026-12-12 IST

Screenshots are black because of FLAG_SECURE, so every observation below comes from
`uiautomator dump` (the accessibility tree).

| Time (UTC+5:30) | Step | Result |
|---|---|---|
| 08:58 | `adb install -r app-debug.apk`; launch `com.aicfo.personalcfo` | OK — MainActivity resumed, no FATAL/ANR |
| 09:20 | Add screen with an empty amount, and with "abc" typed | OK — Save `enabled=false`; tapping it does nothing; hint "Type an amount to save." |
| 09:22 | Type 250 → tap Fuel → tap Save | OK — 2 taps (FR-TXN-002 ≤ 3); Fuel tile `checked=true`; summary "₹250.00 spent on Fuel, today."; −₹250.00 dated 12 Dec in Recent activity |
| 09:26 | From Home: Income → 100 → Save | OK — "₹100.00 received, today."; back on Home; +₹100.00 listed; net worth ₹92,500 → ₹92,600 |
| 09:31 | Settings → Hide amounts switch on | OK — `checked=true`; Accounts shows ₹••••••• ("Amount hidden") |
| 09:33 | Header eye tapped off → reopen Settings | OK — figures unmasked, Settings switch `checked=false` (one shared flag) |
| 09:36 | Airplane mode on → 50 → Dining → Save | OK — "Saved ₹50"; −₹50.00 listed; airplane mode off afterwards |
| 11:05 | App in front; forced landscape (`accelerometer_rotation 0`, `user_rotation 1`) | OK — `requestedOrientation=SCREEN_ORIENTATION_PORTRAIT`; display stayed `ROTATION_0`, 1080×2340 |
| — | Amount tint (red/green) and category icons on device | SKIP — FLAG_SECURE blanks screencap; checked in the Paparazzi renders instead |
| 10:40 | Smoke tests re-anchored (see below); `:app:connectedDebugAndroidTest` ×5, each a clean install | OK ×4, FAIL ×1 — run 2 reached Transactions but timed out on "Looks like a repeat" (the recurring-proposal wait, downstream of the fixed anchors) |
| 09:45 | `./gradlew connectedDebugAndroidTest` | FAIL — pre-existing, not this change. `:app` CfoSmokeTest ×2 and OfflineEndToEndTest wait for the text "Dashboard", which was removed in `e75049c` (screen now "Home"). OnboardingFlowInstrumentedTest: `performScrollTo` fails on the onboarding form. Feature modules have no androidTest sources, so their empty runs crash ("Process crashed", 0 tests). `:core:database` 42/42 and `:data:repository` 7/7 passed. |
| 12:20 | `./gradlew ktlintCheck detekt sonarAnalysis` (pre-commit, §8.1) | OK after two fixes. First run: `:domain:engines:budget` and `card` RulebookDriftTest failed, because the uncommitted 2026-12-09 RULE-SMS-PARSE 1.1 edit raised `rules-kb.json` to 1.25.0 while every engine's `RULEBOOK_VERSION` still said 1.24.0; all fifteen were raised to 1.25.0 (no mirrored row changed). Second run: one open issue, android-lint DiscouragedApi on the portrait lock (Android 16 ignores it at sw ≥ 600dp); ignored in the manifest with that reason beside it. 696 files / 58,519 ncloc. |
