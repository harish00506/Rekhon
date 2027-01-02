package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Payday
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * The payday behind [ChatCardRepositoryTest]'s cards.
 * Why:    lets a test set what is stored and see what was saved. Changelog: 2027-01-02 — Split out of the test.
 */
internal class CardPayday : PaydayRepository {
    var status = PaydayStatus(hasSalary = true)
    var saved: Payday? = null

    override fun observePayday(): Flow<PaydayStatus> = flowOf(status)

    override suspend fun setPayday(payday: Payday): Result<Unit, AppError> {
        saved = payday
        status = PaydayStatus(hasSalary = true, payday = payday, nextIsoDate = "2026-12-31")
        return Ok(Unit)
    }
}
