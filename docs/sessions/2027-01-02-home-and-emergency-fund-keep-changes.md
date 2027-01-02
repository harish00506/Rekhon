# 2027-01-02 — Home and the emergency fund keep changes

The last two screens of the check that began with [payments](2027-01-02-payments-are-recorded-once.md). Each fault has a
test that failed before the fix. Stopping a bill and counting it again were already safe.

## Decisions this session

- **Each emergency-fund switch stores only its own part** (`EmergencyFundRepository.countPart`), over saving all three as
  the screen showed them: a second switch, moved before the fund was worked out again, undid the first. The chat card
  still saves its whole choice, because it has one Save button.
- **A card is read and written back in one transaction when Home refreshes.** One dismissed in between came back.
- **"No rent waiting" is not a failure** on the rent card: it is a second tap on an answer already stored.
- **Backup and restore run one at a time**, and their buttons are off meanwhile. Two exports opened two file pickers.
- **A backup file left empty is reported as failed.** When Android closed the app behind the file picker, the file was
  created with nothing in it and nothing was said.
- **Turning the phone no longer opens a second file picker.**
- **The encrypted backup in Settings had both file faults too**, so saving a file is now one shared component,
  `SaveNewFile`, over two copies of the fix.
- **A chosen file that cannot be read says so**; it was met with silence.
- No schema change, no new dependency.

## Flow changed this session

```
Emergency switch → EmergencyFundViewModel.countPart() → countPart() → stored choice read, one part changed, written
Back up → Working (nothing else starts) → ReadyToWrite → file picker once → written, or reported as failed
```

## Code changed this session

| Path | What it does now |
|------|------------------|
| `data/repository/…/EmergencyFundRepository.kt` | `countPart`, one change at a time |
| `data/repository/…/InsightRepository.kt` | a refresh cannot undo a dismissal |
| `feature/emergencyfund/…` | a switch sends its own part |
| `feature/dashboard/…/DashboardViewModel.kt`, `ArchiveSection.kt` | one backup or restore; every outcome said |
| `core/designsystem/…/SaveNewFile.kt` | asks where, writes, says how it ended |
| `feature/settings/…/BackupSection.kt` | uses it |
| `feature/dashboard/…/RentCardViewModel.kt` | no false failure |
