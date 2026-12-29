package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/**
 * A [BillRepository] whose waiting count a test can change; it stops nothing.
 * Input: none. Output: the fake. Changelog: 2026-12-29 — Created for the chat's cards and tools.
 */
internal class FakeBills : BillRepository {
    /** How many payments look recurring and are not confirmed. */
    val unconfirmed = MutableStateFlow(0)

    override fun observeUnconfirmedCount(): Flow<Int> = unconfirmed

    override suspend fun stop(billId: String): Result<Unit, AppError> = Ok(Unit)

    override suspend fun resume(billId: String): Result<Unit, AppError> = Ok(Unit)

    override fun observeStopped(): Flow<List<StoppedBill>> = flowOf(emptyList())
}
