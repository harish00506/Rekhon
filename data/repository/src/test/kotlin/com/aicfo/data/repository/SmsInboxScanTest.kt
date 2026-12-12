package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.SmsMessage
import com.aicfo.data.sms.SmsInboxReader
import com.aicfo.domain.engines.sms.SmsEngineFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/**
 * The scan cursor's walk and its once-per-parser rewind (2026-12-09).
 *
 * Why:  the owner's phone held 1,754 Bank of Baroda alerts behind the cursor that parser 1.0 could
 *       not read. These tests pin the rewind they chose (back to 1 January, once) and the batch loop
 *       that makes one scan catch up.
 * What: [SmsInboxScan] against an in-memory inbox and the settings fake.
 * Result: the rewind's target, its once-only property and the loop's stopping rules are pinned.
 * Changelog: 2026-12-09 — Created.
 */
class SmsInboxScanTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val clock = FakeClock(initialMillis = millisOn(2026, 12, 9), initialZone = zone)
    private val settings = FakeSettingsStore()
    private val reader = InboxFake()
    private val scan = SmsInboxScan(reader, settings, clock)

    /** Input: an install from before the version was kept, cursor past this year. Output: rewound. */
    @Test
    fun `an older parser's cursor rewinds to the last message before 1 January`() =
        runTest {
            reader.inbox = listOf(message(10, 2025, 12, 31), message(11, 2026, 1, 1), message(12, 2026, 6, 1))
            settings.setSmsScanCursor(12L)

            assertEquals(Ok(10L), scan.startCursor())
            assertEquals(10L, settings.observe().first().let { (it as Ok).value.smsScanCursorId })
        }

    /** Input: the rewind already done for this parser. Output: the cursor is left alone. */
    @Test
    fun `the rewind happens once per parser version`() =
        runTest {
            reader.inbox = listOf(message(10, 2025, 12, 31), message(12, 2026, 6, 1))
            settings.setSmsScanCursor(12L)
            scan.startCursor()
            settings.setSmsScanCursor(12L)
            settings.smsCursorWrites.clear()

            assertEquals(Ok(12L), scan.startCursor())
            assertTrue("no second rewind", settings.smsCursorWrites.isEmpty())
        }

    /** Input: a fresh install (cursor 0). Output: no rewind; the version is recorded. */
    @Test
    fun `a fresh install reads from the start and records the version`() =
        runTest {
            reader.inbox = listOf(message(10, 2025, 12, 31))

            assertEquals(Ok(0L), scan.startCursor())
            assertTrue(settings.smsCursorWrites.isEmpty())
            assertEquals(
                SmsEngineFactory.VERSION,
                settings.observe().first().let { (it as Ok).value.smsScanEngineVersion },
            )
        }

    /**
     * Input:  a cursor still in an earlier year (the owner's sat at November 2023).
     * Output: moved **forward** to the year's start, so the older unread alerts are skipped, as
     *         the owner chose ("this year"), rather than walked into the review queue.
     */
    @Test
    fun `a cursor in an earlier year moves forward to 1 January`() =
        runTest {
            reader.inbox = listOf(message(5, 2023, 11, 8), message(9, 2024, 6, 1), message(10, 2025, 12, 31))
            settings.setSmsScanCursor(5L)

            assertEquals(Ok(10L), scan.startCursor())
        }

    /** Input: three full batches and a short one. Output: one scan reads all four. */
    @Test
    fun `one scan reads every batch until the inbox runs out`() =
        runTest {
            reader.inbox = (1L..(SmsRepository.SCAN_BATCH * 3L + 7)).map { message(it, 2026, 2, 1) }
            val seen = mutableListOf<Int>()

            val result = scan.scan { batch -> Ok(batch.size).also { seen += batch.size } }

            assertEquals(listOf(500, 500, 500, 7), seen)
            assertEquals(Ok(1_507), result)
        }

    /** Input: a read that fails. Output: the failure, not a partial count. */
    @Test
    fun `a failed read stops the scan with the failure`() =
        runTest {
            reader.failure = AppError.Unexpected("SecurityException")

            assertTrue(scan.scan { Ok(it.size) } is Err)
        }

    /** Input: a record step that fails. Output: the failure, and no further batch is read. */
    @Test
    fun `a failed record stops the scan`() =
        runTest {
            reader.inbox = (1L..(SmsRepository.SCAN_BATCH * 2L)).map { message(it, 2026, 2, 1) }
            var calls = 0

            val result =
                scan.scan {
                    calls++
                    Err(AppError.Storage("disk"))
                }

            assertTrue(result is Err)
            assertEquals(1, calls)
        }

    private fun millisOn(
        year: Int,
        month: Int,
        day: Int,
    ): Long = LocalDate.of(year, month, day).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    private fun message(
        id: Long,
        year: Int,
        month: Int,
        day: Int,
    ) = SmsMessage(id = id, sender = "VM-BOBTXN", body = "-", receivedAtUtcMillis = millisOn(year, month, day))

    /** An inbox in memory, ordered by id as the provider returns it. */
    private class InboxFake : SmsInboxReader {
        var inbox: List<SmsMessage> = emptyList()
        var failure: AppError? = null

        override fun canRead(): Boolean = true

        override suspend fun readSince(
            afterId: Long,
            limit: Int,
        ): Result<List<SmsMessage>, AppError> =
            failure?.let { Err(it) } ?: Ok(inbox.filter { it.id > afterId }.sortedBy { it.id }.take(limit))

        override suspend fun lastIdBefore(utcMillis: Long): Result<Long, AppError> =
            Ok(inbox.filter { it.receivedAtUtcMillis < utcMillis }.maxOfOrNull { it.id } ?: 0L)
    }
}
