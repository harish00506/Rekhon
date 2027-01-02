package com.aicfo.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aicfo.core.common.FakeClock
import com.aicfo.core.common.FakeIdGenerator
import com.aicfo.core.common.Ok
import com.aicfo.core.common.TestDispatchers
import com.aicfo.core.database.CfoDatabase
import com.aicfo.core.model.AccountType
import com.aicfo.core.model.AssetClass
import com.aicfo.core.model.Money
import com.aicfo.core.model.PriceKey
import com.aicfo.domain.engines.investment.InvestmentEngineFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * An edited investment keeps the key its price is looked up by (issue 6.5, §11).
 * Why:    the editor does not show the key, so an edit used to erase it. Changelog: 2027-01-02 — Created.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HoldingPriceKeyTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val database =
        Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CfoDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    @After
    fun tearDown() = database.close()

    @Test
    fun `renaming an investment keeps its price key`() =
        runTest(dispatcher) {
            val ids = FakeIdGenerator()
            val dispatchers = TestDispatchers(dispatcher)
            val profile = flowOf("local")
            val accounts = RepositoryFactory.accounts(database, FakeClock(), ids, dispatchers, profile)
            val engine = InvestmentEngineFactory.create()
            val holdings = RepositoryFactory.investments(database, engine, FakeClock(), ids, dispatchers, profile)
            val broker =
                AccountDraft("Broker", AccountType.INVESTMENT, openingBalance = Money.ZERO, currencyCode = "INR")
            val accountId = (accounts.create(broker) as Ok).value.id
            val draft = HoldingDraft(accountId, "Fund", AssetClass.EQUITY, priceKey = PriceKey("amfi:122639"))
            val id = (holdings.saveHolding(draft, null) as Ok).value

            holdings.saveHolding(draft.copy(name = "Renamed", priceKey = null), id)

            val stored = (holdings.find(id) as Ok).value
            assertEquals("Renamed" to PriceKey("amfi:122639"), stored?.name to stored?.priceKey)
        }
}
