package com.aicfo.feature.emergencyfund

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.data.repository.BillRepository
import com.aicfo.data.repository.StoppedBill
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * An in-memory [BillRepository] that records what it was asked (ADR-0094).
 * Why:    a test has to see which bill was stopped, make a write fail, and hold one open.
 * Result: [stopped] and [resumed] in order; [ended] is the stored list, set by the test.
 * Input: none. Changelog: 2026-12-29 — Created.
 */
internal class FakeBillRepository : BillRepository {
    val waiting = MutableStateFlow(0)
    val ended = MutableStateFlow(emptyList<StoppedBill>())
    val stopped = mutableListOf<String>()
    val resumed = mutableListOf<String>()

    /** When set, every write fails with it. */
    var failure: AppError? = null

    /** When set, a write waits for it. */
    var gate: CompletableDeferred<Unit>? = null

    override fun observeUnconfirmedCount(): Flow<Int> = waiting

    override fun observeStopped(): Flow<List<StoppedBill>> = ended

    override suspend fun stop(billId: String): Result<Unit, AppError> = write(stopped, billId)

    override suspend fun resume(billId: String): Result<Unit, AppError> = write(resumed, billId)

    /** Result: the call recorded, then the outcome a test asked for. Input: [log]; [billId]. */
    private suspend fun write(
        log: MutableList<String>,
        billId: String,
    ): Result<Unit, AppError> {
        log += billId
        gate?.await()
        return failure?.let { Err(it) } ?: Ok(Unit)
    }
}
