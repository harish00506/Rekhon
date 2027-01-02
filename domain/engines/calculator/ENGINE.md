# Calculator engine — AI-CALC

**SRS:** §19 · **Pipeline layer:** L2 · **Module:** `:domain:engines:calculator`
**Version:** 1.0 · **Status:** active · [ADR-0099](../../../docs/adr/0099-six-calculators-in-the-chat.md)

## Why this engine exists
A question such as "a bond at 5%" has an exact answer that a language model may not work out (P-03). The chat tool
`calculate` and the calculator card both read this engine.

## Contract
```
interface CalculatorEngine {
    fun open(request: CalculatorRequest): CalculatorOpening
    fun compute(input: CalculatorInput): Result<CalculatorAnswer, AppError>
}
```
- **`open`** fills in what was not said, holds it to the limits, and counts what it filled in.
- **`compute`** returns the headline, the two parts it is made of, further figures, and every year end, with
  provenance. `Err(Validation("calculator.<field>"))` for terms outside the limits; the loan engine's own refusal
  for a loan whose instalment cannot pay it down.

## Formula
`i` is the rate of one period, `n` the number of periods. Growth factors are `BigDecimal` at `DECIMAL128`; money is
rounded once, half-even.

| Kind | Result |
|------|--------|
| Bond | interest every 6 months, rounded, `× n`, plus the amount. Price today = `c·(1−(1+y)^−n)/y + (1+y)^−n` per 1 of face value, `y` from new bonds' rate |
| Deposit | `P·(1+i)^n` with `n` whole quarters, then simple interest on the months left |
| Monthly investment | `P·((1+i)^n − 1)/i·(1+i)`, paid at the start of each month |
| Loan EMI | `LoanEngine.schedule` |
| Savings goal | `(target − saved·(1+i)^n) / ((1+i)^n − 1)·i/(1+i)`, **rounded up**, never below zero |
| Inflation | `P·(1+i)^n` a year; what today's amount buys is `P/(1+i)^n` |

At a rate of zero the closed forms divide by zero, so each has its plain sum instead.

## Assumptions & guardrails
- Before tax and charges. Returns and price rises are the user's assumption, not a forecast.
- No clock, no I/O, no randomness, and no data the user recorded.
- The largest inputs allowed still fit in a `Long` of paise.

## Rules / knowledge consumed
| ID / file | What it provides |
|-----------|------------------|
| `ai/knowledge/calculators-kb.json` `CALC-KB.method` | how often interest is paid or added |
| `CALC-KB.limits`, `CALC-KB.sliders`, `CALC-KB.start` | limits, slider stops, starting values |

## Evidence shown to the user (P-02)
The card cites `CALC-KB.method` and describes the method in one sentence; the years are one tap away.

## Tests
- Golden: 29 cases worked out period by period by `golden/calculator_oracle.py`, which shares no formula with the code.
- Property: the parts make the whole, the last year is the answer, a goal is never short, a bond's price moves the
  right way, the largest inputs do not overflow.
- Determinism, limits and refusals, slider stops, and a drift test against the knowledge file.

## Version log
| Version | Date | Change |
|---------|------|--------|
| 1.0 | 2027-01-02 | Created (ADR-0099). |
