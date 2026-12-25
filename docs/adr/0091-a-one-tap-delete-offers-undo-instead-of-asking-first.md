<!--
  Why:  CLAUDE.md §5 — a new app-level call path and a decision about every delete in the app.
  What: ADR-0091 — accounts, goals, holdings, budgets and single transactions offer Undo.
  Result: a reader can see why there is no confirmation dialog, and what Undo promises.
  Changelog: 2026-12-24 — Created; point 7 (dismissals, receipt photos) added the same day.
-->

# ADR-0091 — A one-tap delete offers Undo instead of asking first

**Status:** Accepted · **Date:** 2026-12-24 · **Extends:** [ADR-0085](0085-the-home-screen-keeps-five-blocks-and-every-tab-holds-what-its-name-says.md) · **SRS:** FR-TXN-008, FR-ACC-001, FR-BUD-001 · **Rules:** P-01, P-07, DB-002, DB-003, DB-004, ARC-001, TIM-001

## Context

The screen review of 2026-12-24 deleted an account in the running app with one tap: no question, and
no way back. Goals, holdings, budgets and a transaction's own bin did the same. Every one of those
deletes was already a tombstone (DB-002), so the data was there. Only a bulk transaction delete
offered Undo.

## Decision

1. **Undo, not a dialog.** A confirmation on every delete teaches people to dismiss it. Undo costs
   nothing when the tap was meant, and one tap when it was not. The owner chose it.
2. **The offer lives above the navigation graph**, in the snackbar "Saved · Undo" uses. The screen
   announces to `RecentDeletes` only after the store accepted the delete.
3. **One `DeletedItemRepository.restore(kind, id)`**, not a `restore` on four interfaces. Its only
   caller is the snackbar.
4. **Undo restores what that delete removed, and nothing else.** A holding and its lots are stamped
   together, in one database transaction, and only lots with that stamp come back. A second tap on
   Delete no longer re-stamps the holding.
5. **A row's own bin uses the bulk delete's path**, so a transfer's two legs come back together.
6. **The newest delete takes over the offer.** It lasts for the long snackbar duration.
7. **The same for answers the app never asks about again.**
   - Dismissing a bank alert goes back to waiting for a decision.
   - Rejecting a proposed repeat deletes the row that recorded "no". This is a real delete, an
     exception to DB-002: every surviving row counts as an answer, so no row is the only way back.
   - A goal's cleared typed-in figure is offered back on its own screen, because the figure to restore
     exists nowhere else.
   - **A forgotten chat is deleted at once and offered back on its own screen.** The rows leave the
     database immediately, as the privacy promise says. The screen holds them in memory until the next
     question or until it closes, and Undo writes them back. No tombstone is kept.
   - **A receipt photo asks first.** Its encrypted file is destroyed at once (P-01), so there is
     nothing an Undo could restore.

## Consequences

- No schema change, and no figure is written: balances and net worth follow the live rows (DB-001).
- Restores filter on the active profile, so an undo cannot cross between demo and real data.
- **Known limit:** once the snackbar goes, there is no "recently deleted" list. Two quick deletes
  leave only the second undoable.
- Categories, vehicles and owned things keep the confirmation they already had.

## Alternatives rejected

- **A confirmation dialog:** see 1.
- **A "recently deleted" screen:** more than a mistaken tap needs. The tombstones make it possible later.
