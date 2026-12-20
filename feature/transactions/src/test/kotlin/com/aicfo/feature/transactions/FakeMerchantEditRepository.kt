package com.aicfo.feature.transactions

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.data.repository.MerchantEdit
import com.aicfo.data.repository.MerchantEditRepository

/**
 * An in-memory [MerchantEditRepository] for the edit sheet's ViewModel tests (FR-TXN-005).
 * Why:  the SQL is proven in `MerchantEditRepositoryTest`; these tests check what the ViewModel
 *       asks for, so the fake records each edit rather than applying it.
 * Result: every ViewModel branch, error paths included, is reachable without a database.
 * Changelog: 2026-12-20 — Created.
 * Input: [count] — what [countSameName] answers; [failWith] — when set, [apply] fails with it.
 * Output: a fake repository.
 */
internal class FakeMerchantEditRepository(
    var count: Int = 1,
    var failWith: AppError? = null,
) : MerchantEditRepository {
    /** Every edit passed to [apply], in order. */
    val applied: MutableList<MerchantEdit> = mutableListOf()

    override suspend fun countSameName(transactionId: String): Result<Int, AppError> = Ok(count)

    override suspend fun apply(edit: MerchantEdit): Result<Int, AppError> {
        applied += edit
        return failWith?.let { Err(it) } ?: Ok(count)
    }
}
