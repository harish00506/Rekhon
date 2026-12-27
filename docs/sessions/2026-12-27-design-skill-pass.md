# 2026-12-27 — A design pass over every screen

Every screen was checked against the repository's own design rules, helped by three public design guides
(Impeccable, Emil Kowalski's, Apple Design). Where they disagreed with this repository, this repository won.

## 1. Decisions this session

- **Look and behaviour stay; faults go.** No new palette, typeface, screen or dependency.
- **A figure is never cut.** `CfoHeadlineAmountText` sets an amount smaller before it runs off its card.
- **One answer each for long labels and chips**, `CfoLabelledField` and `CfoChipLabel`, over the separate
  fixes several features had made.
- **A waiting step is not faded.** Its muted text computed at 2.88:1 on light, under the 4.5:1 floor. The
  lock and the status word already say it.
- **Health pillars are out of 10,000**, as `HealthScoreEngine` returns them. Home drew them out of 1,000.
- **A one-row widget shows safe-to-spend alone.** Two figures did not fit, and the second was cut.
- **Keyboard space is each screen's job**, by `imePadding()` before `verticalScroll`. The tab bar's height is
  consumed around the graph, so a tab root does not add it twice.
- No dependency added.

**Known, not changed:** Home, Add transaction, the assistant, Accounts and Settings were driven on an API 34
emulator, in airplane mode from Add transaction on. TalkBack, goal dragging and the widget were not. A hidden amount inside a sentence is still read out as its mask characters.
The holding editor's Back drops typed purchases without asking. Bad units reuse the amount error.

## 2. Flow changed this session

No data flow changed. On a tab root: `CfoTabChrome height → consumeWindowInsets → screen imePadding()`.
In the widget: `SizeMode.Exact → LocalSize → WidgetLayout → one figure or two`.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `core/designsystem/…/CfoLabelledField.kt`, `CfoChipLabel.kt` (new) | A label above its box at a large font; a chip's words |
| `core/designsystem/…/CfoAmountText.kt` | Fits a headline amount to its width |
| `core/designsystem/…/{Components,CfoAccentButtons,CfoStatTile,CfoTimelineStep,CfoPinPad,CfoPinField,CfoAmountField}.kt` | Centred wrapped labels, equal tiles, no faded step, digit count announced |
| `app/…/MainActivity.kt`, `lock/LockScreen.kt` | Keyboard gap on tab roots; PIN errors announced |
| `feature/dashboard`, `widget/…/WidgetLayout.kt` (new) | Pillar scale, spoken amounts, refresh indicator, widget sizes |
| `feature/accounts/…` | Whole balances, stacked field pairs, the holding editor names each field's problem |
| `feature/transactions/…` | Day totals read aloud, selected rows ticked, sheets scroll |
| `feature/{advisor,chat,owned,vehicle}` | Wrapping chips and buttons, chat progress and failure, neutral score bar |
| `feature/{budgets,goals,emergencyfund,categories}` | Editors scroll into view, status pills, no ring for an unknown figure |
| `feature/{onboarding,settings,tax}` | Red restore button, errors beside their field, amounts stack |
