# 2026-12-19 — Home design rules, fourth pass

Requirements: FR-HOME-001, FR-AI-002, FR-DASH-*, FOO-002, issue 5.3 / FR-PRIV-* (privacy blur), P-02, P-03.
Decision record: [ADR-0085 §Fourth pass](../adr/0085-the-home-screen-keeps-five-blocks-and-every-tab-holds-what-its-name-says.md);
the rules themselves: [`docs/design/rekhon-principles.md` §The Home screen](../design/rekhon-principles.md).

## 1. Decisions this session

- **The rules came from a full-height render, not from the committed baselines.** The Paparazzi
  baselines stop at the first 1000 px, and Home in the demo state is about 2.4 screens. A throwaway
  test rendered it in pages (a `Box` 5000 dp tall, top-aligned and offset); it was deleted after use.
  Ten findings, held against `rekhon-principles.md` and the screen-design skill, were grouped into
  seven rules, A–G. The owner chose "fresh UX review of Home" and then "all seven".
- **A — no hero without a figure; a meaning line under the figure.** The line reads the end of the
  same result's `inputWindow` (`"<start>..<end>"`, written by `SafeToSpendRepository`), so it adds no
  number and needs no engine change (P-03). A per-day figure was considered and rejected: dividing by
  days left is a computation, which belongs in the engine with a version bump. With no figure the
  hero is not drawn: it was an accent card with no answer, repeating the checklist's income row.
- **B — one filled button.** *Ask Rekhon* became a text button in the hero (the quick-actions sheet
  also opens the chat); *See all steps* became a text button.
- **C — every block has a heading.** `NeedsYouSection` draws *What needs attention* over the
  next-best-rupee card and the insights, and nothing when neither exists. The existing heading was
  reused rather than a new "Needs you" string, so no new translation was needed. The card's pending
  state is gone: a new profile saw "Working out…" indefinitely.
