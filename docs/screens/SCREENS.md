<!--
  Why:  a reader who has not run the app — a reviewer, a new contributor, anyone being shown what
        this thing does — needs to see the screens, and there is no emulator in this project
        (ADR-0066). Until now the only pictures of the app lived in a PDF built from device
        screenshots that are not committed and go stale the moment a screen changes.
  What: every screen in the app, with a committed render, what it is for, and the requirement and
        engine ids behind it.
  Result: one page that shows the whole app and cannot silently go stale — every picture here is a
        Paparazzi baseline that `verifyPaparazziDebug` checks on every `./gradlew unitTests`.
  Changelog: 2026-10-17 — Created for ADR-0082 (screenshot coverage for every screen).
-->

# The screens of AI Personal CFO

**29 screens and the component gallery — 180 committed renders.** Every picture below is a
Paparazzi baseline rendered from the real composable and the real engines, and **the build fails if
the screen stops matching it**
(`verifyPaparazziDebug`, part of `./gradlew unitTests`). That is the point of this document: it is
not a gallery somebody remembered to refresh, it is the test suite's own output.

| | |
|---|---|
| **How the pictures are made** | Paparazzi renders Compose on the JVM — no emulator, no device (ADR-0066) |
| **Device** | Pixel 5, `android:Theme.Material.Light.NoActionBar` pinned so an SDK bump cannot move the pixels |
| **Configurations** | Every screen in **light**, **dark** and **200% font**; the dashboard also in Hindi, Kannada and Tamil |
| **Data** | Test fixtures, computed by the real engines wherever a figure appears (P-03 — nothing here is a hand-typed number pretending to be an engine's answer) |
| **Where they live** | `**/src/test/snapshots/images/*.png`, beside the test that records them |
| **How to refresh one** | `./gradlew :feature:<module>:recordPaparazziDebug` — then **look at the images** before committing (`docs/testing/screenshot-tests.md`) |

**What a render is not.** It is one viewport of a Pixel 5, so a screen that scrolls is shown from
the top and the rest is reached in the app, not here. It is also fixture data — the amounts are
realistic, not real, and no screenshot in this repository was taken from anybody's actual finances.

---

## Contents

- **Getting in** — [1 Onboarding](#1--onboarding) · [2 App lock](#2--app-lock)
- **Home** — [3 Dashboard](#3--dashboard) · [4 Order of operations](#4--order-of-operations) · [28 Quick actions](#28--quick-actions)
- **Money in and out** — [5 Add transaction](#5--add-transaction) · [6 Transactions](#6--transactions) · [7 Receipt review](#7--receipt-review) · [8 Bank-alert drafts](#8--bank-alert-drafts) · [9 Categories](#9--categories)
- **What you own and owe** — [10 Accounts](#10--accounts) · [11 Account editor](#11--account-editor) · [12 Holdings](#12--holdings) · [13 Allocation](#13--allocation)
- **Plans** — [14 Budgets](#14--budgets) · [15 Goals](#15--goals) · [16 Goal detail](#16--goal-detail) · [17 Emergency fund](#17--emergency-fund)
- **Decisions** — [18 Purchase advisor](#18--purchase-advisor) · [19 Simulators](#19--simulators) · [20 Opportunity](#20--opportunity) · [21 Vehicles](#21--vehicles) · [22 Assistant](#22--assistant)
- **Privacy and control** — [23 Settings](#23--settings) · [24 Consents](#24--consents) · [25 Erase everything](#25--erase-everything) · [29 Export or import](#29--export-or-import-your-data)
- **Appendix** — [26 Design system gallery](#26--design-system-gallery) · [Coverage table](#coverage) · [Keeping this current](#keeping-this-current)

---

## 1 · Onboarding

`:feature:onboarding` — issue 2.1; FR-ONB-001/002/003

![Onboarding, the welcome step](../../feature/onboarding/src/test/snapshots/images/com.aicfo.feature.onboarding_OnboardingScreenshotTest_welcome_light.png)

The first thing a new user sees, and the only chance to capture the profile time zone before any
date in the app is computed (TIM-001). Four steps, scrollable so they survive a 200% font setting.
The welcome step is the privacy pledge: the app states what it does **not** do before it asks for
anything.

![Onboarding, quick setup](../../feature/onboarding/src/test/snapshots/images/com.aicfo.feature.onboarding_OnboardingScreenshotTest_quickSetup_light.png)

Quick setup (FR-ONB-002) takes three figures — income, rent or EMI, typical savings — and the
`quicksetup` engine turns them into budget envelopes and an emergency-fund target, so the app has
something to say on day one rather than waiting a month for history.

*Also recorded:* [welcome dark](../../feature/onboarding/src/test/snapshots/images/com.aicfo.feature.onboarding_OnboardingScreenshotTest_welcome_dark.png) · [welcome 200%](../../feature/onboarding/src/test/snapshots/images/com.aicfo.feature.onboarding_OnboardingScreenshotTest_welcome_largeFont.png) · [quick setup 200%](../../feature/onboarding/src/test/snapshots/images/com.aicfo.feature.onboarding_OnboardingScreenshotTest_quickSetup_largeFont.png)

---

## 2 · App lock

`:app` — issue 2.2; SEC-002, §23.1

![The app lock](../../app/src/test/snapshots/images/com.aicfo.app.lock_LockScreenshotTest_locked_light.png)

The one screen whose job is to show **nothing**: no balance, no name, no figure of any kind,
because the threat §23.1 names is someone else holding the phone. Biometric unlock (class 3) with
a PIN fallback; repeated failures lock the gate for a cooling-off period and the screen says when
it will open again rather than silently rejecting a correct PIN.

*Also recorded:* [dark](../../app/src/test/snapshots/images/com.aicfo.app.lock_LockScreenshotTest_locked_dark.png) · [200%](../../app/src/test/snapshots/images/com.aicfo.app.lock_LockScreenshotTest_locked_largeFont.png) · [locked out](../../app/src/test/snapshots/images/com.aicfo.app.lock_LockScreenshotTest_lockedOut_light.png)

---

## 3 · Dashboard

`:feature:dashboard` — issues 5.1–5.3, 9.1–9.5; §5.2, §14, AI-STS, AI-FHS, AI-FCT

![The dashboard](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_DashboardScreenshotTest_loaded_light.png)

The home screen and the reference for every screen after it. Safe-to-Spend with its breakdown
(§5.2), net worth, the 90-day forecast with its crunch days (AI-FCT), the financial-health score
and its five pillars (AI-FHS), the stream load, the ranked insight feed (AI-ORCH) and the
next-best-rupee card (§36). Every figure arrives from an engine with its provenance; the screen
computes nothing (P-03).

![The dashboard with amounts blurred](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_DashboardScreenshotTest_blurred_light.png)

Privacy blur (issue 5.3): one tap hides every amount on the screen without logging the user out —
for reading the app on a train. The Compose test proves no amount is on screen; this render is how
anyone sees what that looks like.

*Also recorded:* [dark](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_DashboardScreenshotTest_loaded_dark.png) · [200%](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_DashboardScreenshotTest_loaded_largeFont.png) · [empty](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_DashboardScreenshotTest_empty_light.png) · [हिन्दी](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_DashboardScreenshotTest_loaded_hindi.png) · [ಕನ್ನಡ](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_DashboardScreenshotTest_loaded_kannada.png) · [தமிழ்](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_DashboardScreenshotTest_loaded_tamil.png)

---

## 4 · Order of operations

`:feature:dashboard` — issue 7.5; §36, FOO-002

![The full order of operations](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_OrderOfOperationsScreenshotTest_cardDebt_light.png)

The dashboard card names one action; this screen shows **all eight stages** — which are done,
which is next, which are blocked and by what. Each stage carries the reason it is where it is and
the rule id that put it there (P-02). The household here has a thin buffer and a 36% card, so the
buffer comes first and the goal is held behind the emergency-fund gate.

*Also recorded:* [dark](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_OrderOfOperationsScreenshotTest_cardDebt_dark.png) · [200%](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_OrderOfOperationsScreenshotTest_cardDebt_largeFont.png) · [past every gate, with a grey-zone choice](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_OrderOfOperationsScreenshotTest_idleHousehold_light.png)

---

## 5 · Add transaction

`:feature:transactions` — issue 3.1; FR-TXN-001, FR-TXN-002

![Add a transaction](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_AddTransactionScreenshotTest_empty_light.png)

FR-TXN-002 is a MUST with a number in it: one tap to reach, **three taps or fewer** to complete a
common expense. The layout is arranged around that budget — the amount field takes focus so the
keypad is already up, the account is preselected and its picker hidden when there is only one, and
the category row disappears when the profile has none. Type the amount, tap Save.

![Add a transaction, filled in](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_AddTransactionScreenshotTest_filled_light.png)

Filled in: the classifier's category suggestion with its confidence (§8.1), split lines, transfer
support, scheduling, and the receipt and bank-alert routes out to their own screens.

*Also recorded:* [dark](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_AddTransactionScreenshotTest_empty_dark.png) · [200%](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_AddTransactionScreenshotTest_empty_largeFont.png) · [filled, 200%](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_AddTransactionScreenshotTest_filled_largeFont.png)

---

## 6 · Transactions

`:feature:transactions` — issues 3.1, 3.6; FR-TXN-007

![The transaction ledger](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_TransactionsScreenshotTest_loaded_light.png)

The ledger, grouped by the day a transaction was booked on, each day carrying its **net** total
read from the database rather than folded from the rows on screen — a page boundary can fall inside
a day. Rows arrive as `PagingData`, so the list stays cheap as history grows. Search, filters, bulk
selection and undo sit above and around it. A row carries its category's icon and name; money out is
plain text with a minus, because red is kept for problems. A transfer collapses into one row and moves no day
total.

*Also recorded:* [dark](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_TransactionsScreenshotTest_loaded_dark.png) · [200%](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_TransactionsScreenshotTest_loaded_largeFont.png) · [empty](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_TransactionsScreenshotTest_empty_light.png)

---

## 7 · Receipt review

`:feature:transactions` — issue 3.8; FR-OCR-001…006

![Reviewing a scanned receipt](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_ReceiptReviewScreenshotTest_review_light.png)

The screen captures its own photo, runs ML Kit on device, and then **asks**. Total, date and
merchant come back as editable fields with the GST the scan read beneath them (FR-OCR-003), and a
field the scanner was unsure of is flagged in red — *check this, we weren't sure* — so the eye goes
there first. Nothing is saved until the user confirms it.

![A receipt that looks like one already in the ledger](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_ReceiptReviewScreenshotTest_duplicate_light.png)

FR-OCR-006: when the scan matches a transaction already recorded, the match is shown and the user
decides whether to merge or save anyway — the only thing between a scanned receipt and a double
entry.

*Also recorded:* [dark](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_ReceiptReviewScreenshotTest_review_dark.png) · [200%](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_ReceiptReviewScreenshotTest_review_largeFont.png)

---

## 8 · Bank-alert drafts

`:feature:transactions` — issue 3.9; §18, §23

![Drafts read from bank alerts](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_SmsDraftsScreenshotTest_drafts_light.png)

The app can read bank SMS alerts and propose transactions from them — **opt-in, on device, and
never automatic** (P-01, P-07). Each draft shows the sender, the amount, the counterparty and the
account tail; a draft the parser was unsure of is marked as such rather than accepted at the same
weight as a confident one. Nothing becomes a transaction until the user accepts it.

![Before consent is given](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_SmsDraftsScreenshotTest_notConsented_light.png)

The state every install starts in, and the one most users stay in: the offer explained, the
permission not yet asked for. This screen is the only place in the app that requests `READ_SMS`.

*Also recorded:* [dark](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_SmsDraftsScreenshotTest_drafts_dark.png) · [200%](../../feature/transactions/src/test/snapshots/images/com.aicfo.feature.transactions_SmsDraftsScreenshotTest_drafts_largeFont.png)

---

## 9 · Categories

`:feature:categories` — issue 4.1; FR-SET-001

![The category taxonomy](../../feature/categories/src/test/snapshots/images/com.aicfo.feature.categories_CategoriesScreenshotTest_loaded_light.png)

The taxonomy, two levels deep, each category carrying its **nature** — Need, Want, Invest, Asset or
Liability (§8.3). The nature is what lets the app say where a rupee went rather than only what it
was spent on, so it is on every row rather than hidden in an editor.

![The category editor open](../../feature/categories/src/test/snapshots/images/com.aicfo.feature.categories_CategoriesScreenshotTest_editing_light.png)

The editor opens as a sheet over the tree. The screen is a plain scrolling column rather than a
lazy list for a reason recorded in its own source: with the list lazy, the sheet could not scroll,
and at a 200% font setting Save was unreachable.

*Also recorded:* [dark](../../feature/categories/src/test/snapshots/images/com.aicfo.feature.categories_CategoriesScreenshotTest_loaded_dark.png) · [200%](../../feature/categories/src/test/snapshots/images/com.aicfo.feature.categories_CategoriesScreenshotTest_loaded_largeFont.png)

---

## 10 · Accounts

`:feature:accounts` — issue 2.5; FR-ACC-001, FR-ACC-007

![The accounts list](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AccountsScreenshotTest_loaded_light.png)

Eleven account types in one list — bank, cash, credit card, loan, investment, gold, crypto,
property, vehicle, receivable, payable — each row showing the balance **derived from transactions**
rather than the opening balance it was created with (DB-001). The card here has no terms entered,
so the row prompts for them instead of drawing a 0% utilisation bar; the investment account holds
nothing yet and says so rather than showing ₹0 across 0 holdings. That is P-03 on a list row:
absence is a prompt, never a zero. Each prompt is a link to the place that takes the answer.

![Correcting a balance](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AccountsScreenshotTest_correcting_light.png)

**Correct balance**, in a row's ⋮ menu, opens under that account and scrolls into view. Its errors
show inside it.

![Correcting what a card owes](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AccountsScreenshotTest_correctingDebt_light.png)

A debt is corrected in words, because a signed figure beside "what you owe" reads backwards.

![A user with no accounts](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AccountsScreenshotTest_empty_light.png)

The invitation, which the state class distinguishes from both "still loading" and "the read
failed" — a database that would not open must not render as a cheerful invitation.

*Also recorded:* [dark](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AccountsScreenshotTest_loaded_dark.png) · [200%](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AccountsScreenshotTest_loaded_largeFont.png)

---

## 11 · Account editor

`:feature:accounts` — issues 2.5, 6.1, 6.2; FR-ACC-001/002/003

![Creating an account](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AccountEditorScreenshotTest_create_light.png)

One screen for create and edit, because the fields, the validation and the save are identical and
duplicating them is how two screens drift apart. Only the name is required; the balance is what the
account holds now, and blank on a new account means zero, not an error (ADR-0092).

![A loan's terms](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AccountEditorScreenshotTest_loanTerms_light.png)

The form grows a section when the type demands one: a credit card adds a limit, statement and due
days, last statement, minimum due and APR (FR-ACC-002); a loan adds principal, rate, tenure and the
first EMI date (FR-ACC-003). Rates are typed in percent and stored in basis points (MNY-002), and
amounts stay text until Save so a half-typed `8.` is never parsed mid-keystroke.

![An existing account whose balance was changed](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AccountEditorScreenshotTest_balanceChanged_light.png)

![A new account with a balance](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AccountEditorScreenshotTest_createWithBalance_light.png)

Once a balance is typed, a new account asks which day it is from. The calendar offers no future day.

An existing account shows its type on one line, and a changed balance says what saving will do.

![A card refused at Save](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AccountEditorScreenshotTest_cardProblems_light.png)

Each problem sits under its own field, the form scrolls to the first one, and nothing is stored until
all of them are fixed.

*Also recorded:* [dark](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AccountEditorScreenshotTest_create_dark.png) · [200%](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AccountEditorScreenshotTest_create_largeFont.png) · [problems at 200%](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AccountEditorScreenshotTest_cardProblems_largeFont.png)

---

## 12 · Holdings

`:feature:accounts` — issue 6.3; §11, AI-INV

![What one investment account holds](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_HoldingsScreenshotTest_loaded_light.png)

What is inside one investment account and what it has returned: current value, gain, and a
**money-weighted return (XIRR)** rendered from integer basis points, with the age of the price it
was computed from. A holding with no price shows "not valued yet" rather than a total loss, and
§11.1's disclaimer sits under the list wherever a figure appears — the one place in the build where
that requirement is enforced at all.

*Also recorded:* [dark](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_HoldingsScreenshotTest_loaded_dark.png) · [200%](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_HoldingsScreenshotTest_loaded_largeFont.png) · [nothing held yet](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_HoldingsScreenshotTest_empty_light.png) · [editor](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_HoldingsScreenshotTest_editing_light.png) · [editor 200%](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_HoldingsScreenshotTest_editing_largeFont.png)

---

## 13 · Allocation

`:feature:accounts` — issue 6.4; FR-INV-002, §11.2

![The portfolio split](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AllocationScreenshotTest_flagged_light.png)

How the portfolio is spread across asset classes, and what about that is worth a look. The gold
slice here is 25% against a 10% cap, so the flag states the measured share, the threshold **and the
rule id** — a figure the app raises must be traceable to the row that produced it (§29, P-02). The
coverage line says how much of the portfolio the split is actually based on when some holdings have
no price.

*Also recorded:* [dark](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AllocationScreenshotTest_flagged_dark.png) · [200%](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AllocationScreenshotTest_flagged_largeFont.png) · [nothing invested](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AllocationScreenshotTest_noPositions_light.png) · [nothing priced](../../feature/accounts/src/test/snapshots/images/com.aicfo.feature.accounts_AllocationScreenshotTest_nothingPriced_light.png)

---

## 14 · Budgets

`:feature:budgets` — issues 4.4–4.6; FR-BUD-001/002/003/004

![This month's budgets](../../feature/budgets/src/test/snapshots/images/com.aicfo.feature.budgets_BudgetsScreenshotTest_planned_light.png)

Each envelope shows what was spent, what is left, **what even spending would have been by today**
("safe pace") and where the month is projected to finish. The banner at the top counts the
envelopes that are over and the ones at 80% or more (FR-BUD-004). Bands are words as well as
colours, so an exceeded budget still reads as exceeded in dark mode or to a colour-blind user.
Change and Remove are in each card's ⋮ menu.

![Suggested budgets](../../feature/budgets/src/test/snapshots/images/com.aicfo.feature.budgets_BudgetsScreenshotTest_suggested_light.png)

Where a budget starts (FR-BUD-002): the engine proposes a figure from the user's own median spend,
adjusted for seasonality, and says so. The user accepts, edits or ignores it (P-07).

*Also recorded:* [dark](../../feature/budgets/src/test/snapshots/images/com.aicfo.feature.budgets_BudgetsScreenshotTest_planned_dark.png) · [200%](../../feature/budgets/src/test/snapshots/images/com.aicfo.feature.budgets_BudgetsScreenshotTest_planned_largeFont.png) · [nothing planned yet](../../feature/budgets/src/test/snapshots/images/com.aicfo.feature.budgets_BudgetsScreenshotTest_empty_light.png) · [editor](../../feature/budgets/src/test/snapshots/images/com.aicfo.feature.budgets_BudgetsScreenshotTest_editing_light.png) · [editor 200%](../../feature/budgets/src/test/snapshots/images/com.aicfo.feature.budgets_BudgetsScreenshotTest_editing_largeFont.png)

---

## 15 · Goals

`:feature:goals` — issues 7.1, 7.3; §15, AI-GOAL

![The goals list](../../feature/goals/src/test/snapshots/images/com.aicfo.feature.goals_GoalsScreenshotTest_planned_light.png)

Target plus date gives a required monthly figure and an ETA (AI-GOAL), and §36's waterfall divides
one month's surplus between goals that compete for it. Both engines' answers share this screen, each
with the working beside it and the rule that produced it.

*Also recorded:* [dark](../../feature/goals/src/test/snapshots/images/com.aicfo.feature.goals_GoalsScreenshotTest_planned_dark.png) · [200%](../../feature/goals/src/test/snapshots/images/com.aicfo.feature.goals_GoalsScreenshotTest_planned_largeFont.png) · [no goals yet](../../feature/goals/src/test/snapshots/images/com.aicfo.feature.goals_GoalsScreenshotTest_empty_light.png) · [editor](../../feature/goals/src/test/snapshots/images/com.aicfo.feature.goals_GoalsScreenshotTest_editing_light.png) · [editor 200%](../../feature/goals/src/test/snapshots/images/com.aicfo.feature.goals_GoalsScreenshotTest_editing_largeFont.png)

---

## 16 · Goal detail

`:feature:goals` — issue 7.4; §15, FR-GOAL-002, FR-GOAL-004

![One goal's progress](../../feature/goals/src/test/snapshots/images/com.aicfo.feature.goals_GoalDetailScreenshotTest_partlyEvidenced_light.png)

§15 asks for progress that is **transaction-evidenced**, and for a manual claim to be visually
distinct from money the ledger can actually see. The bar is split: the evidenced part, and the part
that is the user's word. Beneath it are the linked movements and the accounts dedicated to the goal.

*Also recorded:* [dark](../../feature/goals/src/test/snapshots/images/com.aicfo.feature.goals_GoalDetailScreenshotTest_partlyEvidenced_dark.png) · [200%](../../feature/goals/src/test/snapshots/images/com.aicfo.feature.goals_GoalDetailScreenshotTest_partlyEvidenced_largeFont.png) · [nothing linked at all](../../feature/goals/src/test/snapshots/images/com.aicfo.feature.goals_GoalDetailScreenshotTest_ghostOnly_light.png)

---

## 17 · Emergency fund

`:feature:emergencyfund` — issue 7.2; §10.1, AI-EMF

![The emergency fund](../../feature/emergencyfund/src/test/snapshots/images/com.aicfo.feature.emergencyfund_EmergencyFundScreenshotTest_partFunded_light.png)

Essentials × a multiplier M gives the target; what is liquid gives the runway in months; the coach
line says what to do next and never tells a funded fund to top itself up. The multiplier is not a
constant — it moves with how steady the income is.

![The evidence panel open](../../feature/emergencyfund/src/test/snapshots/images/com.aicfo.feature.emergencyfund_EmergencyFundScreenshotTest_evidenceOpen_light.png)

§10.1 requires every number in the explanation to link to its evidence: which accounts counted as
liquid, which categories as essential, and why M came out as it did.

*Also recorded:* [dark](../../feature/emergencyfund/src/test/snapshots/images/com.aicfo.feature.emergencyfund_EmergencyFundScreenshotTest_partFunded_dark.png) · [200%](../../feature/emergencyfund/src/test/snapshots/images/com.aicfo.feature.emergencyfund_EmergencyFundScreenshotTest_partFunded_largeFont.png) · [essentials not known yet](../../feature/emergencyfund/src/test/snapshots/images/com.aicfo.feature.emergencyfund_EmergencyFundScreenshotTest_unknownEssentials_light.png)

---

## 18 · Purchase advisor

`:feature:advisor` — issue 10.1; §13.2, FR-AI-003

![The purchase advisor](../../feature/advisor/src/test/snapshots/images/com.aicfo.feature.advisor_AdvisorScreenshotTest_stretch_light.png)

"Can I afford this?" — asked with an amount, answered with one word and a table of gates. Each gate
shows its own figures, what the purchase would move, and what would change the answer. The verdict
is the smallest part of the screen on purpose: it is the reasoning the user is meant to argue with
(P-02).

The three verdicts are recorded separately, because each has to read differently:
[Stretch](../../feature/advisor/src/test/snapshots/images/com.aicfo.feature.advisor_AdvisorScreenshotTest_stretch_light.png) ·
[Comfortable](../../feature/advisor/src/test/snapshots/images/com.aicfo.feature.advisor_AdvisorScreenshotTest_comfortable_light.png) ·
[Not now](../../feature/advisor/src/test/snapshots/images/com.aicfo.feature.advisor_AdvisorScreenshotTest_notNow_light.png) — and "not now" must read as advice with its reasons shown, never as a blocked action (P-07).

*Also recorded:* [dark](../../feature/advisor/src/test/snapshots/images/com.aicfo.feature.advisor_AdvisorScreenshotTest_stretch_dark.png) · [200%](../../feature/advisor/src/test/snapshots/images/com.aicfo.feature.advisor_AdvisorScreenshotTest_stretch_largeFont.png) — the 200% render is the one that found the "Urgent" chip breaking across three lines as `Ur` / `ge` / `nt` (ADR-0066).

---

## 19 · Simulators

`:feature:advisor` — issue 10.3; §36, §40.2, AI-SIM

![Prepay or invest](../../feature/advisor/src/test/snapshots/images/com.aicfo.feature.advisor_SimulatorsScreenshotTest_prepay_light.png)

Prepay the loan or invest the money? Both sides are shown with the gap between them **and the rate
at which the answer flips** — a verdict alone would be the black box P-02 forbids.

![Which debt first](../../feature/advisor/src/test/snapshots/images/com.aicfo.feature.advisor_SimulatorsScreenshotTest_payoff_light.png)

Dearest-first against smallest-first, with what the cheaper order is actually worth in interest and
months. A user who picks the slower order for motivation is P-07 working as intended, which is only
possible when both orders are on screen. The line at the bottom — *nothing has been paid or moved —
this is arithmetic* — is why this screen is not a payment screen.

*Also recorded:* [dark](../../feature/advisor/src/test/snapshots/images/com.aicfo.feature.advisor_SimulatorsScreenshotTest_prepay_dark.png) · [200%](../../feature/advisor/src/test/snapshots/images/com.aicfo.feature.advisor_SimulatorsScreenshotTest_prepay_largeFont.png) · [no debts to simulate](../../feature/advisor/src/test/snapshots/images/com.aicfo.feature.advisor_SimulatorsScreenshotTest_noDebts_light.png)

---

## 20 · Opportunity

`:feature:market` — issue 10.7; §30, AI-MKT

![The opportunity screen](../../feature/market/src/test/snapshots/images/com.aicfo.feature.market_OpportunityScreenshotTest_scored_light.png)

The screen most likely to be read as a tip, so everything that stops it being one is on it: the
score is out of what was **possible** rather than out of 100, the capacity gates show which ones
failed, and the price's age and the verdict's hit rate are stated. Each signal, and whether it could
be evaluated at all, is one tap away under "How is this worked out?". Market
data is optional and consented (P-01) — and the band never becomes an instruction.

*Also recorded:* [dark](../../feature/market/src/test/snapshots/images/com.aicfo.feature.market_OpportunityScreenshotTest_scored_dark.png) · [200%](../../feature/market/src/test/snapshots/images/com.aicfo.feature.market_OpportunityScreenshotTest_scored_largeFont.png) · [nothing to assess](../../feature/market/src/test/snapshots/images/com.aicfo.feature.market_OpportunityScreenshotTest_empty_light.png)

---

## 21 · Vehicles

`:feature:vehicle` — issue 10.4; §12, AI-VEH

![The vehicles screen](../../feature/vehicle/src/test/snapshots/images/com.aicfo.feature.vehicle_VehiclesScreenshotTest_loaded_light.png)

A vehicle's costs are the ones that arrive as surprises and are mostly predictable: the next
service from distance driven, the renewals from their dates, and a likely cost range — widened from
the knowledge base, narrowed by what this household has actually paid before, which the screen says
plainly. Overdue is worded as overdue, not as something still coming. Nothing has been booked.

*Also recorded:* [dark](../../feature/vehicle/src/test/snapshots/images/com.aicfo.feature.vehicle_VehiclesScreenshotTest_loaded_dark.png) · [200%](../../feature/vehicle/src/test/snapshots/images/com.aicfo.feature.vehicle_VehiclesScreenshotTest_loaded_largeFont.png) · [no vehicle recorded](../../feature/vehicle/src/test/snapshots/images/com.aicfo.feature.vehicle_VehiclesScreenshotTest_empty_light.png)

---

## 22 · Assistant

`:feature:chat` — issue 10.5; §19, AI-CHAT

![An answered question](../../feature/chat/src/test/snapshots/images/com.aicfo.feature.chat_ChatScreenshotTest_answered_light.png)

The one screen where the app speaks in sentences — and every answer carries the model that wrote it
and the rules behind the figures in it. The numbers are never the model's: the deterministic engines
compute them, the guardrail checks every figure in the reply against them, and the language model
only puts them into words (P-03, AI-ARC-004).

![A refusal](../../feature/chat/src/test/snapshots/images/com.aicfo.feature.chat_ChatScreenshotTest_refused_light.png)

When there is no data to answer from, or the guardrail blocks the reply, the screen says what
happened and offers a way forward. A polite sentence with an invented number in it would be the one
failure this feature cannot have.

*Also recorded:* [dark](../../feature/chat/src/test/snapshots/images/com.aicfo.feature.chat_ChatScreenshotTest_answered_dark.png) · [200%](../../feature/chat/src/test/snapshots/images/com.aicfo.feature.chat_ChatScreenshotTest_answered_largeFont.png) · [before anything is asked](../../feature/chat/src/test/snapshots/images/com.aicfo.feature.chat_ChatScreenshotTest_opening_light.png)

---

## 23 · Settings

`:feature:settings` — issues 8.1, 8.2, 10.8, 11.x; FR-SET-001, SEC-002, SEC-005

![Settings](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_configured_light.png)

A list in four groups: privacy, money, display and data. Each row says what is set now and opens its
own page. The list never shows an amount.

![A fresh install](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_firstRun_light.png)

Before anything is saved: the lock off, every permission off (P-01's default), no monthly figures.

![Backup and restore](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_backup_light.png)

SEC-005's sentence, that a backup cannot be opened without its passphrase, sits beside the button that
creates it, and the acknowledgement is a real checkbox.

*Also recorded:* [dark](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_configured_dark.png) · [200%](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_configured_largeFont.png) · [whole list](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_wholeList_light.png) · [lock](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_appLock_light.png) ([dark](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_appLock_dark.png), [200%](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_appLock_largeFont.png)) · [monthly money](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_monthlyMoney_light.png) ([dark](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_monthlyMoney_dark.png), [200%](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_monthlyMoney_largeFont.png)) · [appearance](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_appearance_light.png) ([dark](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_appearance_dark.png), [200%](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_appearance_largeFont.png)) · [language](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_language_light.png) ([dark](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_language_dark.png), [200%](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_language_largeFont.png)) · [backup and restore](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_backup_light.png) ([dark](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_backup_dark.png), [200%](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_SettingsScreenshotTest_backup_largeFont.png))

---

## 24 · Consents

`:feature:settings` — issue 11.3; §23, P-01, DPDP

![The consents dashboard](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_ConsentsScreenshotTest_mixed_light.png)

P-01 does not promise a panel of switches; it promises something a person can **audit**. Every
feature that could ever use data beyond the device is listed with what the consent is for, what
stops if it is withdrawn, and when it was granted or revoked. A withdrawn consent keeps both dates,
which is what makes this a ledger rather than a switchboard.

*Also recorded:* [dark](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_ConsentsScreenshotTest_mixed_dark.png) · [200%](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_ConsentsScreenshotTest_mixed_largeFont.png) · [a fresh install, all off](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_ConsentsScreenshotTest_default_light.png)

---

## 25 · Erase everything

`:feature:settings` — issue 11.4; §23, §34, SEC-003

![Erase everything](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_EraseScreenshotTest_untouched_light.png)

The DPDP right to erasure, done the only way a privacy-first app can do it honestly: destroy the
key in the Keystore, and the ciphertext is unrecoverable (crypto-shredding). There is no undo, so
the screen says so before it asks for anything.

![Confirmed, and asking for the PIN](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_EraseScreenshotTest_confirmed_light.png)

Two barriers, not one: the confirmation word typed out, and — on a profile with the app lock on —
the PIN as well.

*Also recorded:* [dark](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_EraseScreenshotTest_untouched_dark.png) · [200%](../../feature/settings/src/test/snapshots/images/com.aicfo.feature.settings_EraseScreenshotTest_untouched_largeFont.png)

---

## 26 · Design system gallery

`:core:designsystem` — issue 1.8; §21.5

![The design system gallery](../../core/designsystem/src/test/snapshots/images/com.aicfo.core.designsystem_DesignSystemScreenshotTest_gallery_light.png)

Not a screen a user reaches — every component and both charts rendered together, so a change to a
shared token is visible as one diff instead of as twenty screens moving at once. When a baseline
here changes, every screen in this document is about to change too.

*Also recorded:* [dark](../../core/designsystem/src/test/snapshots/images/com.aicfo.core.designsystem_DesignSystemScreenshotTest_gallery_dark.png) · [200%](../../core/designsystem/src/test/snapshots/images/com.aicfo.core.designsystem_DesignSystemScreenshotTest_gallery_largeFont.png)

---

## 27 · Things you own

`:feature:owned` — ADR-0090; §12, AI-OWN and AI-APP

![The things you own](../../feature/owned/src/test/snapshots/images/com.aicfo.feature.owned_OwnedScreenshotTest_loaded_light.png)

It leads with how many things need a decision. A domain says when it renews and what marking it
renewed will do. An item says how old it is against how long such things usually last, and whether
that figure is the app's estimate or the user's own. A repair is judged with both amounts shown, and
the last line says nothing has been bought, booked or renewed.

*Also recorded:* [dark](../../feature/owned/src/test/snapshots/images/com.aicfo.feature.owned_OwnedScreenshotTest_loaded_dark.png) · [200%](../../feature/owned/src/test/snapshots/images/com.aicfo.feature.owned_OwnedScreenshotTest_loaded_largeFont.png) · [empty](../../feature/owned/src/test/snapshots/images/com.aicfo.feature.owned_OwnedScreenshotTest_empty_light.png) · [a repair answered](../../feature/owned/src/test/snapshots/images/com.aicfo.feature.owned_OwnedScreenshotTest_repairAnswered_light.png) · [the add form](../../feature/owned/src/test/snapshots/images/com.aicfo.feature.owned_OwnedScreenshotTest_addForm_light.png)

---

## 28 · Quick actions

![Quick actions](../../app/src/test/snapshots/images/com.aicfo.app.navigation_QuickActionsScreenshotTest_light.png)

The sheet behind the + button (ADR-0083).

*Also recorded:* [dark](../../app/src/test/snapshots/images/com.aicfo.app.navigation_QuickActionsScreenshotTest_dark.png) · [200%](../../app/src/test/snapshots/images/com.aicfo.app.navigation_QuickActionsScreenshotTest_largeFont.png)

---

## 29 · Export or import your data

![Export or import your data](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_DataExportScreenshotTest_light.png)

A readable copy of the data, opened from Settings (ADR-0082).

*Also recorded:* [dark](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_DataExportScreenshotTest_dark.png) · [200%](../../feature/dashboard/src/test/snapshots/images/com.aicfo.feature.dashboard_DataExportScreenshotTest_largeFont.png)

---

## Coverage

| Module | Baselines | Screens covered |
|---|---:|---|
| `:app` | 7 | app lock, quick actions |
| `:core:designsystem` | 8 | the component gallery |
| `:feature:accounts` | 25 | accounts, account editor, holdings, allocation |
| `:feature:advisor` | 14 | purchase advisor, simulators |
| `:feature:budgets` | 7 | budgets |
| `:feature:categories` | 4 | categories |
| `:feature:chat` | 5 | assistant |
| `:feature:dashboard` | 21 | dashboard, order of operations, reports, data export |
| `:feature:emergencyfund` | 5 | emergency fund |
| `:feature:goals` | 10 | goals, goal detail |
| `:feature:market` | 4 | opportunity |
| `:feature:onboarding` | 6 | onboarding (welcome, quick setup, first account) |
| `:feature:settings` | 28 | settings, consents, erase |
| `:feature:tax` | 4 | tax regimes |
| `:feature:transactions` | 21 | add transaction, transactions, receipt review, bank-alert drafts |
| `:feature:owned` | 6 | things you own |
| `:feature:vehicle` | 5 | vehicles |
| **Total** | **180** | **29 screens + the gallery, in 34 test classes** |

Every `*Screen.kt` in `:feature:*` and the lock screen in `:app` has a render here. The count is
checkable in one line:

```bash
find . -path '*/src/test/snapshots/images/*.png' -not -path '*/build/*' | wc -l
```

---

## Keeping this current

The pictures cannot rot quietly — a screen that stops matching its baseline turns the build red
(`verifyPaparazziDebug`, inside `./gradlew unitTests`). What *can* rot is the prose beside them, so:

1. **Change a screen → re-record only that module**, look at the images, and commit the baselines
   with the change that caused them. `./gradlew :feature:<module>:recordPaparazziDebug`.
   A re-recorded baseline is not a passing test; it is a new claim about what the app looks like.
2. **Add a screen → add its screenshot test and a section here.** The test is the easy half: render
   the stateless `*Content`, no wrapper, no padding, theme pinned, light + dark + `fontScale = 2.0`.
   `docs/testing/screenshot-tests.md` §3 has the checklist and the three mistakes already made.
3. **Delete a screen → delete its section and its baselines**, in the same commit.

**Related documents.** `docs/testing/screenshot-tests.md` is the how-to for the tests themselves;
[ADR-0066](../adr/0066-screenshot-coverage-reaches-the-critical-screens-and-recording-is-never-automatic.md)
records why recording is never automatic and why the theme is pinned;
[ADR-0082](../adr/0082-every-screen-gets-a-render-and-the-app-module-needed-its-own-jvm.md) records
why coverage was taken from five modules to fifteen and what it cost in the application module.
`AI_Personal_CFO_screens.pdf` beside this file is the longer, prose-led walk through the app built
from device screenshots; this document is the one that cannot go stale.
