<!--
  Why:  CLAUDE.md §5 — a new engine, a new table, and §12 extended past vehicles and appliances.
  What: ADR-0090 — one register of owned things and yearly renewals, with repair-or-replace advice.
  Result: a reader can see where the lives and limits come from, and what the app will not claim.
  Changelog: 2026-12-23 — Created.
-->

# ADR-0090 — Things you own: repair or replace, and yearly renewals

**Status:** Accepted · **Date:** 2026-12-23 · **Extends:** [ADR-0070](0070-appliances-are-a-sibling-of-ai-veh-and-the-running-cost-is-the-new-number.md), [ADR-0046](0046-orchestrator-ranks-published-results-and-persists-the-feed.md) · **SRS:** §12, §7.2, §9, §13.3, §17.1 · **Rules:** P-01, P-02, P-03, P-07, P-08, MNY-001, TIM-001, TIM-002 · **Rule rows:** OWN-LIFE, OWN-REPAIR, OWN-RENEWAL v1.0

## Context

The owner asked for a list of the things they have, such as a headset, with when each was bought; to
be asked, when one gets old, whether to buy a new one or repair it; to keep its maintenance; and to
include yearly payments such as a website domain.

The appliance tables (schema 31) and AI-APP existed with no screen, behind `ApplianceMode`, which was
always off. AI-APP knows five serviced appliances. It has no idea of a headset, of an item's life, or
of a repair's worth.

## Decision

1. **One register.** A headset and an AC are the same row in `appliance`, which gains a price, a life
   and a warranty; `appliance_service` gains `care_type` (SERVICE or REPAIR). A yearly renewal has no
   purchase and no age, so it gets its own table, `yearly_renewal`. Schema **36**.
2. **A new engine, AI-OWN**, for life, repair-or-replace and renewals. AI-APP still gives the next
   service for its five kinds. A repair does not reset the service clock.
3. **The figures are data** (`ai/knowledge/ownership-kb.json`): a usual life per kind, a repair limit
   of half the price paid (a quarter once past its life), 30 days' notice of a renewal. **The lives
   are planning estimates from no study.** The screen says "usually" and each can be replaced.
4. **The app asks through what it already has.** Three insight types (AI-ORCH 1.1): RENEWAL_DUE
   (warning), ITEM_SERVICE_DUE and ITEM_PAST_LIFE (info). They are the first senders on §17.1's
   maintenance channel, under its existing switch, quiet hours and daily limit. The body carries the
   date, never the price. A renewal that passes unmarked is announced once more.
5. **Replacing goes through the buy list.** "Put a new one on my buy list" adds it at the price last
   paid, and the Purchase Advisor judges it there. Nothing is bought, booked or renewed (P-07).
6. **Services and priced renewals join the forecast** as `OWNED_PREDICTION`, as vehicles do.
7. **`ApplianceMode` is removed.** It held back a surface that now exists.
8. The calendar date field moves from `:feature:vehicle` to the design system as `CfoDateField`.

## Consequences

- Everything works offline; nothing here uses the network or a new permission.
- The backup, the restore and the erase carry the new table and columns. A backup made by an older
  version restores with them empty.
- **Known limit:** a domain that is also a recurring rule in the ledger is counted twice in the
  forecast. The app cannot tell that they are the same payment.
- Consumables and running cost (AI-APP) are still not on a screen.

## Alternatives rejected

- **A separate table for gadgets:** two lists of the same thing, and two backups to keep right.
- **Storing a domain as a recurring transaction:** it would be posted to the ledger as spending on the
  day, whether or not the user renewed it.
- **Today's price of a new one, looked up online:** a network call on a core path (P-01, P-04).
