# 2026-12-30 — Budgets continue into the new month

The first fix from the whole-app review. [ADR-0095](../adr/0095-a-budget-lasts-until-it-is-changed.md).

## 1. Decisions this session

- **A budget lasts until the user changes or removes it.** It used to disappear on the 1st, with its alerts.
- **The rows are copied, not read from the old month**, because alerts, undo and removal are keyed by month.
- **The edit box shows what the user set, without the carry-over.** Saving it unchanged made the budget grow.

## 2. Stack

No new dependency, no database change. Two queries were added to `BudgetDao`.

## 3. How it works now

`BudgetContinuation` runs before the budgets, suggestions and review are read, and does nothing when this
month already has its rows. `FLOW.md` §2 shows where.

Two older tests read a suggestion for a category that had a budget last month. That category now has a budget
this month, so one reads the review card and the other removes the inherited budget first. What they check
is the same.

Checked on the emulator in airplane mode with the clock moved on: a 5,400 budget set in December was there on
1 January and 1 February, saving it unchanged kept 5,400, and once removed it stayed removed on 1 March.

**Corrected the same day.** The carried-over rows hid the monthly plan: `observeLatestPeriod` took the newest month
with any budget. It now reads plan rows only. The emulator check above looked at the budgets page and not at Home,
where the planned savings had left the sum.
