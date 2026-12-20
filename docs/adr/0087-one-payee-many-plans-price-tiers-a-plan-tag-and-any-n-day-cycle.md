<!--
  Why:  the recurring detector's grouping and cadence model changed shape (engine 1.2, schema 35);
        CLAUDE.md §5 wants the decision recorded, and it amends ADR-0086 §6.
  What: ADR-0087 — one payee may hold several recurring series: automatic price tiers, a user plan
        tag that overrides them, and any steady N-day cycle.
  Result: a reader can see why tiers, why a tag on the row, and how decisions stay per tier.
  Changelog: 2026-12-20 — Created.
-->

# ADR-0087 — One payee, many plans: price tiers, a plan tag, and any N-day cycle

**Status:** Accepted · **Date:** 2026-12-20 · **Amends:** [ADR-0086](0086-a-payee-edit-renames-the-ledger-and-the-bank-spelling-stays-on-the-row.md) §6 · **SRS:** FR-TXN-006, §20.1 · **Rules:** P-02, P-07, P-08, DB-003, AI-ARC-006 · **Schema:** 35

## Context

The owner: "in Jio there are multiple costs and different tiers of recharges, and it is not able to
track the recurring recharge for different patterns." The detector built one group per payee and
then required every amount within 5% of one median, so a single ₹19 data add-on among ₹299
recharges rejected the whole payee: nothing was proposed. It also knew only 7, 28, 30 and 365 days,
so a 56- or 84-day plan could never be found. The owner chose both automatic splitting and a manual
tag, and any steady cycle rather than a list of named ones.

## Decision

1. **A payee splits into groups before a series is looked for.** One group per **tagged plan**, and
   one per **price tier** among untagged rows: sorted by sign then size, cut where the next amount is
   outside `amount_tolerance_pct` of the tier's first. Money in and money out never share a tier.
2. **The plan tag is the user's override, stored on the row**: `transactions.recurring_plan`
   (schema 35, nullable, additive). The edit sheet's "Recharge plan" field tags every row of the
   payee **at the same exact amount**, and a new import at that amount inherits it. A tagged group
   skips the amount test, so a plan whose price rose (₹239 → ₹299) stays one series. Kept on the row
   for the reason ADR-0086 §3 kept `merchant_raw` there: no table to wipe, archive and restore.
3. **Any steady N-day cycle** replaces 1.1's 28-day case (RULE-RECUR-DETECT 1.2, `fixed_cycle`):
   at least two gaps, every gap within 1 day of the cycle (centred on the midpoint of the shortest
   and longest gap, so 27/29 is a 28-day plan), 5–400 days, and **not** about the same day each
   month (within a day of `plusMonths(1)`), which keeps bills monthly. A steady 7 is still WEEKLY
   and 365 YEARLY. Stored as `every_<n>_days`; 1.1's `every_28_days` still reads.
4. **Decisions are per series, not per payee.** A proposal's `label` is the payee, or "payee ·
   plan" when tagged. A rule answers a proposal when its name is the label and, for a price tier,
   its amount is within the tier tolerance (`isAnsweredBy`). Rule ids gain the tier amount for an
   untagged series, so Jio's ₹299 and ₹719 rules never collide. Tagging a price whose tier rule is
   already confirmed moves that rule onto the plan's name, so the forecast never counts it twice.
   A rename keeps a rule's plan suffix.

## Consequences

- Engine 1.2, RULE-RECUR-DETECT 1.2, `rules-kb.json` 1.27.0 (every `RULEBOOK_VERSION` raised; no
  other mirrored row changed). The forecast's `Cadence.EVERY_N_DAYS` carries `everyDays`.
- A monthly bill one paisa outside its band no longer sinks its series; the odd bill becomes its own
  tier. `RecurringEngineTest` was changed to assert that.
- Untagged, a price rise splits a plan into two tiers until three payments at the new price arrive.
  The plan tag is the fix the user has for that.
- Tagging reaches one **exact** amount. Recharges that differ by a rupee (a promotional price) need
  tagging separately.
- `recurringRulesNamed` matches "payee · %" with SQL `LIKE`, so a payee name containing `_` or `%`
  can match a little more widely. Rare in payee names, so accepted.
- Not verified on a device: `migrate34To35` is written and compiles, but no emulator was available.
