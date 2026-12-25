package com.aicfo.feature.settings

import app.cash.turbine.test
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.getOrNull
import com.aicfo.core.crypto.PinVerifier
import com.aicfo.core.datastore.AppLockSettings
import com.aicfo.core.datastore.AppLockStore
import com.aicfo.core.datastore.ConsentFeature
import com.aicfo.core.datastore.ConsentState
import com.aicfo.core.datastore.ConsentStore
import com.aicfo.core.datastore.LanguageSetting
import com.aicfo.core.datastore.OnboardingProfile
import com.aicfo.core.datastore.QuickSetupSeeds
import com.aicfo.core.datastore.SettingsSnapshot
import com.aicfo.core.datastore.SettingsStore
import com.aicfo.core.datastore.ThemeSetting
import com.aicfo.core.designsystem.theme.accent.HexColor
import com.aicfo.core.designsystem.theme.accent.HexColorError
import com.aicfo.core.model.Money
import com.aicfo.data.repository.BackupRepository
import com.aicfo.data.repository.ImportSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The settings screen's state, and the two invariants that make it worth having (FR-SET-001).
 *
 * Why:  this module exists to close a P-01 violation — the SMS consent could be granted at
 *       onboarding and never revoked, because nothing could call `ConsentStore.revoke`. So the
 *       assertions that matter here are not "the switch moved" but **"the store was told"**, and
 *       "a failed write never leaves a switch claiming a feature is off while it is still on".
 *       For a privacy control that lie is the entire risk.
 * What: consent grant and revoke reaching the store, every feature being listed, the lock's
 *       PIN-before-flag ordering, and the money plan's validation.
 * Result: the behaviour the golden rule depends on, assertable without a device.
 * Changelog: 2026-08-29 — Created for FR-SET-001.
 *   2026-09-18 — Issue 8.2: restoring a backup — the pick, the passphrase, a retry after a wrong one.
 *   2026-09-18 — Issue 8.1: the encrypted-backup flow — its consent gate, the passphrase leaving
 *   state the moment it is used, and a revocation dropping a sealed backup nobody has saved yet.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val settings = FakeSettingsStore()
    private val consents = FakeConsentStore()
    private val appLock = FakeAppLockStore()
    private val pins = FakePinVerifier()
    private val backups = FakeBackupRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // --- consents (P-01) -------------------------------------------------------------------------

    @Test
    fun `every consent feature gets a switch, including ones never touched`() =
        runTest {
            viewModel().uiState.test {
                val state = awaitItem()

                assertEquals(
                    "a consent with no switch is a consent that cannot be revoked",
                    ConsentFeature.entries.toSet(),
                    state.consents.keys,
                )
                assertTrue("absence is never consent", state.consents.values.none { it })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `revoking a consent reaches the store — the defect this module exists to close`() =
        runTest {
            consents.granted.value = setOf(ConsentFeature.SMS_PARSING)
            val vm = viewModel()

            vm.onEvent(SettingsEvent.ConsentToggled(ConsentFeature.SMS_PARSING, granted = false))

            assertTrue("revoke must reach the ledger", ConsentFeature.SMS_PARSING in consents.revoked)
            vm.uiState.test {
                assertFalse(awaitItem().consents.getValue(ConsentFeature.SMS_PARSING))
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `granting a consent reaches the store`() =
        runTest {
            val vm = viewModel()

            vm.onEvent(SettingsEvent.ConsentToggled(ConsentFeature.MARKET_DATA, granted = true))

            assertTrue(ConsentFeature.MARKET_DATA in consents.grantedCalls)
        }

    @Test
    fun `a failed revocation raises the banner and leaves the switch on`() =
        runTest {
            consents.granted.value = setOf(ConsentFeature.SMS_PARSING)
            consents.failWith = AppError.Storage("disk")
            val vm = viewModel()

            vm.onEvent(SettingsEvent.ConsentToggled(ConsentFeature.SMS_PARSING, granted = false))

            vm.uiState.test {
                val state = awaitItem()
                assertEquals("storage", state.errorCode)
                assertTrue(
                    "a switch that says off while the consent is still on is the one lie this screen must not tell",
                    state.consents.getValue(ConsentFeature.SMS_PARSING),
                )
                cancelAndIgnoreRemainingEvents()
            }
        }

    // --- the app lock (SEC-002) ------------------------------------------------------------------

    @Test
    fun `enabling the lock writes the PIN before it flips the flag`() =
        runTest {
            val vm = viewModel()
            vm.onEvent(SettingsEvent.PinChanged("2468"))

            vm.onEvent(SettingsEvent.AppLockToggled(enabled = true))

            assertEquals(listOf("setPin", "setEnabled"), pins.order + appLock.order)
            assertEquals("2468", pins.stored)
        }

    @Test
    fun `enabling the lock without a long enough PIN is refused and writes nothing`() =
        runTest {
            val vm = viewModel()
            vm.onEvent(SettingsEvent.PinChanged("12"))

            vm.onEvent(SettingsEvent.AppLockToggled(enabled = true))

            assertTrue("no PIN may be stored", pins.stored == null)
            assertFalse("and the lock must stay off", appLock.enabled.value)
            vm.uiState.test {
                assertEquals("pin", awaitItem().fieldError)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `turning the lock off clears the PIN so a re-enable cannot inherit it`() =
        runTest {
            pins.stored = "1111"
            appLock.enabled.value = true
            val vm = viewModel()

            vm.onEvent(SettingsEvent.AppLockToggled(enabled = false))

            assertFalse(appLock.enabled.value)
            assertTrue("a stale PIN left behind is a lock the user did not choose", pins.stored == null)
        }

    /**
     * Input:  the lock on, then the fingerprint switch turned on and off again.
     * Output: asserts the stored flag follows the switch and the screen reads it back from the store.
     * Changelog: 2026-12-09 — Created with the fingerprint switch.
     */
    @Test
    fun `the fingerprint switch writes the flag and the screen follows the store`() =
        runTest {
            appLock.enabled.value = true
            val vm = viewModel()

            vm.onEvent(SettingsEvent.BiometricToggled(enabled = true))
            assertTrue(appLock.biometric.value)
            assertTrue(vm.uiState.value.biometricEnabled)

            vm.onEvent(SettingsEvent.BiometricToggled(enabled = false))
            assertFalse(appLock.biometric.value)
            assertFalse(vm.uiState.value.biometricEnabled)
        }

    /**
     * Input:  a fingerprint switch whose write fails.
     * Output: asserts the banner shows and the switch stays where the store says it is.
     * Changelog: 2026-12-09 — Created with the fingerprint switch.
     */
    @Test
    fun `a failed fingerprint write raises the banner and leaves the switch off`() =
        runTest {
            appLock.enabled.value = true
            appLock.biometricFailure = AppError.Storage("IOException")
            val vm = viewModel()

            vm.onEvent(SettingsEvent.BiometricToggled(enabled = true))

            assertFalse(vm.uiState.value.biometricEnabled)
            assertTrue(vm.uiState.value.errorCode != null)
        }

    // --- the money plan ---------------------------------------------------------------------------

    @Test
    fun `saving with no income is refused as a field error, not a banner`() =
        runTest {
            val vm = viewModel()

            vm.onEvent(SettingsEvent.SaveMoneyPlan)

            vm.uiState.test {
                val state = awaitItem()
                assertEquals("monthlyIncome", state.fieldError)
                assertEquals("input the user can fix is not a failure", null, state.errorCode)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `typing an income makes the plan saveable`() =
        runTest {
            val vm = viewModel()

            vm.onEvent(SettingsEvent.MonthlyIncomeChanged("95000"))

            vm.uiState.test {
                assertTrue(awaitItem().canSaveMoney)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // --- the encrypted backup (issue 8.1; SEC-005, P-01) -------------------------------------------

    @Test
    fun `without the backup consent the only thing the section asks for is the consent`() =
        runTest {
            val vm = viewModel()
            vm.fillValidBackupForm()

            vm.uiState.test {
                val state = awaitItem()
                assertEquals(BackupBlocker.CONSENT, state.backupBlocker)
                assertFalse(state.canCreateBackup)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the blocker names the next thing to fix, in order`() =
        runTest {
            consents.granted.value = setOf(ConsentFeature.CLOUD_BACKUP)
            val vm = viewModel()

            vm.onEvent(SettingsEvent.BackupPassphraseChanged("eleven char"))
            assertEquals(BackupBlocker.TOO_SHORT, vm.uiState.value.backupBlocker)

            vm.onEvent(SettingsEvent.BackupPassphraseChanged(PASSPHRASE))
            vm.onEvent(SettingsEvent.BackupConfirmationChanged(PASSPHRASE.dropLast(1)))
            assertEquals(BackupBlocker.MISMATCH, vm.uiState.value.backupBlocker)

            vm.onEvent(SettingsEvent.BackupConfirmationChanged(PASSPHRASE))
            assertEquals(BackupBlocker.NOT_ACKNOWLEDGED, vm.uiState.value.backupBlocker)

            vm.onEvent(SettingsEvent.BackupAcknowledged(checked = true))
            assertEquals(null, vm.uiState.value.backupBlocker)
            assertTrue(vm.uiState.value.canCreateBackup)
        }

    @Test
    fun `a passphrase of exactly twelve characters is long enough`() =
        runTest {
            consents.granted.value = setOf(ConsentFeature.CLOUD_BACKUP)
            val vm = viewModel()

            vm.onEvent(SettingsEvent.BackupPassphraseChanged("twelve chars"))
            vm.onEvent(SettingsEvent.BackupConfirmationChanged("twelve chars"))
            vm.onEvent(SettingsEvent.BackupAcknowledged(checked = true))

            assertTrue(vm.uiState.value.canCreateBackup)
        }

    @Test
    fun `creating a backup hands the passphrase over and clears it from the screen state`() =
        runTest {
            consents.granted.value = setOf(ConsentFeature.CLOUD_BACKUP)
            val vm = viewModel()
            vm.fillValidBackupForm()

            vm.onEvent(SettingsEvent.CreateBackup)

            assertEquals(PASSPHRASE, backups.received.single())
            val state = vm.uiState.value
            assertEquals("", state.backup.passphraseText)
            assertEquals("", state.backup.confirmationText)
            assertFalse("the acknowledgement is asked again for the next backup", state.backup.acknowledged)
            val status = state.backup.status
            assertTrue(status is BackupStatus.ReadyToWrite)
            assertTrue((status as BackupStatus.ReadyToWrite).bytes.contentEquals(FakeBackupRepository.SEALED))
        }

    @Test
    fun `a blocked create never reaches the repository`() =
        runTest {
            val vm = viewModel()
            vm.fillValidBackupForm()

            vm.onEvent(SettingsEvent.CreateBackup)

            assertTrue(backups.received.isEmpty())
            assertEquals(BackupStatus.Idle, vm.uiState.value.backup.status)
        }

    @Test
    fun `a refused backup shows the refusal's code`() =
        runTest {
            consents.granted.value = setOf(ConsentFeature.CLOUD_BACKUP)
            backups.result = Err(AppError.Validation("backup.consent"))
            val vm = viewModel()
            vm.fillValidBackupForm()

            vm.onEvent(SettingsEvent.CreateBackup)

            assertEquals(BackupStatus.Failed("backup.consent"), vm.uiState.value.backup.status)
        }

    @Test
    fun `a crypto failure shows its error code`() =
        runTest {
            consents.granted.value = setOf(ConsentFeature.CLOUD_BACKUP)
            backups.result = Err(AppError.Crypto("backup.seal"))
            val vm = viewModel()
            vm.fillValidBackupForm()

            vm.onEvent(SettingsEvent.CreateBackup)

            assertEquals(BackupStatus.Failed("crypto"), vm.uiState.value.backup.status)
        }

    @Test
    fun `the picker's outcome is reported — written, or not`() =
        runTest {
            val vm = viewModel()

            vm.onEvent(SettingsEvent.BackupWritten(written = true))
            assertEquals(BackupStatus.Written, vm.uiState.value.backup.status)

            vm.onEvent(SettingsEvent.BackupWritten(written = false))
            assertEquals(BackupStatus.Failed("backup.writeFailed"), vm.uiState.value.backup.status)

            vm.onEvent(SettingsEvent.BackupDismissed)
            assertEquals(BackupStatus.Idle, vm.uiState.value.backup.status)
        }

    @Test
    fun `revoking the consent drops a sealed backup that has not been saved yet`() =
        runTest {
            consents.granted.value = setOf(ConsentFeature.CLOUD_BACKUP)
            val vm = viewModel()
            vm.fillValidBackupForm()
            vm.onEvent(SettingsEvent.CreateBackup)
            assertTrue(vm.uiState.value.backup.status is BackupStatus.ReadyToWrite)

            vm.onEvent(SettingsEvent.ConsentToggled(ConsentFeature.CLOUD_BACKUP, granted = false))

            assertEquals(
                "P-01: a revoked consent stops the data path, including one already half-way out",
                BackupStatus.Idle,
                vm.uiState.value.backup.status,
            )
        }

    // --- restoring a backup (issue 8.2; SEC-005) --------------------------------------------------

    @Test
    fun `picking a backup asks for its passphrase and cannot be confirmed without one`() =
        runTest {
            val vm = viewModel()

            vm.onEvent(SettingsEvent.RestoreFilePicked(PICKED))

            val restore = vm.uiState.value.restore
            assertTrue(restore.status is RestoreStatus.Picked)
            assertFalse(restore.canConfirm)
            vm.onEvent(SettingsEvent.ConfirmRestore)
            assertTrue("no passphrase, no restore", backups.restored.isEmpty())
        }

    @Test
    fun `confirming hands over the file and passphrase, clears the passphrase and reports the rows`() =
        runTest {
            val vm = viewModel()
            vm.onEvent(SettingsEvent.RestoreFilePicked(PICKED))
            vm.onEvent(SettingsEvent.RestorePassphraseChanged(PASSPHRASE))
            assertTrue(vm.uiState.value.restore.canConfirm)

            vm.onEvent(SettingsEvent.ConfirmRestore)

            val (bytes, passphrase) = backups.restored.single()
            assertTrue(bytes.contentEquals(PICKED))
            assertEquals(PASSPHRASE, passphrase)
            assertEquals("", vm.uiState.value.restore.passphraseText)
            assertEquals(RestoreStatus.Restored(rows = 42), vm.uiState.value.restore.status)
        }

    @Test
    fun `a wrong passphrase keeps the file so the user can try again`() =
        runTest {
            backups.restoreResult = Err(AppError.Crypto("backup.open"))
            val vm = viewModel()
            vm.onEvent(SettingsEvent.RestoreFilePicked(PICKED))
            vm.onEvent(SettingsEvent.RestorePassphraseChanged("the wrong one"))

            vm.onEvent(SettingsEvent.ConfirmRestore)

            val status = vm.uiState.value.restore.status
            assertTrue(status is RestoreStatus.Picked)
            status as RestoreStatus.Picked
            assertTrue(status.bytes.contentEquals(PICKED))
            assertEquals("crypto", status.failure)
            assertEquals("", vm.uiState.value.restore.passphraseText)
        }

    @Test
    fun `a refused archive reports the archive's own code`() =
        runTest {
            backups.restoreResult = Err(AppError.Validation("archive.profile"))
            val vm = viewModel()
            vm.onEvent(SettingsEvent.RestoreFilePicked(PICKED))
            vm.onEvent(SettingsEvent.RestorePassphraseChanged(PASSPHRASE))

            vm.onEvent(SettingsEvent.ConfirmRestore)

            assertEquals("archive.profile", (vm.uiState.value.restore.status as RestoreStatus.Picked).failure)
        }

    @Test
    fun `cancelling drops the file and an unreadable one says so`() =
        runTest {
            val vm = viewModel()
            vm.onEvent(SettingsEvent.RestoreFilePicked(PICKED))
            vm.onEvent(SettingsEvent.RestorePassphraseChanged(PASSPHRASE))

            vm.onEvent(SettingsEvent.CancelRestore)
            assertEquals(RestoreUiState(), vm.uiState.value.restore)

            vm.onEvent(SettingsEvent.RestoreFileUnreadable)
            assertEquals(RestoreStatus.Failed("restore.unreadable"), vm.uiState.value.restore.status)

            vm.onEvent(SettingsEvent.CancelRestore)
            assertEquals(RestoreStatus.Idle, vm.uiState.value.restore.status)
        }

    // --- fakes ------------------------------------------------------------------------------------

    /** Input: none. Output: the backup form filled so only the consent can block it. */
    private fun SettingsViewModel.fillValidBackupForm() {
        onEvent(SettingsEvent.BackupPassphraseChanged(PASSPHRASE))
        onEvent(SettingsEvent.BackupConfirmationChanged(PASSPHRASE))
        onEvent(SettingsEvent.BackupAcknowledged(checked = true))
    }

    /** Result: a ViewModel over the fakes. The money writer is null-object: its own test covers it. */
    private fun viewModel() =
        SettingsViewModel(
            settingsStore = settings,
            consentStore = consents,
            appLockStore = appLock,
            pinVerifier = pins,
            moneyPlan = NeverCalledMoneyPlanWriter,
            backupRepository = backups,
            cloudAssist = cloud,
        )

    private val cloud = FakeCloudAssist()

    @Test
    fun `Sarvam on with no key is flagged, and stops being once a key is saved`() =
        runTest {
            val model = viewModel()
            assertFalse("off needs no warning", model.uiState.value.cloudKeyMissing)

            consents.grant(ConsentFeature.CLOUD_LLM)
            assertTrue(model.uiState.value.cloudKeyMissing)

            cloud.key = "sk_abc"
            assertFalse(model.uiState.value.cloudKeyMissing)
        }

    @Test
    fun `a key not read yet is not called missing`() {
        val state = SettingsUiState(consents = mapOf(ConsentFeature.CLOUD_LLM to true), cloudKeySaved = null)

        assertFalse(state.cloudKeyMissing)
    }

    /** The field draws ₹ and commas itself; "₹95,000.00" inside it showed the sign twice. */
    @Test
    fun `the stored monthly figures fill the fields as plain digits`() =
        runTest {
            val seeds = QuickSetupSeeds(monthlyIncome = Money(95_000_00L), rentOrEmi = Money(28_000_50L))
            settings.setQuickSetupSeeds(seeds)

            val state = viewModel().uiState.value

            assertEquals("95000", state.monthlyIncomeText)
            assertEquals("28000.50", state.rentOrEmiText)
            assertEquals("never supplied stays blank", "", state.typicalSavingsText)
        }

    @Test
    fun `the language the screen offers is the one that is stored`() =
        runTest {
            // Issue 10.8: a picker that shows "System default" while the app is speaking Tamil is
            // worse than no picker — it tells the user their choice did not take.
            settings.setLanguage(LanguageSetting.TAMIL)

            val model = viewModel()

            assertEquals(LanguageSetting.TAMIL, model.uiState.value.language)
        }

    @Test
    fun `choosing a language tells the store, so it survives the app being killed`() =
        runTest {
            val model = viewModel()

            model.onEvent(SettingsEvent.LanguageChosen(LanguageSetting.HINDI))

            assertEquals(LanguageSetting.HINDI, settings.observe().first().getOrNull()!!.language)
            assertEquals(LanguageSetting.HINDI, model.uiState.value.language)
        }

    // --- Appearance (Rekhon redesign, ADR-0083) ---

    @Test
    fun `a fresh install shows mint in the field and nothing to reset`() =
        runTest {
            val model = viewModel()

            val appearance = model.uiState.value.appearance
            assertEquals("#2DD4BF", appearance.accentInput)
            assertFalse(appearance.canReset)
            assertFalse(appearance.canApply)
        }

    @Test
    fun `a typed hex is stored in canonical form when applied`() =
        runTest {
            val model = viewModel()

            model.onEvent(AppearanceEvent.AccentInputChanged("6d28d9"))
            model.onEvent(AppearanceEvent.ApplyAccent)

            assertEquals("#6D28D9", settings.observe().first().getOrNull()!!.accentHex)
            assertEquals("#6D28D9", model.uiState.value.appearance.accentInput)
            assertTrue(model.uiState.value.appearance.canReset)
        }

    @Test
    fun `typing alone does not recolour the app`() =
        runTest {
            val model = viewModel()

            model.onEvent(AppearanceEvent.AccentInputChanged("#6D28D9"))

            assertNull(settings.observe().first().getOrNull()!!.accentHex)
            assertTrue(model.uiState.value.appearance.canApply)
        }

    @Test
    fun `a malformed hex is refused with its reason and never stored`() =
        runTest {
            val model = viewModel()

            model.onEvent(AppearanceEvent.AccentInputChanged("#12345Z"))
            model.onEvent(AppearanceEvent.ApplyAccent)

            assertEquals(HexColorError.BAD_CHARACTER, model.uiState.value.appearance.accentError)
            assertNull(settings.observe().first().getOrNull()!!.accentHex)

            model.onEvent(AppearanceEvent.AccentInputChanged("#1234"))
            assertNull("the next keystroke clears the error", model.uiState.value.appearance.accentError)
            model.onEvent(AppearanceEvent.ApplyAccent)
            assertEquals(HexColorError.BAD_LENGTH, model.uiState.value.appearance.accentError)

            model.onEvent(AppearanceEvent.AccentInputChanged(""))
            model.onEvent(AppearanceEvent.ApplyAccent)
            assertEquals(HexColorError.EMPTY, model.uiState.value.appearance.accentError)
        }

    @Test
    fun `a swatch applies at once and reset returns to mint as no stored accent`() =
        runTest {
            val model = viewModel()

            model.onEvent(AppearanceEvent.AccentPresetChosen(HexColor(0x38BDF8)))
            assertEquals("#38BDF8", settings.observe().first().getOrNull()!!.accentHex)

            model.onEvent(AppearanceEvent.ResetAccent)

            assertNull(settings.observe().first().getOrNull()!!.accentHex)
            assertEquals("#2DD4BF", model.uiState.value.appearance.accentInput)
            assertFalse(model.uiState.value.appearance.canReset)
        }

    @Test
    fun `choosing mint as a swatch stores no accent, so a future default reaches the user`() =
        runTest {
            settings.setAccentHex("#6D28D9")
            val model = viewModel()

            model.onEvent(AppearanceEvent.AccentPresetChosen(HexColor(0x2DD4BF)))

            assertNull(settings.observe().first().getOrNull()!!.accentHex)
        }

    @Test
    fun `the stored accent and mode are what the card shows`() =
        runTest {
            settings.setAccentHex("#F59E0B")
            settings.setTheme(ThemeSetting.DARK)

            val model = viewModel()

            assertEquals("#F59E0B", model.uiState.value.appearance.accentInput)
            assertEquals(ThemeSetting.DARK, model.uiState.value.appearance.theme)
        }

    @Test
    fun `choosing a mode tells the store`() =
        runTest {
            val model = viewModel()

            model.onEvent(AppearanceEvent.ThemeChosen(ThemeSetting.LIGHT))

            assertEquals(ThemeSetting.LIGHT, settings.observe().first().getOrNull()!!.theme)
            assertEquals(ThemeSetting.LIGHT, model.uiState.value.appearance.theme)
        }

    // --- Hide amounts (issue 5.3, the Settings door added 2026-12-11) ---

    @Test
    fun `the hide-amounts switch starts off and shows what is stored`() =
        runTest {
            assertEquals(false, viewModel().uiState.value.appearance.hideAmounts)

            settings.setPrivacyBlurEnabled(true)

            assertEquals(true, viewModel().uiState.value.appearance.hideAmounts)
        }

    @Test
    fun `flipping the switch writes the same flag the header eye writes, both ways`() =
        runTest {
            val model = viewModel()

            model.onEvent(AppearanceEvent.HideAmountsChanged(true))
            assertEquals(true, settings.observe().first().getOrNull()!!.privacyBlurEnabled)
            assertEquals(true, model.uiState.value.appearance.hideAmounts)

            model.onEvent(AppearanceEvent.HideAmountsChanged(false))
            assertEquals(false, settings.observe().first().getOrNull()!!.privacyBlurEnabled)
            assertEquals(false, model.uiState.value.appearance.hideAmounts)
        }

    /**
     * Stands in for the money writer, which none of these tests reaches: the validation path
     * short-circuits before it is called, and its own behaviour is covered by
     * [MoneyPlanWriterTest] against the real engine.
     */
    private object NeverCalledMoneyPlanWriter : MoneyPlanWriter {
        override suspend fun save(
            incomeText: String,
            rentText: String,
            savingsText: String,
        ): Result<Unit, AppError> = error("the money writer must not be reached by these tests")
    }

    /** A settings store with nothing stored: the screen must cope with a profile that skipped setup. */
    private class FakeSettingsStore : SettingsStore {
        private val snapshot = MutableStateFlow(SettingsSnapshot())

        override fun observe(): Flow<Result<SettingsSnapshot, AppError>> = snapshot.map { Ok(it) }

        override suspend fun setProfileTimeZone(zoneId: String): Result<Unit, AppError> = Ok(Unit)

        override suspend fun setCurrencyCode(currencyCode: String): Result<Unit, AppError> = Ok(Unit)

        override suspend fun setPrivacyBlurEnabled(enabled: Boolean): Result<Unit, AppError> {
            snapshot.value = snapshot.value.copy(privacyBlurEnabled = enabled)
            return Ok(Unit)
        }

        override suspend fun setTheme(theme: ThemeSetting): Result<Unit, AppError> {
            snapshot.value = snapshot.value.copy(theme = theme)
            return Ok(Unit)
        }

        override suspend fun setLanguage(language: LanguageSetting): Result<Unit, AppError> {
            snapshot.value = snapshot.value.copy(language = language)
            return Ok(Unit)
        }

        override suspend fun setAccentHex(hex: String?): Result<Unit, AppError> {
            snapshot.value = snapshot.value.copy(accentHex = hex)
            return Ok(Unit)
        }

        override suspend fun setQuickSetupSeeds(seeds: QuickSetupSeeds): Result<Unit, AppError> {
            snapshot.value = snapshot.value.copy(quickSetup = seeds)
            return Ok(Unit)
        }

        override suspend fun completeOnboarding(profile: OnboardingProfile): Result<Unit, AppError> = Ok(Unit)

        override suspend fun setDemoModeActive(active: Boolean): Result<Unit, AppError> = Ok(Unit)

        override suspend fun setSmsScanCursor(smsId: Long): Result<Unit, AppError> = Ok(Unit)
    }

    private class FakeConsentStore : ConsentStore {
        val granted = MutableStateFlow<Set<ConsentFeature>>(emptySet())
        val revoked = mutableSetOf<ConsentFeature>()
        val grantedCalls = mutableSetOf<ConsentFeature>()
        var failWith: AppError? = null

        override fun observe(feature: ConsentFeature): Flow<Result<ConsentState, AppError>> =
            granted.map { Ok(ConsentState(granted = feature in it)) }

        override fun observeAll(): Flow<Result<Map<ConsentFeature, ConsentState>, AppError>> =
            granted.map { set -> Ok(ConsentFeature.entries.associateWith { ConsentState(granted = it in set) }) }

        override suspend fun grant(feature: ConsentFeature): Result<Unit, AppError> {
            failWith?.let { return Err(it) }
            grantedCalls += feature
            granted.value = granted.value + feature
            return Ok(Unit)
        }

        override suspend fun revoke(feature: ConsentFeature): Result<Unit, AppError> {
            failWith?.let { return Err(it) }
            revoked += feature
            granted.value = granted.value - feature
            return Ok(Unit)
        }
    }

    private class FakeAppLockStore : AppLockStore {
        val enabled = MutableStateFlow(false)
        val biometric = MutableStateFlow(false)
        var biometricFailure: AppError? = null
        val order = mutableListOf<String>()

        override fun observe(): Flow<Result<AppLockSettings, AppError>> =
            combine(enabled, biometric) { on, finger -> Ok(AppLockSettings(enabled = on, biometricEnabled = finger)) }

        override suspend fun setEnabled(enabled: Boolean): Result<Unit, AppError> {
            order += "setEnabled"
            this.enabled.value = enabled
            return Ok(Unit)
        }

        override suspend fun setBiometricEnabled(enabled: Boolean): Result<Unit, AppError> {
            biometricFailure?.let { return Err(it) }
            biometric.value = enabled
            return Ok(Unit)
        }

        override suspend fun setAutoLockTimeoutSeconds(seconds: Int): Result<Unit, AppError> = Ok(Unit)

        override suspend fun recordFailedUnlock(): Result<Unit, AppError> = Ok(Unit)

        override suspend fun clearFailedUnlocks(): Result<Unit, AppError> = Ok(Unit)
    }

    private class FakePinVerifier : PinVerifier {
        var stored: String? = null
        val order = mutableListOf<String>()

        override fun isPinSet(): Result<Boolean, AppError> = Ok(stored != null)

        override fun setPin(pin: String): Result<Unit, AppError> {
            order += "setPin"
            stored = pin
            return Ok(Unit)
        }

        override fun verify(pin: String): Result<Boolean, AppError> = Ok(pin == stored)

        override fun clearPin(): Result<Unit, AppError> {
            stored = null
            return Ok(Unit)
        }
    }

    /** Records what it was asked to seal, and answers with [result]. */
    private class FakeBackupRepository : BackupRepository {
        val received = mutableListOf<String>()
        var result: Result<ByteArray, AppError> = Ok(SEALED)

        override suspend fun create(passphrase: CharArray): Result<ByteArray, AppError> {
            received += String(passphrase)
            return result
        }

        val restored = mutableListOf<Pair<ByteArray, String>>()
        var restoreResult: Result<ImportSummary, AppError> =
            Ok(ImportSummary(rowsImported = 42, exportedAtUtcMillis = 0L))

        override suspend fun restore(
            sealed: ByteArray,
            passphrase: CharArray,
        ): Result<ImportSummary, AppError> {
            restored += sealed to String(passphrase)
            return restoreResult
        }

        companion object {
            val SEALED = byteArrayOf(0x43, 0x46, 0x4F, 0x42)
        }
    }

    private companion object {
        const val PASSPHRASE = "correct horse battery staple"
        val PICKED = byteArrayOf(0x43, 0x46, 0x4F, 0x42, 1)
    }
}
