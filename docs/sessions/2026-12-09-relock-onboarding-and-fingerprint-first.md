# 2026-12-09 — Onboarding reappeared after unlock; fingerprint first, PIN behind it

Follows [2026-12-08](2026-12-08-vehicles-edit-and-laws-of-ux.md). The owner installed the debug
build on a Redmi Note 12 (Android 15) and reported two things: after "logging in again" the app
asked them to fill in the first-run form again, and they wanted the app to open with a fingerprint
when the phone has one, with the PIN as the fallback.

## Decisions this session

### Why onboarding came back after an unlock

The device data ruled out lost settings. `cfo_settings.pb` held
`onboarding_completed_at_utc_millis` (12:31:35), and the process log showed one process from 12:20
to 12:33. The cause is in how the lock and the start destination interact:

- `MainViewModel` read the onboarding flag **once**, in `init`, and kept the answer in
  `startDestination`. It is activity-scoped, so it outlives the graph.
- `AppLockGate` composes its content only while unlocked. Locking removes the whole graph, and
  unlocking builds a new `NavHost` from `startDestination`.
- If the process started before onboarding finished, that value was `Onboarding`. Every unlock
  afterwards rebuilt the graph on the welcome screen until the process died.

**Fix:** `MainViewModel.refreshStartDestination()` sets the value to `null` (the blank surface, as at
cold start) and re-reads the flags through the same `decideStartDestination()` the cold start uses.
`RereadStartWhenLocked` in `MainActivity` calls it from `onDispose` of a `DisposableEffect` inside
the gate, which runs when the lock hides the content. A configuration change is skipped
(`isChangingConfigurations`), because the destination still holds and the saved back stack should be
restored.

Rejected alternatives:
- **Collecting the flag continuously.** The class note already explains why: the graph would be
  rebuilt the instant onboarding completed, mid-navigation.
- **Keeping the graph composed under the lock.** That breaks SEC-002's "nothing behind the lock is
  composed" rule, which `CoreModule.provideDatabase` depends on.

**Not fixed:** a lock *during* onboarding still restarts onboarding at its first step, because the
step state lives in the graph that is torn down. That is a larger change, and the owner was told.

### Fingerprint first

The pieces existed: `BiometricPrompt` with class-3 only, a lock-screen button, and
`AppLockSettings.biometricEnabled`. But **nothing ever wrote the flag**, so `canUseBiometric` was
always false and the button never appeared.

- **The lock screen opens the prompt by itself** (`FingerprintFirst`, a `LaunchedEffect` keyed on
  `canUseBiometric`). It fires once per lock screen, including when availability is reported a
  frame late, and not again after a dismissal, because the key has not changed. The PIN pad is
  already drawn behind the prompt.
- **A dismissal is no longer a failed attempt.** The old note counted a dismissed prompt as a
  failure. With the prompt opening itself, "Use PIN" is the normal way to reach the PIN, so counting
  it would walk a PIN user into the lockout. Dismissing grants nothing, since the PIN still guards
  the app. `ERROR_NEGATIVE_BUTTON`, `ERROR_USER_CANCELED` and `ERROR_CANCELED` are ignored; every
  other error still counts.
- **Who turns it on:** `AppLockSetup.apply` (a new lock during onboarding), after the PIN and the
  lock flag. On a phone without a class-3 sensor the flag changes nothing. Settings → App lock also
  gets a switch, shown while the lock is on. It is not flipped optimistically; it follows the store,
  like the consent switches.
- Existing installs keep the flag off until the owner flips the switch. That was chosen over
  inferring "never chose" from `false`, because once the switch exists, `false` also means "turned
  off".

### Delivery

The 206 MB debug APK was too large for the usual phone channels. It was served through a
Cloudflare quick tunnel and then copied over MTP, and the Xiaomi file-manager install failed with a
bare "App not installed". `adb install` over USB succeeded. Xiaomi needs "Install via USB" and a
confirmation on the screen each time; with the screen asleep the install fails with
`INSTALL_FAILED_USER_RESTRICTED`.

## Flow changed this session

```
AppLockGate (unlocked → locked)
  └─ content disposed → RereadStartWhenLocked.onDispose
       └─ !isChangingConfigurations → MainViewModel.refreshStartDestination()
            └─ startDestination = null → decideStartDestination() → Dashboard | Onboarding
AppLockGate (locked → unlocked) → AppContent(startDestination) → new CfoNavHost

AppLockGate LOCKED ∧ canUseBiometric → FingerprintFirst → BiometricPrompt
  ├─ succeeded            → AppLockEvent.BiometricSucceeded → unlock
  ├─ dismissed / Use PIN  → (nothing) → PIN pad
  └─ other error          → AppLockEvent.BiometricFailed → recordFailure

Onboarding finish → AppLockSetup.apply → setPin → setEnabled(true) → setBiometricEnabled(true)
Settings → App lock switch → SettingsEvent.BiometricToggled → appLockStore.setBiometricEnabled
```

## Code changed this session

| Path | What it does now |
|------|------------------|
| `app/src/main/kotlin/com/aicfo/app/MainViewModel.kt` | `decideStartDestination()` shared by cold start and the new `refreshStartDestination()` |
| `app/src/main/kotlin/com/aicfo/app/MainActivity.kt` | `RereadStartWhenLocked` asks for the re-read when the lock hides the graph |
| `app/src/main/kotlin/com/aicfo/app/lock/AppLockGate.kt` | `FingerprintFirst` opens the prompt by itself; dismissals (`DISMISSALS`) are not failures |
| `feature/onboarding/src/main/kotlin/com/aicfo/feature/onboarding/AppLockSetup.kt` | a new lock also enables fingerprint unlock |
| `feature/settings/src/main/kotlin/com/aicfo/feature/settings/SettingsUiState.kt` | `biometricEnabled`, `SettingsEvent.BiometricToggled` |
| `feature/settings/src/main/kotlin/com/aicfo/feature/settings/SettingsViewModel.kt` | observes the flag; `toggleBiometric` writes it |
| `feature/settings/src/main/kotlin/com/aicfo/feature/settings/SettingsScreen.kt` | the fingerprint switch under the lock switch, while the lock is on |
| `feature/settings/src/main/res/values{,-hi,-kn,-ta}/strings.xml` | `settings_biometric_toggle` |
| `app/src/test/kotlin/com/aicfo/app/MainViewModelTest.kt` | 3 re-read tests: after onboarding, before it, unreadable store |
| `feature/settings/src/test/kotlin/com/aicfo/feature/settings/SettingsViewModelTest.kt` | the switch writes the flag and follows the store; a failed write raises the banner |
| `feature/onboarding/src/test/kotlin/com/aicfo/feature/onboarding/{FakeStores,OnboardingViewModelTest}.kt` | a new lock enables fingerprint unlock |
