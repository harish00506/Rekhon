package com.aicfo.core.datastore

import androidx.datastore.core.DataStore
import app.cash.turbine.test
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.common.getOrNull
import com.aicfo.core.datastore.proto.CfoSettingsProto
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.Money
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Tests for the settings store (issue 1.9; §21.3, TIM-001).
 *
 * Why:  one of these settings is not a preference. The profile time zone is what makes "today"
 *       mean the user's today — every day boundary, month rollover and due date resolves through
 *       it (TIM-001), which is why `SystemClock` was built in issue 1.3 to read a zone provider
 *       rather than the device. So "unset" must stay distinguishable from "set to something",
 *       because proto3 cannot tell them apart on its own: an unset string reads as `""`.
 * What: defaults, round-trips, the empty-vs-unset distinction, and that changes are emitted.
 * Result: settings the Clock can be safely wired to in issue 1.10.
 * Changelog: 2026-07-25 — Created for issue 1.9.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scope = TestScope(UnconfinedTestDispatcher())
    private val clock = FakeClock()
    private lateinit var dataStore: DataStore<CfoSettingsProto>
    private lateinit var store: SettingsStore

    private fun open() {
        val file = folder.newFile("settings.pb").also { it.delete() }
        dataStore =
            CfoSettingsStorage.create(file.absolutePath, scope)
        store =
            DataStoreSettingsStore(
                dataStore,
                clock,
                TestDispatchers(UnconfinedTestDispatcher(scope.testScheduler)),
            )
    }

    /** Input: none. Output: releases the store's scope between tests. */
    @After
    fun tearDown() {
        scope.cancel()
    }

    /**
     * Input:  a fresh store.
     * Output: asserts the defaults — no zone, no currency, blur off, theme follows the system.
     *         A blur that defaulted **on** would hide every figure and look like a broken app;
     *         one that defaulted to a zone would silently misfile transactions.
     */
    @Test
    fun `a fresh store has no zone, no currency and blur off`() =
        scope.runTest {
            open()
            val settings = store.observe().first().getOrNull()!!
            assertNull("unset must stay unset so the Clock can fall back", settings.profileTimeZoneId)
            assertNull(settings.currencyCode)
            assertFalse(settings.privacyBlurEnabled)
            assertEquals(ThemeSetting.SYSTEM, settings.theme)
        }

    /**
     * Input:  each setter in turn.
     * Output: asserts every value round-trips through protobuf unchanged.
     */
    @Test
    fun `every setting round-trips`() =
        scope.runTest {
            open()
            assertWritten(store.setProfileTimeZone("Asia/Kolkata"))
            assertWritten(store.setCurrencyCode("INR"))
            assertWritten(store.setPrivacyBlurEnabled(true))
            assertWritten(store.setTheme(ThemeSetting.DARK))
            assertWritten(store.setLanguage(LanguageSetting.KANNADA))

            val settings = store.observe().first().getOrNull()!!
            assertEquals("Asia/Kolkata", settings.profileTimeZoneId)
            assertEquals("INR", settings.currencyCode)
            assertTrue(settings.privacyBlurEnabled)
            assertEquals(ThemeSetting.DARK, settings.theme)
            assertEquals(LanguageSetting.KANNADA, settings.language)
        }

    /**
     * Input:  a store nobody has told which language to speak (issue 10.8).
     * Output: asserts it follows the phone — the default that matters most in a country where the
     *         phone is usually already in the language its owner reads.
     */
    @Test
    fun `a new install follows the phone's own language`() =
        scope.runTest {
            open()

            assertEquals(LanguageSetting.SYSTEM, store.observe().first().getOrNull()!!.language)
        }

    /**
     * Input:  a stored tag this build has no strings for — a language a later build dropped, or a
     *         newer build's choice read by an older one (issue 10.8).
     * Output: asserts it reads back as "follow the phone" rather than throwing or stranding the
     *         user in a language the app cannot render.
     */
    @Test
    fun `a language this build does not ship reads as the phone's own`() =
        scope.runTest {
            open()
            dataStore.updateData { it.toBuilder().setLanguageTag("mr").build() }

            assertEquals(LanguageSetting.SYSTEM, store.observe().first().getOrNull()!!.language)
        }

    /**
     * Input:  choosing a language and then choosing to follow the phone again (issue 10.8).
     * Output: asserts "follow the phone" is storable, not just the absence of a choice — a user who
     *         picks Tamil and changes their mind must be able to get back.
     */
    @Test
    fun `following the phone again is a choice that sticks`() =
        scope.runTest {
            open()
            assertWritten(store.setLanguage(LanguageSetting.TAMIL))

            assertWritten(store.setLanguage(LanguageSetting.SYSTEM))

            assertEquals(LanguageSetting.SYSTEM, store.observe().first().getOrNull()!!.language)
        }

    /**
     * Input:  a fresh store (Rekhon redesign, ADR-0083).
     * Output: asserts no accent is stored, so the app opens in the design's default mint.
     */
    @Test
    fun `a new install has no accent and so uses the default`() =
        scope.runTest {
            open()

            assertNull(store.observe().first().getOrNull()!!.accentHex)
        }

    /**
     * Input:  an accent written, then cleared with `null`.
     * Output: asserts the hex round-trips exactly, and that clearing returns to "no accent" — the
     *         reset button in settings depends on both.
     */
    @Test
    fun `an accent round-trips and can be cleared`() =
        scope.runTest {
            open()
            assertWritten(store.setAccentHex("#6D28D9"))
            assertEquals("#6D28D9", store.observe().first().getOrNull()!!.accentHex)

            assertWritten(store.setAccentHex(null))

            assertNull(store.observe().first().getOrNull()!!.accentHex)
        }

    /**
     * Input:  a zone that is set and then cleared to the empty string.
     * Output: asserts an empty value reads back as `null`, i.e. "unset". proto3 has no null, so
     *         without this mapping the Clock would be handed `""` as a zone id and throw.
     */
    @Test
    fun `an empty value reads back as unset`() =
        scope.runTest {
            open()
            assertWritten(store.setProfileTimeZone("Europe/London"))
            assertEquals("Europe/London", store.observe().first().getOrNull()!!.profileTimeZoneId)

            assertWritten(store.setProfileTimeZone(""))
            assertNull(store.observe().first().getOrNull()!!.profileTimeZoneId)
        }

    /**
     * Input:  a collector watching while the blur toggle flips.
     * Output: asserts the change is emitted — a settings screen that only reads once would show
     *         stale state after any change made elsewhere.
     */
    @Test
    fun `changes are emitted to an active collector`() =
        scope.runTest {
            open()
            store.observe().test {
                assertFalse(awaitItem().getOrNull()!!.privacyBlurEnabled)

                assertWritten(store.setPrivacyBlurEnabled(true))
                assertTrue(awaitItem().getOrNull()!!.privacyBlurEnabled)

                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Input:  settings and a consent written to the same file.
     * Output: asserts they coexist — they share one store so a single atomic write keeps them
     *         consistent, and this proves one does not clobber the other.
     */
    @Test
    fun `settings and consents share the file without clobbering each other`() =
        scope.runTest {
            open()
            val consents =
                DataStoreConsentStore(
                    dataStore,
                    com.aicfo.core.common.FakeClock(),
                    TestDispatchers(UnconfinedTestDispatcher(scope.testScheduler)),
                )

            assertWritten(store.setCurrencyCode("INR"))
            assertWritten(consents.grant(ConsentFeature.MARKET_DATA))
            assertWritten(store.setTheme(ThemeSetting.LIGHT))

            assertEquals("INR", store.observe().first().getOrNull()!!.currencyCode)
            assertEquals(ThemeSetting.LIGHT, store.observe().first().getOrNull()!!.theme)
            assertTrue(consents.observe(ConsentFeature.MARKET_DATA).first().getOrNull()!!.granted)
        }

    /**
     * Input:  a fresh store.
     * Output: asserts nobody is onboarded by default — the flag is what sends a new install to the
     *         onboarding flow, so defaulting it the other way would skip first-run setup entirely
     *         and leave the app with no time zone.
     */
    @Test
    fun `a fresh store has not been onboarded`() =
        scope.runTest {
            open()
            val settings = store.observe().first().getOrNull()!!
            assertFalse(settings.isOnboarded)
            assertNull(settings.onboardingCompletedAtUtcMillis)
            assertNull(settings.profileDisplayName)
            assertNull(settings.quickSetup.monthlyIncome)
        }

    /**
     * Input:  a completed onboarding carrying every field (issue 2.1, FR-ONB-001/002).
     * Output: asserts the whole profile round-trips and the completion time comes from the injected
     *         clock, not the wall clock (TIM-001) — which is what makes the timestamp assertable at
     *         all.
     */
    @Test
    fun `completing onboarding writes the whole profile`() =
        scope.runTest {
            open()
            clock.setTo(FIXED_COMPLETION_MILLIS)

            assertWritten(
                store.completeOnboarding(
                    OnboardingProfile(
                        timeZoneId = "Asia/Kolkata",
                        currencyCode = "INR",
                        displayName = "Harish",
                        quickSetup =
                            QuickSetupSeeds(
                                monthlyIncome = Money(85_000_00),
                                rentOrEmi = Money(22_000_00),
                                typicalSavings = Money(15_000_00),
                            ),
                    ),
                ),
            )

            val settings = store.observe().first().getOrNull()!!
            assertTrue(settings.isOnboarded)
            assertEquals(FIXED_COMPLETION_MILLIS, settings.onboardingCompletedAtUtcMillis)
            assertEquals("Asia/Kolkata", settings.profileTimeZoneId)
            assertEquals("INR", settings.currencyCode)
            assertEquals("Harish", settings.profileDisplayName)
            assertEquals(Money(85_000_00), settings.quickSetup.monthlyIncome)
            assertEquals(Money(22_000_00), settings.quickSetup.rentOrEmi)
            assertEquals(Money(15_000_00), settings.quickSetup.typicalSavings)
        }

    /** Input: a store before and after onboarding. Output: asserts only finishing it makes the Home tour due. */
    @Test
    fun `finishing onboarding makes the home tour due, until it is closed`() =
        scope.runTest {
            open()
            assertFalse(store.observe().first().getOrNull()!!.homeTourPending)

            assertWritten(store.completeOnboarding(OnboardingProfile("Asia/Kolkata", "INR")))
            assertTrue(store.observe().first().getOrNull()!!.homeTourPending)

            assertWritten(store.setHomeTourPending(false))
            assertFalse(store.observe().first().getOrNull()!!.homeTourPending)
            assertTrue("closing the tour changes nothing else", store.observe().first().getOrNull()!!.isOnboarded)
        }

    /**
     * Input:  onboarding completed with the optional step skipped.
     * Output: asserts the seeds read back as `null`, not ₹0. Issue 2.3 seeds budgets from these, and
     *         a skipped income stored as zero would seed a budget claiming the user earns nothing.
     */
    @Test
    fun `skipping quick setup leaves the seeds unanswered rather than zero`() =
        scope.runTest {
            open()
            assertWritten(store.completeOnboarding(OnboardingProfile("Asia/Kolkata", "INR")))

            val settings = store.observe().first().getOrNull()!!
            assertTrue(settings.isOnboarded)
            assertNull(settings.quickSetup.monthlyIncome)
            assertNull(settings.quickSetup.rentOrEmi)
            assertNull(settings.quickSetup.typicalSavings)
            assertNull("a skipped name is unset, not an empty name", settings.profileDisplayName)
        }

    /**
     * Input:  a collector watching while onboarding completes.
     * Output: asserts the change is emitted, which is what lets the app move off the onboarding
     *         flow, and that the profile arrives **with** the flag rather than after it. A half
     *         write would mark the app onboarded with no time zone, and every date in the app would
     *         then silently resolve in the device zone with nothing left to ask again.
     */
    @Test
    fun `onboarding lands as one atomic change`() =
        scope.runTest {
            open()
            store.observe().test {
                assertFalse(awaitItem().getOrNull()!!.isOnboarded)

                assertWritten(store.completeOnboarding(OnboardingProfile("Europe/London", "INR")))

                val completed = awaitItem().getOrNull()!!
                assertTrue(completed.isOnboarded)
                assertEquals("Europe/London", completed.profileTimeZoneId)
                cancelAndIgnoreRemainingEvents()
            }
        }

    /**
     * Input:  a fresh store, then the demo flag turned on and off again (issue 2.4, FR-ONB-004).
     * Output: asserts it defaults to **off** and round-trips. Off by default is the only safe
     *         direction: a flag that defaulted on would show every new user fabricated money and
     *         call it theirs.
     */
    @Test
    fun `demo mode defaults to off and round-trips`() =
        scope.runTest {
            open()
            assertFalse("nobody is in a demo they never started", store.observe().first().getOrNull()!!.demoModeActive)

            assertWritten(store.setDemoModeActive(true))
            assertTrue(store.observe().first().getOrNull()!!.demoModeActive)

            assertWritten(store.setDemoModeActive(false))
            assertFalse(store.observe().first().getOrNull()!!.demoModeActive)
        }

    /**
     * Input:  a fresh store, then the SMS parser version recorded (2026-12-09).
     * Output: asserts it reads back empty first and then as written, and survives a cursor write.
     */
    @Test
    fun `the sms parser version round-trips and is independent of the cursor`() =
        scope.runTest {
            open()
            assertEquals("", store.observe().first().getOrNull()!!.smsScanEngineVersion)

            assertWritten(store.setSmsScanEngineVersion("1.1"))
            assertWritten(store.setSmsScanCursor(42L))

            val settings = store.observe().first().getOrNull()!!
            assertEquals("1.1", settings.smsScanEngineVersion)
            assertEquals(42L, settings.smsScanCursorId)
        }

    /**
     * Input:  nothing written, then a choice that differs from the default in every part.
     * Output: a fresh install reads as the rule's defaults, and the choice comes back whole (ADR-0094).
     */
    @Test
    fun `what the emergency fund covers starts at the rule's defaults and round-trips`() =
        scope.runTest {
            open()
            assertEquals(EmergencyCoverChoice(), store.observe().first().getOrNull()!!.emergencyCover)

            val choice = EmergencyCoverChoice(subscriptions = false, wants = true, investments = true)
            assertWritten(store.setEmergencyCover(choice))

            assertEquals(choice, store.observe().first().getOrNull()!!.emergencyCover)
        }

    /** Output: the demo starts from the defaults, keeps its own choice, and leaves the user's as it was. */
    @Test
    fun `an emergency-fund choice made in the demo stays in the demo`() =
        scope.runTest {
            open()
            val own = EmergencyCoverChoice(subscriptions = false, investments = true)
            assertWritten(store.setEmergencyCover(own))

            assertWritten(store.setDemoModeActive(true))
            assertEquals(EmergencyCoverChoice(), store.observe().first().getOrNull()!!.emergencyCover)
            assertWritten(store.setEmergencyCover(EmergencyCoverChoice(wants = true)))
            assertEquals(EmergencyCoverChoice(wants = true), store.observe().first().getOrNull()!!.emergencyCover)

            assertWritten(store.setDemoModeActive(false))
            assertEquals(own, store.observe().first().getOrNull()!!.emergencyCover)
        }

    /** Output: a second demo does not open on what was tried in the first. */
    @Test
    fun `a demo's emergency-fund choice is gone after it ends`() =
        scope.runTest {
            open()
            assertWritten(store.setDemoModeActive(true))
            assertWritten(store.setEmergencyCover(EmergencyCoverChoice(wants = true)))
            assertWritten(store.setDemoModeActive(false))

            assertWritten(store.setDemoModeActive(true))

            assertEquals(EmergencyCoverChoice(), store.observe().first().getOrNull()!!.emergencyCover)
        }

    /**
     * Input:  the demo flag set on a store nobody has onboarded (issue 2.4, FR-ONB-004).
     * Output: asserts **nothing else** was written — no zone, no currency, no display name, no
     *         completion flag. This is the "without creating a profile" clause of FR-ONB-004
     *         expressed as an assertion: if entering the demo ever starts marking the app onboarded,
     *         a user who exits it lands on an empty dashboard with no way back into first-run setup.
     */
    @Test
    fun `entering demo mode creates no profile`() =
        scope.runTest {
            open()
            assertWritten(store.setDemoModeActive(true))

            val settings = store.observe().first().getOrNull()!!
            assertTrue(settings.demoModeActive)
            assertFalse("the demo must not onboard anyone", settings.isOnboarded)
            assertNull(settings.onboardingCompletedAtUtcMillis)
            assertNull(settings.profileTimeZoneId)
            assertNull(settings.currencyCode)
            assertNull(settings.profileDisplayName)
            assertNull(settings.quickSetup.monthlyIncome)
        }

    /**
     * Input:  a real onboarding completed while the demo flag is on.
     * Output: asserts the two are independent — completing onboarding neither clears nor sets the
     *         demo flag. They answer different questions ("does this user exist?" vs "is the app
     *         showing fake data?"), and coupling them in the store would make the banner disappear
     *         the moment a demo user completed setup.
     */
    @Test
    fun `the demo flag and the onboarding flag are independent`() =
        scope.runTest {
            open()
            assertWritten(store.setDemoModeActive(true))
            assertWritten(store.completeOnboarding(OnboardingProfile("Asia/Kolkata", "INR")))

            val settings = store.observe().first().getOrNull()!!
            assertTrue(settings.isOnboarded)
            assertTrue(settings.demoModeActive)
        }

    private companion object {
        /** An arbitrary fixed instant — the point is that it comes from [FakeClock], not the wall. */
        const val FIXED_COMPLETION_MILLIS = 1_800_000_000_000L
    }
}
