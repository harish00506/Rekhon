# Rekhon — the flows, walked again: a second review against the Laws of UX

> Date: 2026-12-03 · Source of the laws: [lawsofux.com](https://lawsofux.com/) (30 laws).
> Follows [the 2026-11-29 review](2026-11-29-laws-of-ux-review.md), whose fixes are ADR-0085.
> Evidence: **the running app.** Every screen below was opened on the `CfoTest` emulator and
> screenshotted, with `FLAG_SECURE` lifted on a local debug build for the audit only. Nothing here
> is from a user test; each finding names the screen it came from.

## 1 · Verdict

**Mostly, now.** The 2026-11-29 review found an app that did not flow: a home screen trying to say
everything, empty states with no way out, and the common jobs buried. ADR-0085 fixed those. This
walk-through went through every flow end to end, after the same day's layout, unslop and text
passes. It found the remaining friction in four places, all of which are fixed below:

1. **A floating button covered the screen's own controls.** The add-transaction FAB sat over
   the chat's **Ask** button, the tax screen's **Compare** button, the calculator's and the
   money-order's closing lines, and the last option of the account form (Fitts, Selective Attention).
2. **Destructive and dead controls were too prominent.** A solid bin beside every transaction
   amount (Von Restorff, Fitts), and input fields with disabled buttons on the calculator after it
   had already said nothing was owed (Hick, Occam).
3. **Navigation conventions slipped in two places.** Goals closed with a **Cancel** button that
   cancelled nothing, and the account form asked for the type, which shapes every other field, last
   (Jakob, Tesler).
4. **Reports was a page of sentences.** Every figure was in prose, with no picture of the month
   (Aesthetic-Usability, Selective Attention, Chunking).

## 2 · Flows walked

| # | Flow | Path | Taps to the answer |
|---|------|------|:---:|
| A | Record a spend | any tab → round **+** → amount → category → Save → *Saved · Undo* | 1 to open, 3 to save |
| B | Can I spend? | Home → Safe to spend (hero) → *How is this worked out?* | 0, working 1 |
| C | Where should spare money go? | Home card → *See all steps* → active step → its screen | 1–2 |
| D | How was my month? | Reports tab → charts → *How is this worked out?* per section | 1, working 2 |
| E | Plan | Plan tab → Budgets / Goals / Emergency fund / Tax / Calculator / Invest | 1–2 |
| F | Accounts and debts | Money tab → hero → Your debts / Vehicles / an account's ⋮ → Edit | 1–2 |
| G | Ask | Home → *Ask Rekhon* → a suggestion chip | 2 |
| H | Settings and data | Home → **You** → Settings → consents / backup / export / erase | 2–3 |
| I | Transactions | Home → *See all* → filter / search → row ⋮ → Delete → Undo | 2–4 |

Onboarding and the lock screen were walked on a fresh install on 2026-12-04; see §6.

## 3 · Scorecard — all 30 laws, today

✅ follows · ⚠️ partly · ❌ breaks · → the change since 2026-11-29

| # | Law | Now | Evidence |
|---|-----|:---:|----------|
| 1 | Aesthetic-Usability | ✅ | Reports gained charts; one icon family, sentence-case labels, one footnote style |
| 2 | Choice Overload | ✅ | Home five blocks (ADR-0085); bar four tabs + one action |
| 3 | Chunking | ✅ | Reports sections chart → line → fold; Categories one list with group dividers |
| 4 | Cognitive Bias | ⚠️ | Needs no longer drawn in alarm red; account rows still lead balances with "+₹" |
| 5 | Cognitive Load | ✅ → | Rule citations folded everywhere except the step you are asked to act on |
| 6 | Doherty Threshold | ⚠️ | Loading states exist; no skeletons — a cold start shows a blank frame for the settings read |
| 7 | Fitts's Law | ✅ → | Round add on the bar's centre; FAB off every screen with its own form; delete in a ⋮ menu |
| 8 | Flow | ✅ | Every empty state carries its action; Settings / Goals have back arrows, not stray buttons |
| 9 | Goal-Gradient | ✅ | "1 of 3 steps done" with a bar; the money-order timeline marks Done / Do this |
| 10 | Hick's Law | ✅ → | Calculator shows fields only when there is a loan or debt; account type chosen first |
| 11 | Jakob's Law | ✅ → | Back arrow in the top bar on every pushed screen; eye for show/hide; ⋮ for row actions |
| 12 | Common Region | ✅ | Cards for items (accounts, settings groups), spacing for facts (Reports) |
| 13 | Proximity | ✅ | Reports: 4dp inside a section, 24dp between; list rows align with their card title |
| 14 | Prägnanz | ✅ → | Chat bubbles read by side and border; the blank avatar square is gone |
| 15 | Similarity | ✅ | One footnote style for every P-07 line; one fold control for every working |
| 16 | Uniform Connectedness | ✅ | Each chart's legend sits directly under it; the fold opens under its own section |
| 17 | Mental Model | ✅ | "Where should spare money go?", "Your debts", "Old or new tax regime?" |
| 18 | Miller's Law | ✅ | Health: one ring + one bar per pillar instead of five paragraphs |
| 19 | Occam's Razor | ✅ → | Score said once (in the ring); Market's "never buys anything" said once |
| 20 | Paradox of the Active User | ✅ → | 23 long strings cut by about half; intros one or two short sentences |
| 21 | Pareto | ✅ | Spend, safe-to-spend and budgets on the first screen; vehicles and invest one level down |
| 22 | Parkinson's Law | ✅ | Quick setup three figures; skip allowed |
| 23 | Peak-End | ✅ → | "Saved · Undo" closes the add flow; onboarding ends on Home with progress and a first figure (walked, §6) |
| 24 | Postel's Law | ✅ | Amount fields accept Indian grouping; SMS parsing tolerant |
| 25 | Selective Attention | ✅ → | Disclaimers quiet; the hero's secondary button opaque over its watermark |
| 26 | Serial Position | ✅ | Add transaction: scan and SMS first, Save pinned last |
| 27 | Tesler's Law | ✅ | Engines hold the complexity; the form asks the deciding question (type) first |
| 28 | Von Restorff | ✅ → | The destructive control is no longer the darkest shape on the ledger |
| 29 | Working Memory | ✅ → | Each calculator result restates the inputs that produced it |
| 30 | Zeigarnik Effect | ✅ | The setup checklist stays until done |

## 4 · Fixed in this pass

| Finding | Screen | Law(s) | Fix |
|---|---|---|---|
| FAB over Ask, Compare, footers and form options | Chat, Tax, Calculator, Account editor, Money order | Fitts, Selective Attention | FAB is an allow-list: Transactions and Holdings only; every tab root has the round add |
| Solid bin on every transaction row | Transactions | Von Restorff, Fitts | Delete in a ⋮ menu (as Categories since ADR-0085); undo unchanged |
| Fields and disabled buttons with nothing to compute | Loan & debt calculator | Hick, Occam | The card says why and stops |
| "Cancel" closing the Goals list | Goals | Jakob | Top-bar back arrow |
| Type asked last | New account | Tesler, Hick | Type picker first |
| Eight "Rules:" lines | Where your money should go | Cognitive Load, Miller | Active step cites inline; the rest in one fold, labelled by step |
| Title running into the back tile | Every top bar | Prägnanz | Title padded 8dp each side |
| Disclaimers in dark semibold | Tax, Vehicles, Market, Chat, Calculator, Debts, Money order | Von Restorff, Similarity | One `CfoFootnote`: muted body-small |
| "Never buys anything" twice | Invest | Occam | Intro sentence dropped (four locales) |
| A card per category | Categories | Common Region, Miller | One card, divider between groups |
| Reports all prose | Reports | Aesthetic-Usability, Selective Attention, Chunking | Bars for cash flow, needs/wants and the typical month; a band chart for 90 days; a ring and pillar bars for health |
| Needs drawn in red | Reports | Cognitive Bias, Mental Model | Needs in the accent, wants amber, kept green |
| Score said twice | Reports, health | Occam | Band word inside the ring; the sentence is the ring's screen-reader text |
| Buffer line squashing the forecast | Reports, 90 days | Prägnanz | Drawn only when the forecast comes near it (`bufferNearBand`, tested at its edge) |

## 5 · The open items, fixed (2026-12-04)

The first draft of this review left seven items open. The owner asked for them fixed too.

| # | Finding | Law | Fix |
|---|---|---|---|
| 1 | Chat avatar was a blank teal square | Prägnanz | Avatar removed; side, colour and border say who is speaking (`CfoChatBubble`) |
| 2 | Account type was eleven radio rows | Hick, Chunking | Four headed chip groups: Everyday, Borrowing, Investments, Property and other (`AccountTypeGroup`, `AccountTypePicker`; every type in exactly one group, tested) |
| 3 | Calculator results under editable inputs | Working Memory | Each result opens with the inputs that produced it ("For ₹5,00,000.00 against Home loan, at 12% return and 30% tax:"); its amounts now honour Hide amounts |
| 4 | Dates in US order on an en-US phone | Jakob | `DateFormatter.day` fixes the region to India: English is always "3 Mar 2027"; hi/kn/ta use their own Indian form |
| 5 | Onboarding and the lock screen not walked | — | See §6 |
| 6 | Home repeated "Add this month's income" | Hick | The hero's button removed. With no figure the income step is always open, so the checklist row above it is the one action. Supersedes that line of ADR-0085 |
| 7 | Charts showed proportions under Hide amounts | (P-01) | Cash flow, needs/wants, typical month and forecast charts draw nothing with Hide amounts on; the masked sentences stay. The health ring stays because it shows a score, not an amount |

## 6 · Onboarding and the lock screen, walked (2026-12-04)

Walked end to end on a fresh install: a temporary second Android user on the `CfoTest` emulator,
so the owner's data and Keystore keys were never touched (the user was removed afterwards).
`FLAG_SECURE` was lifted on the local debug build for the walk only and is restored.

| Finding | Screen | Law | Fix |
|---|---|---|---|
| A wrong-PIN card pushed the keypad down, and vanished on the next digit, pulling it back up. The digits after the first landed on the wrong keys, so a correct PIN failed and used up attempts | Lock | Fitts, Doherty | The error sits in a fixed two-line slot and the attempts line is always reserved; no Dismiss button (typing clears it). `LockScreenLayoutTest` pins the key's position across error, attempts and typing |
| "Choose now — this build has no settings screen to change it in later" — false, and it pressured a privacy choice | Onboarding: bank messages, app lock | Mental Model, Peak-End | Says where to change it later (Settings › What the app may use; Settings) |
| Every step after a scrolled one opened scrolled, below its own title and progress bar | Onboarding | Goal-Gradient | The scroll resets to the top on each step |
| Time zones shown as database ids ("America/New_York") | Onboarding: about you | Mental Model | Labelled by city ("New York"); the id is still what is stored |
| A currency "choice" with one option | Onboarding: about you | Hick, Occam | One line: "Amounts are in INR." The list returns when a second currency ships |
| Budget figures in the inflow green | Onboarding: head start | Cognitive Bias | Body colour |
| "Skip this entirely by leaving the name blank" next to a "Skip for now" link | Onboarding: first account | Occam | Sentence trimmed |
| Home's "Set your first budget" led to an empty Budgets screen with no button | Budgets | Flow | The empty state explains that budgets start from spending and offers **Record a spend** (`BudgetsEmptyStateTest`) |

Seen and left: onboarding ends on Home with "1 of 3 steps done" and the first Safe-to-spend
figure. That is a decent end (Peak-End), so no extra screen was added.

Scorecard after both passes: **28 ✅, 2 ⚠️.** Still partly met:
- Cognitive Bias: account rows still lead balances with "+₹".
- Doherty: no skeletons on a cold start.
