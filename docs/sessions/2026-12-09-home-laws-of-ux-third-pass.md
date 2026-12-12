# Session: Home, Laws-of-UX third pass

**Date:** 2026-12-09 · **Branch:** dev · **Refs:** ADR-0085 (third pass), §24, P-02

## 1. Decisions this session

Reasoning in full in [ADR-0085 § Third pass](../adr/0085-the-home-screen-keeps-five-blocks-and-every-tab-holds-what-its-name-says.md).
Found by rendering Home at full height (a throwaway 6000-px Paparazzi test, deleted afterwards):
the committed baselines stop at the fold, so the lower half had not been looked at.

- Budget and recent-activity sections draw nothing while empty (Hick's law): their conditions are the
  setup checklist's, so their buttons always duplicated a checklist row.
- Each insight in a `CfoCard` (common region, proximity).
- The budget card folds its rule behind `CfoWorking` and gains "See all" (consistency).
- Hero buttons stacked full width (aesthetic-usability, Fitts).

## 2. Flow changed this session

```
Home budget card "See all" → DashboardActions.onNavigateToBudgets → Plan tab   (new entry, existing destination)
```
No other call path changed.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `feature/dashboard/.../DashboardScreen.kt` | Budget/recent sections return early when empty; budget header has "See all"; budget rule in `CfoWorking`. |
| `feature/dashboard/.../InsightFeedSection.kt` | Each insight inside a `CfoCard`. |
| `feature/dashboard/.../SafeToSpendHero.kt` | Hero buttons in a `Column`, each `fillMaxWidth`. |
| `feature/dashboard/src/main/res/values*/strings.xml` | Four empty-state strings removed (en, hi, kn, ta). |
| `feature/dashboard/src/test/.../DashboardFlowLawsTest.kt` | Empty-state test asserts each action is offered once, by the checklist; new test for the budget "See all". |
| `feature/dashboard/src/test/snapshots/images/*` | Nine Home baselines re-recorded (intended change), reviewed in English, empty and Tamil. |

Checks run: `:feature:dashboard` ktlintCheck, detekt, lintDebug, testDebugUnitTest (138/138),
verifyPaparazziDebug after re-record. Not run: SonarQube (nothing committed), on-device check
(no device attached).
