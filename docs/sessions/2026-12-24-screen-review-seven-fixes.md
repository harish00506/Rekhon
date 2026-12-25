# 2026-12-24 — Screen review: seven fixes, and Undo on every one-tap delete (ADR-0091)

## 1. Decisions this session

The owner asked for a review of every screen, then approved its seven "fix first" items.

- **A one-tap delete offers Undo, not a dialog.** Full reasoning:
  [ADR-0091](../adr/0091-a-one-tap-delete-offers-undo-instead-of-asking-first.md).
- **Bottom-bar icons carry the tab's name.** Only the selected tab shows its label. The others draw it
  at zero alpha, which Android leaves out of the accessibility tree, so three tabs were unnamed.
- **Stat tiles stack when a figure would not fit**, not from a font scale. A crore-sized amount is too
  wide for half a phone at normal size too.
- **The Reports card is "This month's plan".** Its figures are the plan, and it sat beside "This
  month, actually".
- **The investing card leads with the household, then the price.** "A strong day to deploy" above "No
  deployment is suggested" was two answers. A closed gate now comes first, with its reason.
- **Only "Comfortable" takes the accent card.** "A stretch" and "Not now" take ink and a toned badge
  (`docs/design/rekhon-principles.md`, rule 2).
- **The holdings disclaimer no longer offers a tap that did nothing.**
- No dependency added.

The owner then approved a second list: seven problems a read-only search found, and the screens that
felt "text heavy".

- **A purchase removed in the holding editor is deleted on Save.** Nothing ever called `deleteLot`, so
  the purchase came back and kept counting in the holding's value and return.
- **A saved holding can be edited at all.** The live check found that no control sent `EditHolding`, so
  a price could never be updated nor a purchase corrected. The row's ⋮ menu now has Edit.
- **Dismissals can be undone; a receipt photo asks first** (ADR-0091, point 7).
- **Home says when the month is past its plan.** The engine stops at ₹0 and names a shortfall; the
  hero showed only the ₹0, over "Yours to spend", on the accent card.
- **A refused insight dismissal shows the error banner** instead of nothing.
- **Answer first, one reason, the rest on tap.** The investing card has one headline and a score bar.
  "Can I afford this?" folds the checks that passed. Transactions shows one line for its proposals.
  Every rule code sits under "How is this worked out?".
- **The fold's link is as tall as its text.** As a button it reserved 48dp, so a folded rule took more
  room than the rule. It keeps a 48dp touch target, which a test asserts. A goal card has one link, to
  its own page, and `RULE-HORIZON` is in plain view there. A one-row card can drop its vertical inset.
- **Two things stay visible on purpose.** §30 requires a verdict's hit rate beside it, and §11.1
  requires the "not SEBI-registered advice" wording in the footer. The footer lost its last sentence only.

The owner then approved a third list, from a review against the UX laws and for AI-sounding wording.

- **A debt is typed as what is owed.** The editor, reconcile and onboarding ask "How much do you owe?"
  and `AccountType.signed` stores it negative. A plain "5000" on a card used to count as money owned.
  A typed minus still means the card was overpaid.
- **The goal card gives one reason.** "Behind" and "Fully covered by this plan" could both be true and
  sat together. `goalReason` holds both facts in one sentence; the date, the plan and the ways to
  close a gap moved to the goal's page.
- **The advisor's line under the verdict names the check that decided it**, a failure before a warning.
- **The lock screen says "Everything stays on this phone" only when it is true.** It reads the consents.
- **Clearing the chat can be undone** (ADR-0091, point 7).
- **A consent that does nothing yet is not offered**, unless it is already granted. What a withdrawal
  stops is shown only once there is something to withdraw.
- **The erase button is red, and only that one.** Typed dates became pickers. An overspent budget says
  how much it is over.
- **Found by running the app:** with nothing spare, the goal pages said "covers ₹0.00 of this", "Aim at
  ₹0.00 instead" and "Three ways" over two. All three are fixed and tested.
- **Already done:** the loan calculator selects the first loan by itself.

**Found on the way:** `deleteHolding` wrote its lots and its holding outside a transaction, and a second
tap re-stamped only the holding. Both would have made Undo lose the lots. Both are fixed.

**Known:** the hi/kn/ta strings are AI-written and need a native reader.

## 2. Flow changed this session

