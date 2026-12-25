# 2026-12-25 — Settings became a list

Settings held every form on one page, about four screens long. It is now a list in four groups.

## 1. Decisions this session

- **Each row shows what is set now and opens its own page.** Routes, not a state inside the screen, so
  Back and process death behave as elsewhere.
- **The list never shows an amount**, only "Set" or "Not set yet".
- **Permissions live on one screen.** The second set of switches is gone. The backup permission is also on
  the backup page, which cannot work without it.
- **Fault fixed:** the monthly money boxes were filled with "₹95,000.00" inside a box that draws its own ₹.
- No dependency added.

**Known, not changed:** not tried on a device. The new hi/kn/ta strings are AI-written.

## 2. Flow changed this session

```
SettingsScreen → onOpenPage(SettingsPage) → CfoRoute.Settings<Page> → SettingsPageScreen(page)
```

`FLOW.md` is updated.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `feature/settings/…/SettingsScreen.kt`, `SettingsValues.kt` | The list, and what each row says |
| `feature/settings/…/SettingsPage.kt`, `SettingsPageScreen.kt` (new) | The five pages and their shared frame |
| `MoneySection`, `AppLockSection`, `ToggleRow`, `HideAmountsRow`, `ConsentLabels` | Split out of the old screen |
| `feature/settings/…/SettingsViewModel.kt` | Fills the money boxes with plain digits |
| `app/…/navigation/SettingsDestinations.kt` (new), `CfoRoute.kt` | One route per page |
| `core/designsystem/…/CfoNavRow.kt` | The arrow stays at the edge at a large font |

New tests are in `SettingsScreenTest`, `SettingsViewModelTest` and `SettingsScreenshotTest`.
