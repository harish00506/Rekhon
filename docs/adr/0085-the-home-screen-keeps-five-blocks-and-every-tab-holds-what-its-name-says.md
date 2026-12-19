<!--
  Why:  the laws-of-UX review (docs/report/2026-11-29-laws-of-ux-review.md) changes navigation —
        what each tab opens and where screens are reached from — which CLAUDE.md §5 says needs an ADR.
  What: ADR-0085 — the dashboard is cut to five blocks, the Reports tab shows reports, the Plan and
        Money tabs gain their planning and debt links, and capture/settings/onboarding are reordered.
  Result: a reader can see what moved where, which review finding each move answers, and what was
          deliberately not changed.
  Changelog: 2026-11-29 — Created.
             2026-12-19 — Fourth pass: seven Home rules from a full-height review.
-->

# ADR-0085 — The home screen keeps five blocks, and every tab holds what its name says

**Status:** Accepted · **Date:** 2026-11-29 · **Extends:** [ADR-0083](0083-the-rekhon-redesign-five-tabs-bundled-type-and-an-accent-the-user-chooses.md) · **SRS:** §24, FR-TXN-002, §5.10 · **Rules:** P-02, P-03, P-07 · **Issue:** — enhancement (laws-of-UX review)

## Context

The review scored the app against the 30 Laws of UX: 7 followed, 13 partly, 10 broken. The breaks
clustered in four places: a dashboard of 13 sections plus archive and Refresh; empty states with no
action; the Add-transaction screen putting its fastest paths last; and a "Reports" tab that opened
the category editor. The owner asked for all of it fixed.

## Decision

**Home (dashboard) — five blocks, in this order.**
1. A *Finish setting up* checklist (income, first budget, first spend) with "N of 3 done" and a
   progress bar, shown only while a step is open (`SetupProgress`, derived from the loaded state).
2. Safe to Spend as one figure — no "+" — with its working collapsed behind *How is this worked
   out?* (P-02 is kept: the lines and rule are one tap away). Empty → *Add this month's income*.
3. *Needs you*: the next-best-rupee card (renamed *Where should spare money go?*) and the insights.
4. *This month*: budget status and recent activity, each empty state with its button.
5. *Explore*: debts, taxes (only while `TaxMode` is on), goals, emergency fund.

**Moved.** Net worth → Money tab (already its hero). Cash flow, plan vs outcome, recurring load,
forecast and health → a new **Reports** screen (`ReportsScreen`, same `DashboardViewModel`, nothing
computed twice). The plain-data archive → *Export or import your data* under Settings, named so it
is not confused with the encrypted backup. Refresh → pull-to-refresh. Vehicles → Money tab;
simulators (renamed *Loan & debt calculator*), opportunity, goals, emergency fund, tax → a *More
planning* card on the Plan tab. Categories → reached from Reports, with a back arrow, rows that edit
on tap and Delete in a ⋮ menu.

**Reordered.** Add transaction: *Scan receipt* and *From bank SMS* as one row at the top, the
optional merchant and note folded behind one tap, one full-width Save pinned at the foot, the
separate Cancel removed (the close control cancels), and a "Saved ₹…" confirmation. The FR-TXN-002
three-tap path is unchanged — the amount still takes focus on entry. Settings: app lock, money,
consents, appearance, language, backup, restore, export, erase. Onboarding: a drawn progress bar,
a full-width Next, Skip as a text link, shorter welcome copy that keeps the full privacy promise.

**Small.** The hero's second button is outlined in the on-accent colour (it read as part of the
card). Simulators clear a result when an input changes. Accent hex code waits behind *Custom
colour…* unless the accent in use is already custom. A progress bar shows while the dashboard loads.

## Second pass (2026-12-03): the three deferred items

- **Headline figures in whole rupees.** `MoneyFormatter.formatWhole` rounds the magnitude half-even
  (CLAUDE.md §3) for display only; `CfoAmountText(wholeRupees = true)` uses it on the Safe-to-Spend,
  net-worth and debt-total heroes. The working under each hero keeps paise, so it still sums to the
  paisa (P-02). `MoneyWholeFormatTest` pins both tie directions and the `Long` extremes.
- **Saved · Undo.** The add screen announces a successful save to `RecentSaves` (`:data:repository`);
  `:app`'s `UndoSnackbar`, which outlives the screen, offers Undo and performs it with the ordinary
  soft `TransactionRepository.delete` (DB-002). A **transfer** is confirmed without Undo: its result
  carries the shared transfer id, not a row id `delete` accepts. No replay — a save nobody was
  listening for is not offered later.
- **SMS consent at the point of use, without removing the onboarding step.** FR-ONB-003 *requires* a
  separate, skippable consent step in onboarding, so it stays. What the review actually found was a
  dead end: the bank-SMS screen said consent was off and offered no way to change it (and claimed no
  settings screen existed, which was stale). It now has *Turn it on*, which opens the consents
  screen — still the one owner of consent wording — and never the system permission dialog directly.
- **`RepositoryModule` split by data domain** into five Hilt modules (ledger, planning, insight,
  advice, capture), each under 500 lines. The old note argued against splitting *by epoch*; a split
  *by domain* answers "where is X bound?" by what X is about.

## Third pass (2026-12-09): Home, from a full-height render

