# 2026-12-23 — Things you own, repair or replace, and yearly renewals (ADR-0090)

## 1. Decisions this session

- **The owner asked** for a list of what they own (such as a headset) with its purchase date, to be
  asked when a thing gets old whether to buy new or repair, to keep its maintenance, and to include
  yearly payments such as a website domain.
- **One register**, on the appliance tables that had no screen; renewals get their own table (schema 36).
- **New engine AI-OWN.** Its usual lives and repair limits are data, labelled planning estimates, and
  the life can be replaced for each item. AI-APP still answers the next service for its five kinds.
- **The asking uses the insight feed and the maintenance notifications**, under the existing switches.
- **Replacing goes to the buy list on the user's tap** (P-07). Nothing is bought, booked or renewed.
- `ApplianceMode` removed. The date field moved to the design system. No dependency added.

Full reasoning: [ADR-0090](../adr/0090-things-you-own-repair-or-replace-and-yearly-renewals.md).

**Known:** a domain that is also a recurring rule is counted twice in the forecast. The hi/kn/ta
strings are AI-written and need a native reader.

**Lint:** wiring AI-APP into the app brought its module under `lintDebug` for the first time, and an
intermediate `BigDecimal` named `paise` in `ApplianceMath.kt` failed MNY-001 in 17 modules. Renamed;
the arithmetic is unchanged and its golden file still passes.

## 2. Flow changed this session

```
AccountsScreen → "Things you own" → OwnedScreen → OwnershipRepository → AI-OWN + AI-APP
InsightRepository.inputOf → OwnershipSignals.household → AI-ORCH 1.1 → dashboard card · MAINTENANCE
ForecastRepository ← owned.observePredictedOutflows() → OWNED_PREDICTION
OwnedViewModel.PutOnBuyList → BuyListRepository.add
```

`FLOW.md` §2.37 is new.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `ai/knowledge/ownership-kb.json`, `ai/orchestrator/engine-registry.yaml` | AI-OWN's rows; AI-ORCH 1.1 |
| `domain/engines/ownership/` (new) | Life stage, repair or replace, renewals |
| `domain/engines/insight/…/HouseholdSignals.kt`, `HouseholdInsights.kt` (new) | Three insight types |
| `domain/engines/appliance/…/Appliances.kt` | `ApplianceMode` removed |
| `core/database/…` | Schema 36: item price, life, warranty, `care_type`, `yearly_renewal` |
| `core/designsystem/…/CfoDateField.kt` (moved) | The calendar field, shared with vehicles |
| `data/repository/…/Ownership*.kt`, `StoredOwnershipRepository.kt`, `OwnedRegister.kt` (new) | The register, its writes, signals and outflows |
| `data/repository/…/Archive*.kt`, `DemoModeRepository.kt` | Backup, restore and erase carry the new data |
| `data/repository/…/ForecastRepository.kt`, `InsightRepository.kt` | Read the register |
| `feature/owned/` (new) | The screen (en, hi, kn, ta) |
| `feature/dashboard/…`, `app/…/InsightNotifier.kt` | Words for the new cards and notifications |
| `app/…/navigation`, `app/…/di/OwnershipModule.kt`, `feature/accounts/…` | Route, wiring, Money-tab link |

**SonarQube:** 776 files, 63,459 lines, 0 open issues. It found two in this change, both fixed before
the commit: a needless dispatcher in `StoredOwnershipRepository` and an over-complex `ItemCard`.
