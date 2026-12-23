# OwnershipEngine — AI-OWN

**SRS:** §12, extended by [ADR-0090](../../../docs/adr/0090-things-you-own-repair-or-replace-and-yearly-renewals.md)  ·  **Pipeline layer:** L4  ·  **Module:** `:domain:engines:ownership`
**Version:** 1.0  ·  **Status:** active

## Why this engine exists
A headset, a fridge and a website domain all cost money at a time that could be known. AI-VEH answers
that for vehicles and AI-APP for five serviced appliances. AI-OWN covers what is left: when a thing
reaches the end of its life, whether a repair is worth its price, and when a yearly payment is due.
The "Things you own" screen, the insight feed and the forecast read it.

## Contract
```
fun interface OwnershipEngine {
    fun assess(input: OwnershipInput): Result<OwnershipOverview, AppError>
}
```
- **Input** — today (ISO), the instant (UTC millis), the items (kind, purchase date, price in paise,
  own life and warranty in months, care records, an optional repair quote) and the yearly renewals.
- **Output** — one `ItemAssessment` per item, one `RenewalAssessment` per renewal, the yearly total,
  and `provenance` citing only the rules that ran.
- **Refusals** — `AppError.Validation("ownership.…")` for a blank name, a date that does not exist, a
  life of zero, or a negative amount.

## Formula / algorithm
- **OWN-LIFE:** end of life = purchase date + life. Life is the user's own figure, or the kind's usual
  one. The last `plan_ahead_months` (6) are PLAN_AHEAD; after the end it is PAST_LIFE.
- **Set aside a month** (PLAN_AHEAD, price known) = price over the months left, rounded HALF_EVEN.
- **OWN-REPAIR:** spend = quote + repairs in the last `recent_repair_months` (12). Limit = price paid ×
  `max_repair_bps` (5000), or `late_max_repair_bps` (2500) once past its life. Over the limit →
  REPLACE, otherwise REPAIR. An active warranty → CLAIM_WARRANTY. No price → NEEDS_PRICE.
- **OWN-RENEWAL:** past the date → OVERDUE; within `due_soon_days` (30) → DUE_SOON; otherwise LATER.

## Assumptions & guardrails
- **The lives are planning estimates, not measurements.** They come from no study. The screen says
  "usually", and the user can set a life for each item.
- The price compared is the one paid, not today's price. Resale value and use are not modelled.
- An unknown price is `null`, never zero, and the answer says what is missing.
- A purchase dated after today counts as new: "today" can step back when the time zone changes. The
  repository refuses one on entry.
- It advises. Nothing is bought, booked or renewed (P-07).

## Rules / knowledge consumed
| ID / file | What it provides |
|-----------|------------------|
| OWN-LIFE (`ai/knowledge/ownership-kb.json`) | usual life per kind, planning lead |
| OWN-REPAIR | the two repair limits and the window |
| OWN-RENEWAL | how early a renewal is announced |

## Evidence shown to the user (P-02)
The age against the life used, whose figure that is, both amounts of a repair verdict, the rule in
words, and the engine and rule ids under "How is this worked out?".

## Tests
- Golden: `ownership.txt`, produced by an independent Python oracle (`ownership_oracle.py`).
- Behaviour: `OwnershipEngineTest`. Drift against the knowledge file: `OwnershipKbDriftTest`.

## Version log
| Version | Date | Change |
|---------|------|--------|
| 1.0 | 2026-12-23 | Created (ADR-0090). |
