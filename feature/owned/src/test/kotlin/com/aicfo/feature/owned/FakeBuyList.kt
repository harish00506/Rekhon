package com.aicfo.feature.owned

import com.aicfo.core.common.AppError
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.model.Money
import com.aicfo.data.repository.BuyListEntry
import com.aicfo.data.repository.BuyListRepository
import com.aicfo.data.repository.BuyListStatus
import com.aicfo.domain.engines.purchase.InterviewAnswer
import com.aicfo.domain.engines.purchase.PaymentMethod
import com.aicfo.domain.engines.purchase.PurchaseVerdictCard
import com.aicfo.domain.engines.purchase.Urgency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Records what was added; nothing else here is this screen's to call. */
internal class FakeBuyList : BuyListRepository {
    val added = mutableListOf<Pair<String, Money>>()

    override fun observeList(): Flow<List<BuyListEntry>> = flowOf(emptyList())

    override suspend fun add(
        name: String,
        price: Money,
        method: PaymentMethod,
        monthlyEmi: Money?,
        urgency: Urgency,
        categoryId: String?,
    ): Result<String, AppError> {
        added += name to price
        return Ok("wish")
    }

    override suspend fun answer(
        itemId: String,
        answer: InterviewAnswer,
    ): Result<BuyListEntry, AppError> = error("not this screen's")

    override suspend fun setStatus(
        itemId: String,
        status: BuyListStatus,
    ): Result<Unit, AppError> = error("not this screen's")

    override suspend fun advise(itemId: String): Result<PurchaseVerdictCard, AppError> = error("not this screen's")
}
