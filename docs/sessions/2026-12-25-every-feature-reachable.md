# 2026-12-25 — Is every feature visible in the UI?

All 29 destinations were already reachable. Five gaps were fixed.

## 1. Decisions this session

- **A notification opens the screen it is about.** `OpenTarget` is a closed list of intent actions.
  Not extras: Android merges pending intents that differ only in extras. Not URLs: `MainActivity` is
  exported, and a closed list keeps other apps from reaching an arbitrary route.
- **The target is pushed on top** of the current screen, so a half-filled form is one Back away.
- **The widget still opens Home**, where its figure is explained, but now does so every time.
- **Unread debts are not "no debts".** When the read fails, the simulators hide both cards.
- No dependency added.

**Known, not changed:** the insurance, household and business features are switched off; no price server
is configured, so market prices never update; past import batches have no screen. The hi/kn/ta strings
are AI-written and need a native reader. Not tried on a device: notification and widget taps, above all
from a locked app.

## 2. Flow changed this session

```
notification / widget tap → MainActivity.onCreate | onNewIntent → OpenTargetViewModel.request(action)
  → AppLockGate → OpenRequestedScreen → navigate(target), cleared after 1 s on screen
```

`FLOW.md` §1 is updated.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `app/…/navigation/OpenTarget.kt`, `OpenTargetViewModel.kt`, `OpenRequestedScreen.kt` (new) | Which screen a tap may open; holds it until the lock opens; opens it once |
| `app/…/notification/OpenAppIntent.kt` (new), three notifiers | One tap intent, replacing three copies |
| `widget/…/CfoWidget.kt` | The tap asks for Home |
| `app/…/navigation/QuickActionsSheet.kt` | "Add from bank messages" |
| `feature/settings/…/SettingsLinkRows.kt` (was `DataExportRow.kt`) | Categories row |
| `feature/advisor/…/SimulatorFailure.kt` (new), `Simulators*.kt` | A failure is shown beside its button |
| `feature/market/…/OpportunityScreen.kt` | A failed read is shown |

New tests: `OpenRequestedScreenTest`, `MoneyAlertTargetTest`, `OpenHomeIntentTest`, and cases in the
existing test files.
