# 2027-01-02 — Vehicles keep what you save

Reported as "the vehicles data is not saving properly".

## Decisions this session

- **A renewal is part of the history.** It was stored but shown nowhere, so it looked lost. It is now a
  `VehicleRecord`, can be edited and deleted, and the form opens on the date and price on file. Before, saving again
  without a price erased the price.
- **A saved or cancelled form goes back to today.** It used to keep the date of the row just corrected. There is one
  reading per day, so the next reading replaced the corrected one.
- **A correction onto another reading's day is refused**, over replacing that reading: the other row was deleted
  without a word. Recording a new reading for a day that has one still corrects it, as before.
- **Saves run one at a time.** A second tap waits, finds the form cleared and does nothing. This was chosen over
  disabling the button, which flickers on every save.
- **Figures have a length limit** (7 digits of km, 9 of rupees). A longer one crashed the app or was saved as ₹0.
- **What is typed belongs to one vehicle**, and no record can be dated after today.
- **A correction keeps the service's note and the day it was first recorded.**
- No schema change, no new dependency.

## Flow changed this session

```
VehicleLog → SetRenewal → VehicleRepository.setRenewal() → findRenewal() → same row id → upsertRenewal()
observeVehicles() → VehicleRows.records(readings, services, renewals) → VehicleHistory (⋮ Edit, Delete)
Save (any form) → VehiclesViewModel.write() → Mutex → block(state now) → blankReading / blankService
```

## Code changed this session

| Path | What it does now |
|------|------------------|
| `core/database/…/dao/Daos.kt` | `VehicleDao`: find a reading, service or renewal; soft-delete a renewal |
| `data/repository/…/VehicleRepository.kt`, `VehicleRecord.kt`, `VehicleRows.kt` | renewals in the history; corrections keep what they do not change; refusals named |
| `feature/vehicle/…/VehiclesFormReducer.kt`, `VehicleLogForms.kt`, `VehiclesUiState.kt`, `VehiclesViewModel.kt` | the form rules above; one write at a time |
| `feature/vehicle/…/VehicleLog.kt`, `VehicleFields.kt`, `VehicleSentences.kt`, `VehiclesScreen.kt` and strings | the renewal row, no future dates, why Save is off, the same-day message |
