package com.nomoney.android.mcp

import android.app.Application
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.android.feedback.fixtures.FakeAccountRepository
import com.nomoney.android.feedback.fixtures.FakeCategoryRepository
import com.nomoney.android.feedback.fixtures.FakeLedgerEntryRepository
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.domain.BalanceService
import com.nomoney.ledger.usecase.CreateTransactionUseCase
import com.nomoney.money.BaseCurrencyConfig
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.reporting.domain.ProfitAndLossService
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class McpRemoteClientTest {
    @Test
    fun originRejectsCleartextRedirectTargetsAndCredentials() {
        assertEquals("https://private.chatgpt.site", McpRemoteClient.validateOrigin("https://private.chatgpt.site/"))
        listOf("http://private.chatgpt.site", "https://private.chatgpt.site.evil.test", "https://private.chatgpt.site/path",
            "https://user@private.chatgpt.site", "https://private.chatgpt.site:443").forEach {
            assertTrue(runCatching { McpRemoteClient.validateOrigin(it) }.isFailure)
        }
    }

    @Test
    fun demoBalanceNeverReadsLedger() {
        val result = McpRemoteClient.demoResult("get_balances").getJSONObject("structuredContent")
        assertTrue(result.getBoolean("demo"))
        assertEquals("123.45", result.getJSONArray("balances").getJSONObject(0).getString("amount"))
        assertTrue(runCatching { McpRemoteClient.demoResult("commit_draft") }.isFailure)
    }

    @Test
    fun remoteReadsPinProfileAndRejectWrites() = runBlocking {
        val usd = CurrencyCode("USD")
        val profile = ActiveProfileConfig("profile-a")
        val accounts = FakeAccountRepository(listOf("profile-a", "profile-b").map { id ->
            Account(id = id, name = id, accountType = AccountType.CASH, currency = usd,
                openingBalance = Money(BigDecimal.fromInt(100), usd), openingDate = LocalDate(2026, 1, 1), profileId = id)
        })
        val entries = FakeLedgerEntryRepository()
        val categories = FakeCategoryRepository()
        val dispatcher = McpToolDispatcher(profile, BaseCurrencyConfig(usd), accounts, entries, categories,
            BalanceService(), ProfitAndLossService(entries, categories), CreateTransactionUseCase(entries))
        val result = dispatcher.remoteRead("profile-a", "get_balances").getJSONObject("structuredContent")
        assertEquals(1, result.getJSONArray("balances").length())
        assertEquals("profile-a", result.getJSONArray("balances").getJSONObject(0).getString("accountId"))
        assertTrue(runCatching { dispatcher.remoteRead("profile-a", "commit_draft") }.isFailure)
        profile.selectProfile("profile-b")
        assertTrue(runCatching { dispatcher.remoteRead("profile-a", "list_accounts") }.isFailure)
        profile.selectProfile(null)
        assertTrue(runCatching { dispatcher.remoteRead("profile-a", "get_balances") }.isFailure)
    }
}
