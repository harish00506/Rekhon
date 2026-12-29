<!--
  Why:  CLAUDE.md §5 — three behaviours the SRS does not describe: controls inside a chat answer, a
        month of emergency cover that is more than needs, and a salary with no fixed date.
  What: ADR-0094 — the decisions, what each one costs, and what was rejected.
  Result: a reader can see why an emergency-fund target moved and which taps save something.
  Changelog: 2026-12-28 — Created.
             2026-12-29 — What a review of the change found and fixed: points 2, 5, 7, 9, 11, and 12 to 16.
-->

# ADR-0094 — Chat answers with cards, the fund counts bills, and payday can be the last working day

**Status:** Accepted · **Date:** 2026-12-28 · **Extends:** [ADR-0034](0034-emergency-fund-mints-two-rows-and-defers-three-terms.md), [ADR-0089](0089-chat-answers-affordability-and-says-who-worded-it.md) · **SRS:** §10.1, §19, FR-TXN-006 · **Rules:** P-02, P-03, P-07, RULE-EMF-COVER

## Context

The user asked for three things together: a chat that helps decide instead of only reporting, an
emergency fund that notices a mobile recharge and a Claude subscription, and a salary paid on the last
working day of the month.

They meet in one place. "How big should my emergency fund be?" is a question worth a slider only if the
month behind it is right, and the month is wrong if a bill that lands every 84 days reads as nothing.

## Decision

### Payday

1. **`MONTHLY_LAST_WORKING_DAY` is a cadence** beside monthly. The detector proposes it when the latest
   three or more months in a row each landed on that month's last weekday and not on one fixed date. An
   earlier month that did not is no obstacle.
2. **It can also be picked**, in Settings › Monthly money or in chat. One selector says which rule is the
   salary, for Settings, the forecast and the goals alike: the monthly credit closest to the salary typed
   at setup and at least half of it (`salary_match`), or the largest one when none was typed. There is no
   upper limit, because pay rises. Those two are the same money, so they move together and the forecast
   counts only the confirmed one. Any other monthly credit, such as rent received, is left alone.
   Settings names the credit it took (P-02), so a wrong guess can be seen.
3. **A working day is Monday to Friday.** Bank holidays are not in the app; the screen says so.

### Emergency fund

4. **One month of cover is needs plus every confirmed recurring bill**, each spread over the year
   (`RULE-EMF-COVER`). Wants and investments are switches, off by default. The user chose this default.
5. **Nothing is counted twice.** A bill's own payments are taken out of needs or wants before it is
   added on its own line, and only payments that match it: a quarterly or yearly bill takes nothing
   out of a month it was not charged in. A monthly bill with no payment at its price takes a smaller one to
   the same payee, as last year's lower rent, unless that amount is also paid beside the bill. The forecast
   takes out only a bill's own payments too, so other shopping at that payee is still expected. With bills
   switched off, needs go back to the full median, less the payments of bills that have ended.
   Until there are three full months of records, needs are an estimate from income. Bills are listed
   beside it and not added, and wants and investments read "not known yet", not ₹0.
6. **Needs have no switch.** A fund without them is not an emergency fund.
7. **One fund for the whole app.** Goals, the order of operations, the health score, insights, the
   purchase advisor and the market gate all read the new target. The advisor's instalment check is the
   exception: it uses needs alone, because the bills are already among the month's obligations.
   Rent filed as a need is still subtracted twice in that check, once as a need and once as an obligation,
   as it was before this change.

### Chat

8. **The app picks the card, never the model.** A card follows from the tool that ran, and every
   figure on it comes from the same engine as the screen it links to (P-03).
9. **Moving a control saves nothing.** Only the fund's parts and the payday can be saved, each by its
   own button. The months and set-aside sliders are for trying (P-07). An open card follows what is
   stored, keeping only what the user moved, so its button cannot put an older state back.
10. **Cards are not stored.** They last while the screen is open; the history keeps the words. A stored
    card would show old figures under live-looking controls.
11. **A price slider judges without filling the history**: `preview` beside `advise`. A verdict is never
    shown under a price it was not worked out for.

### After the review (2026-12-29)

12. **A bill can be ended.** "No longer paying this" in the fund's bill list takes it out of the fund, the
    forecast, the streams and chat, whether or not the fund counts bills. It hides only payments up to the
    day it was stopped: a later one is ordinary spending again, and once enough of them repeat the bill is
    proposed again. "Stopped bills" on the same card lists each one with its price and date, and "Count it
    again" brings it back at any later time (ADR-0091). Past months' totals do not change.
13. **A payment that looks recurring and is not confirmed is mentioned, not counted**, in the fund and in
    chat, with how many there are.
14. **The demo has its own choice of parts.** It opens on the rule's defaults and is cleared when the demo
    starts or ends, so nothing tried there reaches the user's fund (ADR-0006).
15. **The choice travels in the archive** as `emergencyCover`, unlike other settings (ADR-0040), because a
    restore without it shows a different target. It is optional: an older file has none and leaves the
    phone's choice alone, so the format version did not move. The demo's is never written.
16. **The fund, the bills and the salary give way** (`yields_to`) when the question is about something else.
    "Can I afford a phone without touching my emergency fund?" is a purchase question. Chips alone reach
    every answer that has a control.

## Consequences

- **An existing target can rise** by the bills a median month missed. The screen lists each bill.
- Stopping a bill in chat is only a sum. The app cannot cancel a subscription and says so.
- A subscription the user never confirmed is not counted as a bill. If it is charged monthly it is still
  in needs or wants, as before.
- A stopped bill leaves the stopped list once the same bill is confirmed again, or it would be counted twice.
- Half of the typed salary is a judgement, not a measurement. Pay that falls below half is read as separate
  income until the salary in Settings is changed.
- A payday dragged on the slider in Settings is saved once, when the finger lifts.
- A payday that a bank holiday moves is a day out.

## Alternatives considered

**Wants and investments on by default.** Rejected by the user. Both stop first when income does.

**Let the model choose or fill the cards.** Rejected: P-03, and the default path has no model.

**Ship a bank-holiday calendar.** Rejected for now: it differs by state and year, and a stale one is
wrong without saying so.

**Store the cards with the conversation.** Rejected: see 10.