- **D — insight cards.** Severity is a word in `CfoStatusPill` (CRITICAL → *Urgent*, negative;
  WARNING → *Off track*, warning; INFO → *Good to know*, neutral). The finding is body text, never a
  red paragraph. *Later*/*Dismiss* moved into `CfoOverflowMenu`.
- **E — nothing said twice.** `budgetAlertsNotInFeed` drops a budget alert whose category id is the
  `subject` of a BUDGET_OVERSPENT insight (`RankedInsightEngine` puts the category id there).
- **F — cards, a bar, icon rows.** `BudgetTotals.fillFraction` is a drawing proportion, as
  `:feature:budgets`' `fillFraction` is; the bar is negative when over, warning while an alert is
  still shown, accent otherwise. Recent activity rows got category icons, which meant **moving
  `CategoryGlyph` from `:feature:transactions` to `:core:designsystem` as `CfoCategoryGlyph`**: two
  features now use it, and features may not depend on each other (ARC-001). The row has only the
  category id, so only `bySeedKey` can match; anything else gets the receipt glyph.
- **G — whole rupees in sentences.** `maskedWholeAmount` joins `maskedAmount` in `PrivacyBlur.kt`,
  with a pure `wholeOrMask` behind it for JVM tests; `CfoHeadlineAmountText` now uses it too, so the
  rounding-or-mask decision has one definition. Ledger rows and the working keep paise.
- **Translations.** Five new strings in Hindi, Kannada and Tamil were written without a native
  reviewer (as the earlier locale strings were); the ADR asks for a review. Two strings were
  removed in all four locales.
- **Test fixture ids made realistic.** `DashboardFixtures` used `category:groceries`; real ids are
  `<profile>:category:<key>`, and only the real shape matches a seed key. Now `p1:category:groceries`.

## 2. Flow changed this session

No runtime call path changed; `FLOW.md` is untouched. Rendering only:

`DashboardContent` → `SetupChecklist` → `MoneySummary` (only when `safeToSpend != null`)
→ `NeedsYouSection` → (`NextBestRupeeCard`, only when ranked) → `InsightFeed`
→ `BudgetStatusSection` (reads `budgetAlertsNotInFeed`) → `RecentActivitySection` → `DestinationButtons`.

## 3. Code changed this session

| Path | What it does now |
|---|---|
| `core/designsystem/.../component/CfoCategoryGlyph.kt` (moved from `feature/transactions/.../CategoryGlyph.kt`) | Category → icon, by seed key then name words; public, shared by two features |
| `core/designsystem/src/test/.../CfoCategoryGlyphTest.kt` (moved) | The same eight tests, renamed |
| `core/designsystem/.../component/PrivacyBlur.kt` | Adds `maskedWholeAmount` and the pure `wholeOrMask` |
| `core/designsystem/.../component/CfoAmountText.kt` | `CfoHeadlineAmountText` formats through `maskedWholeAmount` |
| `core/designsystem/src/test/.../PrivacyBlurTest.kt` | Half-even whole rupees; the whole form masks exactly as the paise form |
| `feature/transactions/.../AddTransactionCategoryPicker.kt` | Imports `CfoCategoryGlyph` |
| `feature/dashboard/.../SafeToSpendHero.kt` | No hero without a figure; meaning line; Ask Rekhon as a text button |
| `feature/dashboard/.../SafeToSpendMeaning.kt` (new) | `periodEnd(inputWindow)`: the window's last day, or `null` |
| `feature/dashboard/.../NeedsYouSection.kt` (new) | One heading over the next-best-rupee card and the insights |
| `feature/dashboard/.../NextBestRupeeCard.kt` | Nothing before a ranking; text-button "See all steps"; whole rupees |
| `feature/dashboard/.../InsightFeedSection.kt` | Severity pill, body-coloured finding, ⋮ menu; heading moved out; whole rupees |
| `feature/dashboard/.../DashboardScreen.kt` | Budget card with a bar and filtered alerts; recent-activity card with icons |
| `feature/dashboard/.../DashboardUiState.kt` | `budgetAlertsNotInFeed`; `BudgetTotals.fillFraction` and `isOver` |
| `feature/dashboard/src/main/res/values*/strings.xml` | +5 strings, −2 strings, four locales |
| `feature/dashboard/src/test/.../DashboardHomeRulesTest.kt` (new) | Rules A, B, C, E, F, G on the rendered screen and the getters |
| `feature/dashboard/src/test/.../SafeToSpendMeaningTest.kt` (new) | The window parser, including every shape that must give no line |
| `feature/dashboard/src/test/.../InsightFeedSectionTest.kt`, `OrderOfOperationsFlowTest.kt` | Whole rupees; verdicts through the ⋮; no pending card |
| `feature/dashboard/src/test/.../DashboardFixtures.kt` | Realistic category ids |
| `feature/dashboard/build.gradle.kts` | `DashboardHomeRulesTest` excluded from the release variant, like the other Compose tests |
| `feature/dashboard/src/test/snapshots/images/*Dashboard*`, `*dashboardFirstRun*` | Re-recorded: 9 baselines |
| `docs/adr/0085-…md`, `docs/design/rekhon-principles.md`, `DECISIONS.md` | The fourth pass, the Home rules, the index line |

## Verification

- Baseline before editing: `:feature:dashboard` 138, `:feature:transactions` 335,
  `:core:designsystem` 43 tests, all passing.
- After: 157 / 327 / 53. Transactions −8 and design system +8 are the moved glyph tests; the
  design system's other +2 are the blur tests; dashboard +19 are the new rules and meaning tests.
  Every failure along the way was an assertion of the old behaviour (paise in a sentence, the
  pending card, Later/Dismiss on the card face), updated to the new rule.
- `ktlintCheck`, `detekt`: clean after shortening three test lines.
- `./gradlew unitTests koverVerify`: the one failing task was `:feature:dashboard:testReleaseUnitTest`,
  because the new Robolectric Compose test needs the debug manifest's activity. It was added to the
  release-variant exclusion list in `feature/dashboard/build.gradle.kts`, beside the nine Compose
  tests already there; the dashboard's release, debug and `koverVerify` tasks then passed. Paparazzi
  verification (`verifyPaparazziDebug`, inside `unitTests`) passed against the re-recorded baselines.
- `./gradlew lintDebug`: passed; zero issues in `:feature:dashboard`, `:core:designsystem`,
  `:feature:transactions`.
- SonarQube (`sonarAnalysis`, 2026-12-20, before the commit): **0 open issues over 698 files /
  58,619 ncloc**, coverage 77.3%. The denominator matches the previous commit's 696 / 58,519 plus
  this work, and `NeedsYouSection.kt`, `SafeToSpendMeaning.kt`, `CfoCategoryGlyph.kt` and the new
  tests are in the index.
- Not done: `/run` and `/verify` on a device (no emulator in this environment).
