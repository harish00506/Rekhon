# RecurringEngine — FR-TXN-006

**SRS:** §5.3, §5.4, §17  ·  **Pipeline layer:** L3 (rules)  ·  **Module:** `:domain:engines:recurring`
**Version:** 1.3  ·  **Status:** active

## Why this engine exists

A user paying ₹25,000 rent on the 3rd of every month re-enters it every month, and the app — which
has every one of those rows — used to say nothing. FR-TXN-006 makes noticing that a MUST:

> *"Recurring detection MUST propose recurring series when ≥ 2 similar transactions match on
> merchant/amount/cadence; user confirms to create a Recurring Rule."*

P-03 puts the pattern-finding in deterministic math rather than in a model. Downstream, the
confirmed rules are what the cash-flow forecast (issue 9.2) projects from and what a subscription
audit would list; upstream, nothing depends on this engine, so it can be switched off without
breaking the ledger.

**It proposes only (P-07).** Nothing here writes a row, creates a rule or moves a rupee. The user
confirms or rejects, and `RecurringRepository` writes only what they said yes to.

## Contract

```
interface RecurringEngine {
    fun detect(input: RecurringInput): Result<List<RecurringSeries>, AppError>
}
```

- **Input** — `RecurringInput`:
  - `candidates: List<RecurringCandidate>` — `transactionId` (String), `merchant` (String, as
    typed), `amount` (`Money`, **signed paise**, MNY-001), `bookedOn` (ISO `yyyy-MM-dd`, TIM-002).
    The caller has already excluded soft-deleted rows, transfers and scheduled (not-yet-posted)
    rows; *which* rows count is a storage question, not this engine's.
  - `rules: RecurringRules` — the rulebook thresholds, **injected** (ADR-0005).
  - `nowUtcMillis: Long` — passed in, never read (TIM-001).
