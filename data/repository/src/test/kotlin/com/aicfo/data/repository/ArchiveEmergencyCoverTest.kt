package com.aicfo.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.AppError
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.model.EmergencyCoverChoice
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

/**
 * What the emergency fund covers travels with the archive (ADR-0094).
 *
 * Why:  the choice lives in the settings store, which the archive does not copy, so a restored phone
 *       showed a different fund from the one that was backed up, and said nothing.
 * Result: it is carried and restored; an older file and the demo change nothing.
 * Changelog: 2026-12-29 — Created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ArchiveEmergencyCoverTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val activeProfileId = MutableStateFlow(QuickSetupRepository.DEFAULT_PROFILE_ID)
    private val settings = FakeSettingsStore()
    private lateinit var database: CfoDatabase
    private lateinit var archive: ArchiveRepository

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CfoDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        archive =
            RepositoryFactory.archive(
                database,
                FakeClock(initialMillis = Instant.parse("2026-12-29T06:00:00Z").toEpochMilli()),
                TestDispatchers(dispatcher),
                activeProfileId,
                EmptyConsentLedger,
                settings,
            )
    }

    @After
    fun tearDown() = database.close()

    /** Output: the saved choice is back after the phone's own had changed. */
    @Test
    fun `a restore brings back what the fund covers`() =
        runTest(dispatcher) {
            settings.setEmergencyCover(CHOICE)
            val json = archive.export().expectOk()
            settings.setEmergencyCover(EmergencyCoverChoice())

            archive.import(json).expectOk()

            assertEquals(CHOICE, cover())
        }

    /** Input: a file written before the choice was carried. Output: the phone keeps its own choice. */
    @Test
    fun `an older archive leaves the choice alone`() =
        runTest(dispatcher) {
            val older = JsonObject(parsed(archive.export().expectOk()) - "emergencyCover").toString()
            settings.setEmergencyCover(CHOICE)

            archive.import(older).expectOk()

            assertEquals(CHOICE, cover())
        }

    /** Output: the demo's file names no choice, and restoring it inside the demo sets none. */
    @Test
    fun `the demo's choice never enters a file`() =
        runTest(dispatcher) {
            settings.setEmergencyCover(CHOICE)
            settings.setDemoModeActive(true)
            activeProfileId.value = DemoModeRepository.DEMO_PROFILE_ID
            settings.setEmergencyCover(EmergencyCoverChoice(wants = true))

            val json = archive.export().expectOk()

            assertNull(READER.decodeFromString<CfoArchive>(json).emergencyCover)
            archive.import(json).expectOk()
            settings.setDemoModeActive(false)
            assertEquals(CHOICE, cover())
        }

    /** Result: what the settings store says now. Input: none. Output: the choice. */
    private suspend fun cover(): EmergencyCoverChoice = settings.observe().first().expectOk().emergencyCover

    /** Result: the archive as a map of its keys. Input: [json]. Output: [JsonObject]. */
    private fun parsed(json: String): JsonObject = Json.parseToJsonElement(json).jsonObject

    /** Result: the value, or a failed test naming the error. Input: the receiver. Output: [T]. */
    private fun <T> Result<T, AppError>.expectOk(): T = (this as? Ok)?.value ?: throw AssertionError("got $this")

    private companion object {
        val CHOICE = EmergencyCoverChoice(subscriptions = false, wants = true, investments = true)
        val READER = Json { ignoreUnknownKeys = true }
    }
}
