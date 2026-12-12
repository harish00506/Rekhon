package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.flatMap
import com.aicfo.core.common.getOrNull
import com.aicfo.core.common.map
import com.aicfo.core.datastore.SettingsStore
import com.aicfo.core.model.SmsMessage
import com.aicfo.data.sms.SmsInboxReader
import com.aicfo.domain.engines.sms.SmsEngineFactory
import kotlinx.coroutines.flow.first
import java.time.Instant

/**
 * Walks the inbox from the scan cursor, and rewinds once when a newer parser is installed.
 *
 * Why:  the cursor only moves forward, so an alert a parser could not read was passed for good. On
 *       2026-12-09 that was 1,754 of the owner's 2,884 Bank of Baroda alerts: parser 1.1 can read
 *       them, but they sat behind the cursor. The owner chose to re-read **the current year**, not
 *       the whole inbox, because every SMS draft is confirmed by hand (P-07) and three years of
 *       alerts would be a queue nobody finishes. Drafts already made are not duplicated:
 *       `insertIfNew` ignores an alert whose id already has a row, whatever its status.
 *
 *       A scan also reads **every batch** now, not one: re-reading 2,314 messages at 500 a scan
 *       would take five daily runs before the year was back.
 * What: [scan] works out the starting cursor ([startCursor]) and hands batches to the caller's
 *       `record` step until the inbox runs out or [MAX_BATCHES] is reached.
 * Result: the number of drafts recorded, or the first failure.
 * Changelog: 2026-12-09 — Created.
 * Input:  [reader] — the inbox; [settings] — the cursor and the parser version that last scanned;
 *         [clock] — "the current year" in the profile zone (TIM-001).
 * Output: a scanner `RoomSmsRepository` owns.
 */
internal class SmsInboxScan(
    private val reader: SmsInboxReader,
    private val settings: SettingsStore,
    private val clock: Clock,
) {
    /**
     * Reads every unread batch and records each one.
     * Result: `Ok(drafts recorded)`, or the first read/record failure.
     * Input:  [record] — turns one batch into drafts and advances the cursor; returns how many it
     *         recorded. Output: `Result<Int, AppError>`.
     */
    suspend fun scan(record: suspend (List<SmsMessage>) -> Result<Int, AppError>): Result<Int, AppError> =
        startCursor().flatMap { cursor -> readFrom(cursor, record) }

    /**
     * The cursor to start from: the stored one, or the year's start when a newer parser is installed.
     * Why:    an empty stored version with a cursor of `0` is a fresh install, which reads everything
     *         anyway; an empty version with a cursor is an install from before the version was kept,
     *         which is exactly the upgrade this exists for. The cursor is **set** to the year's start,
     *         backward *or forward*: the owner's cursor sat at November 2023 (the old one-batch scan
     *         had only read 500 messages), so "rewind only" would have walked three years of alerts
     *         into the queue, the opposite of the "this year" they chose. Older unread alerts are
     *         skipped on purpose. The version is stored with it, so it happens once.
     * Result: `Ok(cursor)`, or a failure to look up or store it.
     * Input:  none. Output: `Result<Long, AppError>`.
     */
    suspend fun startCursor(): Result<Long, AppError> {
        val stored = settings.observe().first().getOrNull()
        val cursor = stored?.smsScanCursorId ?: 0L
        if (stored?.smsScanEngineVersion == SmsEngineFactory.VERSION) return Ok(cursor)
        val rewound = if (cursor == 0L) Ok(0L) else reader.lastIdBefore(startOfYearUtcMillis())
        return rewound.flatMap { target ->
            // The cursor is written only when the rewind moved it; the version always is.
            val moved = if (target == cursor) Ok(Unit) else settings.setSmsScanCursor(target)
            moved.flatMap { settings.setSmsScanEngineVersion(SmsEngineFactory.VERSION) }.map { target }
        }
    }

    /** Result: midnight on 1 January of the current year in the profile zone, as UTC millis. */
    private fun startOfYearUtcMillis(): Long {
        val zone = clock.zone()
        val today = Instant.ofEpochMilli(clock.nowUtcMillis()).atZone(zone).toLocalDate()
        return today.withDayOfYear(1).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    /**
     * Reads batch after batch from [cursor], recording each.
     * Result: the drafts recorded across batches; stops at a short batch, a failure or [MAX_BATCHES].
     * Input:  [cursor]; [record]. Output: `Result<Int, AppError>`.
     */
    private suspend fun readFrom(
        cursor: Long,
        record: suspend (List<SmsMessage>) -> Result<Int, AppError>,
    ): Result<Int, AppError> {
        var from = cursor
        var total = 0
        var batches = 0
        while (true) {
            val outcome =
                reader.readSince(from, SmsRepository.SCAN_BATCH)
                    .flatMap { batch -> record(batch).map { recorded -> batch to recorded } }
            if (outcome is Err) return Err(outcome.error)
            val (batch, recorded) = (outcome as Ok).value
            total += recorded
            batches++
            if (batch.size < SmsRepository.SCAN_BATCH || batches >= MAX_BATCHES) break
            from = batch.last().id
        }
        return Ok(total)
    }

    private companion object {
        /**
         * The most batches one scan reads: 20 × 500 = 10,000 messages. A bound so a decade-old
         * inbox cannot hold the worker for minutes; the cursor resumes the rest on the next scan.
         */
        const val MAX_BATCHES = 20
    }
}