- **Output** — `List<RecurringSeries>`, ordered by normalised merchant: `merchant` (the most recent
  spelling), `cadence` (`WEEKLY | MONTHLY | MONTHLY_LAST_WORKING_DAY | YEARLY | EVERY_N_DAYS`, with `everyDays` for the last), `plan` (the user's tag, or null), `label` (payee, or "payee · plan"), `medianAmount` (`Money`, signed paise),
  `nextDueIsoDate` (ISO), `occurrences` (transaction ids, oldest first), and `provenance`
  (`engineId = recurring-detector`, `engineVersion`, `computedAtUtcMillis`, `evidence =
  [RULE-RECUR-DETECT@1.3]`, `inputWindow = first..last`, `confidenceBps`).

`Ok(emptyList())` is the normal answer for a new profile, not an error. The only `Err` is
`AppError.Unexpected` from a `bookedOn` that is not ISO — a malformed row must not crash a screen.

## Formula / algorithm

1. Drop candidates with a blank merchant — "₹250 on the 3rd" with no payee is not something a user
   can recognise, so it is not something to propose.
2. Group by `merchant.trim().lowercase()`; iterate the groups in sorted key order (P-08: the same
   rows must propose the same series in the same order).
   **1.2: split each payee** (`seriesGroups`) into one group per **tagged plan** (rows the user
   tagged with `plan`, case-insensitive; no amount test, so a price rise stays one plan) and one per
   **price tier** among untagged rows — sorted by sign then magnitude, cut wherever the next amount
   is outside `amount_tolerance_pct` of the tier's first. A ₹19 add-on between ₹299 recharges is a
   tier of its own and drops out instead of rejecting the whole payee.
3. Sort each group by `(bookedOn, transactionId)`. Reject if `size < min_occurrences`.
4. Gaps = whole days between consecutive dates. **Classify on the lower median gap**, then **verify
   every gap** against `|gap − periodDays| ≤ cadence_tolerance_days[cadence]`. Both steps are
   needed: the median alone accepts 1 Mar / 31 Mar / 30 Apr / 30 Jun as "monthly".
   **Before that, the 28-day cycle** (1.1): if every gap is `28 ± every_28_days` **and** the dates
   are not one calendar month apart, **and there are at least three occurrences**, the series is
   `EVERY_28_DAYS`. One gap of 29 days is also what a monthly subscription that came a day early
   looks like (the golden ledger's Netflix), so two recharges are still judged monthly; the third
   makes it a 28-day series. The second test is what keeps
   a bill on the 25th monthly across February, whose gap is exactly 28 days.
5. `medianAmount` = the lower median **by magnitude** (`sortedBy { abs(minor) }`). Reject unless
   every amount satisfies `|amount − median| × 100 ≤ |median| × amount_tolerance_pct` —
   cross-multiplied, so there is no division and no floating point on a money path (MNY-001).
   Ordering by magnitude rather than by the signed value is what keeps income and spending held to
   the same tolerance: the band is relative to this figure, so a signed median would have measured
   two outflows against the larger expense (a wider band) and two inflows of the same spread against
   the smaller (a narrower one), and a mirror-image ledger would have been judged differently.
   **The last working day** (1.3, ADR-0094): the **latest unbroken run** of at least three consecutive
   months, each paid on its last weekday, with no other payment inside the run and not all on one day
   number, is `MONTHLY_LAST_WORKING_DAY`. An early payment before the run does not block it. The next
   date is the last weekday of the next month. Bank holidays are not known.
6. `nextDueIsoDate` = last occurrence advanced by `plusWeeks(1)` / `plusMonths(1)` / `plusYears(1)`,
   or `plusDays(28)` for the 28-day cycle, whose validity really is a fixed number of days.
   Calendar arithmetic, **not** `plusDays(periodDays)`: 31 Jan + one month is 28 Feb, not 2 March.
7. `confidenceBps` = `10000 − worstDeviation × 10000 / (tolerance + 1)`, clamped to `0..10000`
   (MNY-002). A perfectly regular series scores 10 000; one at the monthly tolerance edge scores
   2 000.

`Cadence.periodDays` (7 / 30 / 365 / 28) is a **match target** for step 4 only. Step 6 is the only place
that projects a date, and it uses `java.time`, which understands short months and leap years.

## Assumptions & guardrails

- Money is `Long` paise in `Money`; the tolerance comparison is integer cross-multiplication through
  `Math.multiplyExact`, so an amount too large to compare fails loudly rather than wrapping into a
  false match. There is not a `Double` in the module.
- Rates are integer basis points (MNY-002); dates are ISO strings (TIM-002); the clock is passed in
  (TIM-001) — `CfoWallClockInDomain` fails the build on a wall-clock read here.
- **Cold start:** a profile with fewer than `min_occurrences` rows per merchant gets an empty list,
  and the UI renders nothing rather than an empty-state apology. A *yearly* series needs two years
  of history before it can fire, so on a real profile it proposes nothing for a long time — that is
  honest, not a bug.
- **Matching is on the normalised merchant string.** There is no merchant knowledge base;
  `NETFLIX.COM*4471` and `Netflix` are two merchants to this engine until the user renames one.
  Since 2026-12-20 a rename in the transaction sheet rewrites every row's `merchant` (keeping the
  original in `merchant_raw`), so a renamed payee's rows group as one series with no engine change.
- It produces numbers and enums, never prose (P-03) and never orders (P-07).

## Rules / knowledge consumed

| ID / file | What it provides |
|-----------|------------------|
| `RULE-RECUR-DETECT` (`ai/rules/rules-kb.json`) | `min_occurrences: 2`, `amount_tolerance_pct: 5`, `cadence_tolerance_days: {weekly: 2, monthly: 4, yearly: 10}`, `fixed_cycle: {tolerance_days: 1, min_gaps: 2, min_days: 5, max_days: 400}`, `month_end: {min_occurrences: 3}`, `salary_match: {min_pct_of_declared: 50}` (`isSameSalaryAs`: a monthly credit is the salary typed at setup when it is at least half of it; no upper limit, so a raise and net pay both match) |

Mirrored as `RecurringRules` per **ADR-0005** because nothing in the app loads `ai/` yet.
`RulebookDriftTest` fails the build if the two disagree — verified to bite by tampering with the
rulebook and watching it go red (2026-08-05).

## Evidence shown to the user (P-02)

The proposal card shows the merchant, the median amount, the cadence, and **the dates of the
occurrences that matched** — the very rows the proposal came from, not a count. `occurrences` holds
transaction ids precisely so the card can point at them. The cited rule is `RULE-RECUR-DETECT@1.3`.

## Tests

- Golden case: a frozen ten-row ledger — rent, a subscription that drifts a day, a weekly commute
  top-up, and two one-offs — proposing exactly three series.
- Refusals (the acceptance criterion's "no false positives on one-offs"): a single transaction; two
  identical amounts to *different* merchants; two charges 40 days apart; blank merchants; one
  irregular gap in an otherwise clean series.
- Boundaries, from both sides: the monthly gap tolerance at 34 and 35 days; the amount tolerance at
  50.00 and 50.01; a zero median requiring exactness; an injected `minOccurrences = 4`.
- Sign symmetry: a mirror-image ledger (every amount negated) gets the same answer, and the
  representative amount is the smaller magnitude whichever direction the money runs.
- Property tests over 300 seeded ledgers: occurrences are real, distinct and never double-counted;
  the next due date is always after the last occurrence; the median is always an amount actually
  paid; input order never changes the output.
- Determinism: shuffled and reversed input give an identical result, provenance included.
- Coverage: **100% line** (gate: engine ≥ 85%).

## Version log

| Version | Date | Change |
|---------|------|--------|
| 1.0 | 2026-08-05 | Initial implementation from SRS §5.3 (FR-TXN-006), issue 3.7. |
| 1.3 | 2026-12-28 | `MONTHLY_LAST_WORKING_DAY` for a salary paid on the last weekday, judged on the latest run of months; `isSameSalaryAs` (ADR-0094). The repository leaves out payments a stopped bill covered, up to the day it was stopped, so the same price is proposed again once later payments reach the usual minimum. |
| 1.2 | 2026-12-20 | One payee splits into tagged plans and price tiers; `EVERY_28_DAYS` becomes `EVERY_N_DAYS` — any steady 5–400-day cycle, ±1 day, centred on the midpoint of the gaps, ≥ 3 payments, not about the same day each month (RULE-RECUR-DETECT 1.2). A steady 7 stays WEEKLY and 365 YEARLY. The stored code is `every_<n>_days`, which also reads 1.1's `every_28_days`. |
| 1.1 | 2026-12-20 | `EVERY_28_DAYS` for prepaid recharges (RULE-RECUR-DETECT 1.1, tolerance 1 day). A 28-day series used to read as monthly and its next due date drifted 2–3 days a month. A monthly bill keeps its cadence across February because the day of the month does not move. |
