# ADR-0099: Six calculators in the chat

- **Status:** Accepted
- **Date:** 2027-01-02
- **Requirement / rule IDs:** §19, CHT-001, P-02, P-03, P-04, P-07, MNY-001, MNY-002
- **Extends:** [ADR-0094](0094-chat-answers-with-cards-the-fund-counts-bills-and-payday-can-be-the-last-working-day.md)

## Context

"If I invest in bonds, what will I get at 5%?" had no answer: the assistant only knew what the user had
recorded. The answer is exact arithmetic, and a person usually wants to change one number and look again.

## Decision

1. A new pure engine, AI-CALC (`:domain:engines:calculator`), answers six kinds: bond, fixed deposit, monthly
   investment, loan EMI, savings goal and inflation. The EMI is the loan engine's own schedule.
2. One registry tool, `calculate`, and one exclusive intent, CALCULATE. It reads nothing the user has recorded. It
   steps aside for AFFORD, DEBT and EMERGENCY_FUND.
3. The app reads the amount, the rate and the time from the question. A number that was not given comes from
   `ai/knowledge/calculators-kb.json`, and the answer says that the app filled it in.
4. The card sends typed text or a slider's stop. An answer to older numbers is hidden. Nothing is saved.
5. The template always words the sentence (RULE-CHT-ROUTE 1.3): a model could swap the amount put in and the amount
   it becomes, and the figure check cannot see that.

## Consequences

- Works in airplane mode and for a user with no data.
- The starting rates are examples. They are not market rates and must not be presented as such.
- Results are before tax and charges. The card says so.
- A new kind needs an enum member, a calculation, its words in four languages and its starting values. The
  compiler or a drift test names whatever is missing.

## Alternatives considered

- **Let the language model calculate.** Rejected: P-03.
- **A separate calculators screen.** Rejected for now: the question starts in the chat.
- **The simulator engine.** Rejected: it compares choices over the user's own debts, and its maths is internal to it.
- **Ask for every missing number first.** Rejected: an example to change is quicker than an interview.
