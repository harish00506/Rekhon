# 2026-12-21 — Reports tab redesign (ADR-0085, FR-DASH)

## 1. Decisions this session

- **Structure from references, tokens from the app.** Two Refero styles were used for layout ideas
  only: Ramp (<https://styles.refero.design/style/b38702a0-75ab-474c-9106-00b624535825>) for flat
  hairline cards, and Modern Treasury
  (<https://styles.refero.design/style/2e9b3dcb-f937-488d-891c-351c7366188f>) for ledger rows. No
  colour, font or spacing token changed, because design language v2 needs an ADR for that.
- **The page leads with what is left of the month** (`CashFlowSummary.net`, a repository figure).
  A sentence says "left over" or "more went out than came in". Under Hide amounts that wording is
  dropped, since it would reveal the sign.
- **The forecast's lowest balance is in neutral ink.** A positive balance can be below the buffer,
  so sign green would mislead.
- **Ledger rows replace the sentences and chart legends.** The plan bar now shows its amounts.

No new dependency.

## 2. Flow changed this session

None. `ReportsScreen → DashboardViewModel → DashboardUiState` is as before.

## 3. Code changed this session

| Path (`feature/dashboard`) | What it does now |
|------|------|
| `ReportsLedger.kt` (new) | `ReportCard` and `LedgerRow` |
| `ReportsPalette.kt` (new) | Series colours shared by bars and rows |
| `ReportsSections.kt` | Cash flow leads with net; plan and outcome as ledger cards |
| `StreamLoadSection.kt`, `ForecastSection.kt`, `HealthSection.kt` | Drawn as report cards |
| `ReportsCharts.kt` | Legends removed from the two split bars |
| `ReportsScreen.kt` | Tighter gap between cards |
| `res/values*/strings.xml` | Two cash-flow sentences added, forecast sentence reworded, two unused removed |
| `ReportsScreenshotTest.kt` | 200% font and overspent baselines added |

Verified: `unitTests` passes; SonarQube reports 0 open issues (710 files, 59,541 ncloc); the
module's ktlint and detekt pass. On the `CfoTest` emulator in airplane mode with sample data, the
cards showed, net equalled received less spent, Hide amounts masked the figures and dropped "Left
over", and logcat had no fatal exception.

The hi/kn/ta sentences were written by an AI and need a native reader.
