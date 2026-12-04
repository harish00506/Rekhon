# 2026-11-28 — a persona test run, and the launch race it found

The owner asked for the app to be tested with
[mobile-agent-testers](https://github.com/pierridotite/mobile-agent-testers). That tool runs AI
personas on GitHub Actions runners (a public repo of yours, your Claude token as a secret). The
owner chose to run it **locally** instead: its tester brief, five of its personas and its
screen/accessibility scripts, driven on the `CfoTest` emulator. Nothing left the machine (P-01).
Three phases: new-user explore (malik, anna), redesigned screens (olga), accessibility and i18n
(grace, ravi). The per-persona reports stayed in the session scratchpad. This file records the one
finding fixed this session and lists the rest so they are not lost.

## Decisions this session

- **Run the testers locally, not on GitHub Actions.** The hosted route needs a public repository and
  sends the build to third-party runners. The owner picked local. The cost: one phone at a time, and
  no iOS (irrelevant, the app is Android-only).
- **Screenshots via the emulator's host capture, not `adb screencap`.** `SecureWindow` sets
  `FLAG_SECURE` on every window (issue 11.2), so `screencap` returns black frames. The tool's
  `screen.py` was patched **in the scratch copy only** to call `adb emu screenrecord screenshot`.
  The app was not touched. Anyone running the hosted tool will hit the same black frames.
- **Fix the crash first, test-first** (the owner's choice out of the report's offers).
  - **Symptom:** `IllegalStateException: The encrypted database was opened while the app was locked
    (SEC-002)` from `CoreModule.provideDatabase`. Logged twice on the emulator (dropbox
    `data_app_crash`, 15:43:36 and 15:49:48). Reproduced on **1 of 10** `pm clear` + cold starts, and
    on 0 of 15 cold starts with existing data.
  - **Cause:** `AppLockViewModel` raced itself. `toUiState` mapped `!stored.enabled → UNLOCKED`
    without looking at the session flag. Meanwhile `init` called `sessionLock.unlock()` in a separate
    coroutine after its own read of the store. When the mapping won, `AppLockGate` composed the app,
    a ViewModel (`MainActivity.kt:335`) injected `CfoDatabase`, and the SEC-002 `check` threw.
  - **Fix:** the status now follows the session flag. Lock off with the session not yet open is
    `CHECKING`, which already means "draw nothing". The gate never runs ahead of `SessionLock`.
  - **Why not unlock synchronously, or reorder the coroutines?** Both still leave two sources of
    truth that have to happen in the right order. With one source (the session flag), order no
    longer matters.
  - **Why `CHECKING` cannot get stuck:** with the lock off the session only ever goes locked →
    unlocked. `relockIfIdleTooLong` returns early when `!stored.enabled`, and it is the only
    `sessionLock.lock()` caller. A store flipping enabled → disabled *while locked* has no UI path
    (Settings is behind the gate). If a future restore path adds one, `init`'s one-shot `first()`
    read would need to become a collector.
- **Not fixed: 14 release-variant test failures.** They come from the uncommitted 2026-11-25 redesign
  work, not this change. `CfoBottomBarTest` (`:app`) and `AppearanceSectionTest`
  (`:feature:settings`) are Compose tests that launch a `ComponentActivity`. That activity exists
  only in the debug manifest, and neither class is on the release exclusion list that
  `app/build.gradle.kts` keeps for exactly this case. Both pass in debug (6/6, 8/8). The fix is two
  `exclude` lines, left for the owner because it belongs to the redesign change.

### Other findings from the run (not fixed; full reports in the session scratchpad)

Major: system Back on any onboarding step exits the app and discards what was entered. Picking
हिन्दी in Settings recreates onto onboarding step 1 (the data is kept). `SystemLanguageMirror`
(`AppLanguage.kt`) overwrites Android's per-app language within a second. Seeded categories are
English in every language (`CategorySeed` stores English literals). Amounts clip at 200 % font
("+₹3,49,521.0("). Bottom-bar labels truncate at 1.3 and 2.0 font. The "Hide amounts" button draws a
magnifier and floats over amounts and switches. Skipping the account step makes Add transaction a
dead end. Reports opens a category editor. The Accounts list scrolls inside a short strip. Home below
the fold is unstyled text full of engine IDs.
Copy: `onboarding_consent_optional`, `onboarding_security_optional` and `sms_consent_off_body` still
say "this build has no settings screen", but Settings has both options.

## Flow changed this session

```
AppLockGate ─ uiState                                         app/lock/AppLockViewModel.kt
├─ stored == null                          → LOCKED
├─ sessionLock.isUnlocked                  → UNLOCKED   → content()
├─ !stored.enabled  (session not yet open) → CHECKING   ← was UNLOCKED: the launch race
└─ else                                    → LOCKED
```

Recorded in `FLOW.md` beside the existing "The lock is load-bearing" paragraph.

## Code changed this session

| Path | What it does now |
|------|------------------|
| `app/src/main/kotlin/com/aicfo/app/lock/AppLockViewModel.kt` | `toUiState` reports `UNLOCKED` only when the session is open; lock off plus session shut is `CHECKING`. Doc comment's changelog explains the race. |
| `app/src/test/kotlin/com/aicfo/app/lock/AppLockViewModelTest.kt` | New test `a disabled lock shows nothing until the session is actually open`, plus `FirstReadGatedStore`, a store whose first read waits, so the race happens every time. It failed against the old code (`expected CHECKING but was UNLOCKED`) and passes now. |
| `FLOW.md` | The gate's status rule, as an arrow chain. |

## Verification

- `AppLockViewModelTest`: red before the fix (1 of 22 failing, on the new test), green after (22/22).
- `./gradlew unitTests :app:ktlintCheck :app:detekt --continue`: 5,954 tests, 14 failing, all of
  them the pre-existing release-variant Compose failures described above. ktlint and detekt are
  clean.
- On the emulator: **0 of 20** `pm clear` + cold starts crashed (before: 1 of 10), no new dropbox
  records. Onboarding renders on a fresh install. A cold start with sample data reaches the
  dashboard.
- **Not run:** `./gradlew sonarAnalysis` (§8.1). Nothing is committed yet; it is due before the
  commit.
