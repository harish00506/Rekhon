# ADR-0098: An unknown income is not an income of zero

- **Status:** Accepted
- **Date:** 2026-12-30
- **Requirement / rule IDs:** §13.1 gates 1 and 3, RULE-PA-GATES, RULE-EMI-40, P-02, P-03
- **Amends:** [ADR-0049](0049-purchase-advisor-gates-verdict-and-the-kept-trace.md)

## Context

The Purchase Advisor read the household's income through the health score's obligations signal. That signal is
empty on purpose when nothing fixed has been found (ADR-0045). The advisor turned the empty signal into an income
of zero, so someone earning 1,00,000 with needs of 30,000 was told a 3,000 EMI was more than they had to spare.

## Decision

1. The typical month's income and its fixed payments are read separately from the health signal.
2. With no closed month on record, the income is the one Safe to spend uses. If that is missing or zero, the income
   is unknown.
3. An unknown income makes both EMI checks a warning. The card says the app does not know the income, and shows no
   spare-money figure.
4. Rent is a fixed payment and also a need. It is taken off once, as a fixed payment.

## Consequences

- Salary 1,00,000, needs 30,000 and an EMI of 3,000 now leave 67,000.
- Rent of 25,000 inside needs of 40,000 no longer hides 25,000 of spare money.
- The buy list weighs a wish against the same income, so a wish it called "heavy" for want of an income may now be
  lighter. A buy list still treats a missing income as unknown and heavy, as before.
- Cards already saved keep the version and the figures they were decided with (AI-ARC-006).

## Alternatives considered

- **Pass when the income is unknown.** Rejected: that says yes to a loan on no evidence.
- **Fail when it is unknown.** Rejected: it is the fault being fixed.