- **Hick's law — no empty state that repeats the checklist.** `budgetTotals == null` and an empty
  recent-activity list are exactly the conditions under which `SetupProgress` lists *Set your first
  budget* and *Record your first spend*. So "Set a budget" and "Add a transaction" under those
  sections were always a second button for a job the checklist row above already offered — the
  same duplicate the 2026-12-04 pass removed from the hero. Both sections now draw nothing until
  they have data; their four strings were removed in every locale.
- **Common region and proximity — each insight in a card.** Loose on the page, one insight's
  *Later · Dismiss* sat nearer the next insight's finding than its own.
- **Consistency — the budget card's rule folds, and it gains "See all".** It was the one card on
  Home printing `RULE-… v…` in the open; it now uses `CfoWorking` like the others (P-02: one tap
  away). "See all" opens the Plan tab, as Recent activity's opens the ledger.
- **Aesthetic-usability and Fitts — hero buttons stacked, full width.** Side by side, *Can I afford
  this?* wrapped to two lines next to a one-line *Ask Rekhon*, worse in Tamil and Hindi.

No navigation destination was added or removed; `DashboardActions` is unchanged.

## Fourth pass (2026-12-19): seven Home rules, from a full-height render

The owner asked for the Home design rules to be updated from a fresh review. A full-height render
of the demo state (about 2.4 screens) was held against `rekhon-principles.md` and the screen-design
skill. Ten findings, grouped into seven rules, now written as a Home section of
[`docs/design/rekhon-principles.md`](../design/rekhon-principles.md) and pinned by
`DashboardHomeRulesTest`, `InsightFeedSectionTest` and `SafeToSpendMeaningTest`.

- **A — the hero only with a figure, and with its meaning.** The bare "₹34,600" now has a line
  under it — *Yours to spend until 31 Aug, after bills, planned savings and your buffer* — built from
  the same result's `inputWindow` (`SafeToSpendMeaning.periodEnd`); no engine change, no new number
  (P-03). With no figure, no accent card is drawn: its "add this month's income" repeated the
  checklist row above it, the duplicate the third pass removed elsewhere.
- **B — one filled button on the page.** *Can I afford this?* stays filled; *Ask Rekhon* is a text
  button (it is also on the quick-actions sheet); *See all steps* is a text button.
- **C — every block has a heading.** The next-best-rupee card had none and read as part of the hero.
  `NeedsYouSection` puts it and the insights under one *What needs attention*. The card's pending
  state ("Working out where your next rupee should go…", shown to a new profile indefinitely, with
  *See all steps* into an empty ranking) is gone: no ranking, no card. *Nothing to do* keeps its own
  state, so "nothing shown" still never means "nothing to do".
- **D — an insight card is a pill, a finding, an action, its working and a ⋮.** A CRITICAL finding
  was a red paragraph whose meaning was only its colour; severity is now a word in `CfoStatusPill`
  (*Urgent*, *Off track*, *Good to know*). *Later* and *Dismiss* moved into `CfoOverflowMenu`: three
  cards had shown nine controls.
- **E — nothing said twice.** "Dining is over its budget" was an insight and, lower down, "1 category
  needs attention". `DashboardUiState.budgetAlertsNotInFeed` drops an alert whose category is the
  subject of a BUDGET_OVERSPENT insight.
- **F — "This month" is cards, a bar and icon rows.** The budget total is a `CfoCard` with a
  `CfoProgressBar` (`BudgetTotals.fillFraction`, a drawing proportion as `:feature:budgets` uses);
  recent activity rows sit in a card with their category's icon. To share the icons, `CategoryGlyph`
  moved from `:feature:transactions` to `:core:designsystem` as `CfoCategoryGlyph` (two features →
  shared). A row whose category is not seeded gets the receipt glyph, not a guess.
- **G — amounts inside a sentence are whole rupees.** The second pass put headlines in whole
  rupees; every sentence under them was still in paise. `maskedWholeAmount` (half-even, blur-aware,
  now also behind `CfoHeadlineAmountText`) is used in the insight, next-best-rupee and budget
  sentences. Ledger rows and the working keep the paise. The trade-off: an insight's exact paise are
  no longer on Home; they are on the screen the insight is about.

Unchanged: the five blocks and their order, `DashboardActions`, every navigation destination, every
engine and repository. Two strings left (`dashboard_safe_to_spend_pending`, `dashboard_foo_pending`);
five arrived (`dashboard_sts_meaning`, three severity words, `dashboard_insights_more`), in all four
locales. The Hindi, Kannada and Tamil wording was written without a native reviewer, as the earlier
locale strings were, and should be read by one.

## Still not changed, and why

- **No engine, repository or schema change** beyond the `RecentSaves` channel, which stores nothing.
- **No device run in this environment** — no emulator or `adb` is available; `/run` and `/verify`
  remain to be done on a device. This holds for the fourth pass too.

## Consequences

- Screenshot baselines change for dashboard, accounts, budgets, categories, settings, transactions,
  onboarding, advisor and the design system; they are re-recorded with this change.
- `DashboardActions` lost accounts, settings, simulators, vehicles and opportunity, and gained
  add-transaction, debts and tax. `AccountsActions`, `SettingsActions` and `BudgetsScreen` gained
  defaulted parameters, so their other callers are unchanged.
