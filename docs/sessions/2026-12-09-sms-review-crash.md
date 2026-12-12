# Session: "From SMS" crashed on open

**Date:** 2026-12-09 · **Branch:** dev · **Requirements:** FR-TXN-009, issue 3.9

## 1. Decisions this session

- **The SMS review screen is a `LazyColumn`, not a `verticalScroll` Column.** Root cause of the crash:
  `ReviewStage` composed one `DraftCard` (with two text fields) for *every* pending draft, eagerly.
  That was harmless at 49 drafts. The same day's parser-1.1 re-scan (`SmsInboxScan`) queued about
  1,750 Bank of Baroda drafts, and opening "From SMS" then composed all of them at once. Reproduced on
  the JVM: a 1,800-draft `SmsDraftsContent` ran the Robolectric test worker out of memory. On a
  phone the same cause shows up as an out-of-memory error, a frozen screen, or Compose's "Can't represent
  a height … in Constraints" once the column outgrows its maximum height. Lazy composition makes the
  queue's length irrelevant; drafts are keyed by id so an accepted draft leaving the list does not
  shift another card's typed edits. No DECISIONS.md row: no new dependency or approach, the
  `LazyColumn` is already in the Compose foundation artifact the module uses.
- **No visual change.** Inside a lazy item the screen's `spacedBy` no longer reaches between sibling
  composables, so `AccountPicker` and the error banner each got their own spaced `Column`. The
  three Paparazzi baselines (`SmsDraftsScreenshotTest`) pass unchanged; they failed (4–6% delta,
  label-to-chip gap) before that wrap and were *not* re-recorded.

## 2. Flow changed this session

None. The call path is unchanged (`SmsDraftsScreen → SmsDraftsViewModel → SmsRepository`); only the
layout of the composition changed.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `feature/transactions/src/main/kotlin/com/aicfo/feature/transactions/SmsDraftsScreen.kt` | `SmsDraftsContent` is a `LazyColumn`; `ReviewStage` became `LazyListScope.reviewStage` with `items(drafts, key = id)`; `AccountPicker` wraps its label and chips in a spaced `Column`. |
| `feature/transactions/src/test/kotlin/com/aicfo/feature/transactions/SmsDraftsFlowTest.kt` | `a year of drafts opens without crashing`: 1,800 drafts render; out-of-memory before the fix, green after. |

Checks run: `:feature:transactions` ktlintCheck, detekt, lintDebug, testDebugUnitTest (322/322,
including Paparazzi verification), `:app:assembleDebug`. Not run: SonarQube (pre-commit gate; nothing
committed), on-device check (no device attached).
