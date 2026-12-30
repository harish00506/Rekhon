<!--
  Why:  CLAUDE.md §5 — FR-BUD-001 says budgets are monthly and does not say what the next month holds.
  What: ADR-0095 — a category budget continues into the next month until the user changes or removes it.
  Result: a reader can see why rows appear in `budget` that nobody typed.
  Changelog: 2026-12-29 — Created.
-->

# ADR-0095 — A budget lasts until it is changed

**Status:** Accepted · **Date:** 2026-12-29 · **Extends:** [ADR-0018](0018-split-aware-category-spend.md) · **SRS:** FR-BUD-001, FR-BUD-003, FR-BUD-004

## Context

A category budget is stored for one month, and only the current month is read. On the 1st every budget
the user had set was gone from the page, and its alerts stopped, with no message. No decision asked for that.

## Decision

1. **The first read of a new month copies each category's newest budget into it**: amount, carry-over
   choice, source and rule. It happens before the budgets page, Home, chat or the alert worker read.
2. **Months nobody opened are filled too**, so carry-over and the monthly review have a plan to compare with.
3. **A removed budget stays removed.** The newest row counts even when it is deleted.
4. **A budget that exists is never overwritten**: the insert ignores a row that is already there.
5. **Accepting a suggested amount keeps the carry-over choice.** It used to switch it off silently.

Found beside it: the edit box was filled with the budget *including* what was carried over, so opening
and saving ₹5,000 with ₹1,000 carried made it ₹6,000. It now shows what the user set. The progress bar added
the carry-over twice. `BudgetStatus` now refuses figures that do not add up, so a test cannot invent them.

## Consequences

- The monthly plan (needs, wants, savings) is read from the newest month **that has a plan**. It was read from the
  newest month with any budget, and this decision writes category budgets into every new month, so the plan and
  the savings in Safe to spend would have gone on the 1st. Found on 2026-12-30, a few hours after the first commit.
- A category with a budget is not suggested for, so suggestions no longer return every month. The monthly
  review still proposes a new amount when spending was far off.
- A backup from an earlier month brings its budgets forward when it is restored.
- Nothing was lost before this: December's rows are still stored and continue into January.
- An app left open across midnight still shows the old month until it is reopened, as before.

## Alternatives considered

**Read the newest row without copying it.** Rejected: alerts, undo and removal are keyed by a row of the
month, so each would need a second way to work for a budget that has none.

**Ask on the 1st whether to continue.** Rejected: one more question a month, and "no answer" would again
mean no budgets.
