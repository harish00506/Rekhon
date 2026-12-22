package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result

/**
 * Writes the cloud calls made during a chat turn to the audit log (ADR-0088; CHT-005).
 *
 * Why:  the cloud call happens inside the verbaliser, which is synchronous and cannot write to
 *       Room. The chat repository is suspend and can, so it flushes this log after each turn.
 *       A seam of its own, with a no-op [NONE], keeps the chat repository's existing constructor
 *       working for builds and tests that have no cloud model.
 * Result: every prompt that left the phone becomes one `CLOUD_LLM_CALL` audit row.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 */
fun interface CloudCallLog {
    /**
     * Records the calls made since the last flush.
     * Result: `Ok` once written; the calls stay pending on failure and are retried next turn.
     * Input: none. Output: `Result<Unit, AppError>`. Changelog: 2026-12-22 — Created.
     */
    suspend fun flush(): Result<Unit, AppError>

    companion object {
        /** No cloud model, so nothing to record. */
        val NONE: CloudCallLog = CloudCallLog { Ok(Unit) }
    }
}
