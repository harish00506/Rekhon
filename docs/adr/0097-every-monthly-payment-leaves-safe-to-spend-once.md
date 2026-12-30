<!--
  Why:  bills stopped counting after their first month, EMIs never counted, and typed rent was never asked about.
  What: ADR-0097 — how each monthly payment is taken off Safe to spend exactly once.
  Result: a reader can work out any month's figure by hand, and see what is still not covered.
  Changelog: 2026-12-30 — Created.
-->

# ADR-0097 — Every monthly payment leaves Safe to spend once

**Status:** Accepted · **Date:** 2026-12-30 · **Amends:** [ADR-0021](0021-safe-to-spend-buffer-and-goal-stand-in.md), [ADR-0033](0033-goals-mint-no-rulebook-row.md) · **SRS:** §5.2, §14, FR-TXN-006, P-03

## Context

Safe to spend said "after bills", and four things made that untrue:

- A bill's due date was stored once and never moved on, so rent counted in its first month only.
- An EMI is neither a need nor a want, so it was in no term. Paying a bill of that kind *raised* the figure,
  and spare money was too high by every EMI while the health score had it right.
- A SIP was taken off as a bill and again as part of planned savings. After a rent rise, both rents counted.
- The rent typed at setup was saved as unconfirmed, and no screen could confirm it.

## Decision

1. **Due dates are worked out, not stored.** `DueDates` in `:core:model` counts from the first date. The
   forecast engine and Safe to spend share it.
2. **A payment is matched to a date.** Up to a week early it pays the coming date; after that, the last one
   still owed. So a bill comes off until it is paid, and then the payment does.
3. **A new price replaces the old bill** when it was paid later and no month has both. Two phones at one
   operator are paid in the same months, so they stay two bills.
4. **EMIs are a line of their own**, the whole month's, paid or not, from the loan's terms. Without terms, what
   was paid counts. A prepayment beyond the instalment does not. An EMI also seen as a bill or an
   uncategorised bank message counts once.
5. **SIPs are inside planned savings**, which is now the largest of the savings plan, the goals' need and the
   month's SIPs. A one-off investment is not a commitment.
6. **Home asks once about the typed rent**: rent or EMI, and which day. Saving setup again keeps the answer, and
   leaving rent blank removes it. The demo is not asked, because nobody typed its rent.
7. **Spare money is income less needs, wants and loan payments.**

`RULE-STS` is 1.1 and the engine is 1.1, because figures move.

## Worked example

Income 80,000 · buffer 4,000 · planned savings 16,000 leaves **60,000**. Rent of 20,000 leaves 40,000 on the
1st, and still 40,000 after it is paid. An EMI of 15,000 as well leaves 25,000.

## Consequences

- The figure falls for anyone with bills past their first month, or with an EMI.
- A bill whose date has passed with no payment on record is no longer held back. It was paid some other way, or
  cancelled, and the app cannot tell which.
- The typed rent has no payee. It is matched by its category and an amount within 25%, or, with no category, by
  an amount within 5%. A found rent more than 5% away from the typed one, once confirmed, counts beside it.
- A loan without terms shows its EMI only once it is paid.
- No database change: the answer uses columns the rule already has.

## Alternatives considered

**Move the stored due date on after each payment.** Rejected: it needs a job that must never miss a day, and an
edit or a late bank message would move it wrongly.

**Count the typed rent without asking.** Rejected: the app would be guessing the day and whether it is a loan (P-07).