```
Accounts | Goals | Holdings | Budgets ViewModel.delete ─ Ok ─→ RecentDeletes.announce
UndoSnackbar → DeleteUndoEffect → UndoDeleteViewModel.undo → DeletedItemRepository.restore → TombstoneDao
TransactionsViewModel.delete(row) → deleteAll([id]) → UndoBatch → restoreAll
SmsDraftsViewModel.dismiss | RecurringEvent.Dismiss ─ Ok ─→ RecentDeletes.announce → reopenSmsDraft | forgetDismissedRule
GoalDetail ClearGhostProgress → clearedSaved → RestoreGhostProgress → GoalRepository.save
HoldingRow ⋮ Edit → EditHolding → openEditor
ChatEvent.Clear → ChatRepository.clear → ForgottenChat → UndoClear → restore
AppLockViewModel ← ConsentStore · GoalDetailViewModel ← GoalWaterfallRepository
Spare money plan, tax step → regime comparison
Holdings RemoveLot → removedLotIds ─ Save ─→ deleteLot
```

`FLOW.md`, "Deleted · Undo", is updated.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `core/database/…/dao/TombstoneDao.kt` (new), `CfoDatabase.kt`, `Daos.kt` | One restore per kind; a holding is not deleted twice |
| `data/repository/…/DeletedItemRepository.kt`, `DeletedItemKind.kt`, `RecentDeletes.kt`, `LatestOnlyFlow.kt` (new) | The undo store, its kinds, the hand-off, the flow both hand-offs share |
| `data/repository/…/InvestmentRepository.kt`, `RecentSaves.kt`, `RepositoryFactory.kt` | One transaction per holding delete; wiring |
| `app/…/undo/UndoDeleteViewModel.kt` (new), `UndoSnackbar.kt`, `di/CaptureRepositoryModule.kt` | The snackbar's delete half |
| `app/…/navigation/CfoBottomBar.kt` | Tab names for a screen reader |
| `feature/{accounts,goals,budgets,transactions}/…ViewModel.kt` | Offer Undo after a delete |
| `core/designsystem/…/CfoStatTile.kt`, `CfoToneBadge.kt` (new), `CfoIcons.kt` | Stacking tiles; the badge |
| `feature/advisor/…/AdvisorVerdictCard.kt`, `VerdictLook.kt` (new) | The look per verdict |
| `feature/market/…/OpportunityScreen.kt`, `OpportunityAdvice.kt` (new) | The hold leads |
| `feature/accounts/…/HoldingsScreen.kt` | Edit in the row menu |
| `feature/accounts/…/HoldingsViewModel.kt`, `HoldingsUiState.kt` | Removed purchases are deleted on Save |
| `feature/transactions/…/ReceiptDeleteDialog.kt` (new), `TransactionSourceUi.kt` | Asks before a photo is erased |
| `feature/transactions/…/TransactionsRecurringUi.kt`, `TransactionNatureUi.kt`, `AddTransactionSuggestionUi.kt` | One line of proposals; rule codes folded |
| `feature/goals/…/GoalDetail*.kt`, `GoalsScreen.kt`, `GoalWaterfallCard.kt` | A cleared figure can come back; rule codes folded |
| `feature/dashboard/…/SafeToSpendHero.kt`, `DashboardViewModel.kt`, `OrderOfOperationsScreen.kt` | The shortfall; insight failures; folded rules |
| `feature/market/…/OpportunityWorking.kt` (new) | The signals, one tap away |
| `feature/{advisor,budgets,chat,onboarding,tax,vehicle}`, `AllocationScreen.kt` | Rule codes folded; passed checks folded |
| `core/designsystem/…/CfoWorking.kt`, `Components.kt` | An optional label and a compact link for the fold; `CfoCard(contentPadding)` |
| `strings.xml` in app, accounts, dashboard, market (en, hi, kn, ta) | The wording above |

| `core/model/…/Account.kt`; accounts editor, `OpeningBalance.kt` (new), `ReconcilePanel.kt`; onboarding | Amounts owed |
| `feature/goals/…/GoalPlanLines.kt` (new), `GoalsScreen.kt`, `GoalDetail*.kt`, `GoalWaterfallCard.kt` | One reason on the card; the plan on the page |
| `feature/advisor/…/VerdictReason.kt` (new) | The check that decided the verdict |
| `feature/budgets/…/BudgetFigures.kt` (new) | A budget's figures, split out at the function limit |
| `data/repository/…/ChatRepository.kt`, `feature/chat` | Clear and Undo |
| `app/…/lock`, `core/datastore/…/ConsentFeature.kt`, `feature/settings` | The local-only line; which consents show |
| `core/designsystem/…/CfoAccentButtons.kt`, `CfoDateField.kt`, `CfoPinPad.kt`, `CfoSegmentedTabs.kt` | Danger and hero buttons; clearable dates; disabled keys; centred tabs |

Tests added: `DeletedItemRepositoryTest`, `RecentDeletesTest`, `DeleteUndoTest`, `StatRowLayoutTest`,
`VerdictLookTest`, `TransactionsRowDeleteTest`, `DismissUndoTest`, `ReceiptDeleteFlowTest`; others extended. The affected screenshots are re-recorded.
