package com.nomoney.android.mcp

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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import android.app.Application
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.HttpURLConnection
import java.net.URL

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class McpHttpServerTest {

    private fun createFixture(): Pair<McpToolDispatcher, FakeLedgerEntryRepository> {
        val accountRepo = FakeAccountRepository(
            listOf(
                Account(
                    id = "acc-usd",
                    name = "Efectivo USD",
                    accountType = AccountType.CASH,
                    currency = CurrencyCode("USD"),
                    openingBalance = Money(BigDecimal.fromInt(100), CurrencyCode("USD")),
                    openingDate = LocalDate(2026, 1, 1),
                ),
            ),
        )
        val entryRepo = FakeLedgerEntryRepository()
        val categoryRepo = FakeCategoryRepository()
        val dispatcher = McpToolDispatcher(
            activeProfileConfig = ActiveProfileConfig(),
            baseCurrencyConfig = BaseCurrencyConfig(CurrencyCode("USD")),
            accountRepository = accountRepo,
            ledgerEntryRepository = entryRepo,
            categoryRepository = categoryRepo,
            balanceService = BalanceService(),
            profitAndLossService = ProfitAndLossService(entryRepo, categoryRepo),
            createTransaction = CreateTransactionUseCase(entryRepo),
        )
        return dispatcher to entryRepo
    }

    @Test
    fun `rejects unauthorized requests and enforces read-only vs idempotent write flow`() {
        val (dispatcher, entryRepo) = createFixture()
        var currentKey = "nm_mcp_test_secret_123"
        var allowWrites = false
        val server = McpHttpServer(
            port = 0,
            apiKeyProvider = { currentKey },
            allowWritesProvider = { allowWrites },
            dispatcher = dispatcher,
        )
        server.start()
        try {
            val base = "http://127.0.0.1:${server.boundPort}"

            // 1. Unauthorized without key
            val unauth = postJson("$base/mcp", """{"jsonrpc":"2.0","id":1,"method":"ping"}""", null)
            assertEquals(401, unauth.first)

            // 2. Authorized initialize & tools/list in read-only mode
            val initResp = postJson("$base/mcp", """{"jsonrpc":"2.0","id":2,"method":"initialize"}""", currentKey)
            assertEquals(200, initResp.first)
            assertTrue(initResp.second.contains("nomoney-mcp"))

            val listResp = postJson("$base/mcp", """{"jsonrpc":"2.0","id":3,"method":"tools/list"}""", currentKey)
            assertEquals(200, listResp.first)
            assertTrue(listResp.second.contains("list_accounts"))
            assertFalse(listResp.second.contains("prepare_transaction"))

            // 3. Write rejected while read-only
            val prepBody = """{"jsonrpc":"2.0","id":4,"method":"tools/call","params":{"name":"prepare_transaction","arguments":{"idempotency_key":"k-1","account_id":"acc-usd","amount":"15","type":"EXPENSE","payee":"Cafe"}}}"""
            val denied = postJson("$base/mcp", prepBody, currentKey)
            assertEquals(200, denied.first)
            assertTrue(denied.second.contains("-32003"))

            // 4. Enable writes: prepare twice with same idempotency_key -> same draft_id; commit twice -> exactly 1 ledger entry
            allowWrites = true
            val prep1 = JSONObject(postJson("$base/mcp", prepBody, currentKey).second)
                .getJSONObject("result").getJSONObject("structuredContent")
            val prep2 = JSONObject(postJson("$base/mcp", prepBody, currentKey).second)
                .getJSONObject("result").getJSONObject("structuredContent")
            val draftId = prep1.getString("draft_id")
            assertEquals(draftId, prep2.getString("draft_id"))

            val commitBody = """{"jsonrpc":"2.0","id":5,"method":"tools/call","params":{"name":"commit_draft","arguments":{"draft_id":"$draftId"}}}"""
            val commit1 = JSONObject(postJson("$base/mcp", commitBody, currentKey).second)
                .getJSONObject("result").getJSONObject("structuredContent")
            val commit2 = JSONObject(postJson("$base/mcp", commitBody, currentKey).second)
                .getJSONObject("result").getJSONObject("structuredContent")
            assertEquals("committed", commit1.getString("status"))
            assertEquals("already_committed", commit2.getString("status"))
            assertEquals(commit1.getString("entry_id"), commit2.getString("entry_id"))

            val totalEntries = runBlocking { entryRepo.getAll().first().size }
            assertEquals(1, totalEntries)

            // 5. Revoked key is immediately rejected
            currentKey = "nm_mcp_rotated_key"
            val revoked = postJson("$base/mcp", """{"jsonrpc":"2.0","id":6,"method":"ping"}""", "nm_mcp_test_secret_123")
            assertEquals(401, revoked.first)
        } finally {
            server.stop()
        }
    }

    private fun postJson(url: String, body: String, apiKey: String?): Pair<Int, String> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            if (apiKey != null) setRequestProperty("Authorization", "Bearer $apiKey")
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.readText().orEmpty()
        conn.disconnect()
        return code to text
    }
}
