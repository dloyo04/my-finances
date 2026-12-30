package com.nomoney.android.mcp

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.budgets.repository.BudgetRepository
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.goals.repository.SavingsGoalRepository
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.domain.BalanceService
import com.nomoney.ledger.domain.DebtFilter
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.ledger.domain.PostingWithArchiveFlag
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.DebtRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.ledger.usecase.CreateTransactionUseCase
import com.nomoney.money.BaseCurrencyConfig
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.money.parsePositiveAmount
import com.nomoney.recurring.repository.RecurringTemplateRepository
import com.nomoney.reporting.domain.BalanceForecastLoader
import com.nomoney.reporting.domain.ProfitAndLossService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.json.JSONArray
import org.json.JSONObject
import kotlin.time.Clock

data class McpPreparedDraft(
    val draftId: String,
    val idempotencyKey: String,
    val entryType: EntryType,
    val accountId: String,
    val amount: Money,
    val categoryId: String?,
    val payee: String?,
    val note: String?,
    val committedEntryId: String? = null,
)

/**
 * Pure JSON-RPC 2.0 MCP tool dispatcher backed by NoMoney domain repositories and use cases.
 * Read-only by default; writes require explicit permission and two-phase prepare/commit with idempotency.
 */
class McpToolDispatcher(
    private val activeProfileConfig: ActiveProfileConfig,
    private val baseCurrencyConfig: BaseCurrencyConfig,
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val categoryRepository: CategoryRepository,
    private val balanceService: BalanceService,
    private val profitAndLossService: ProfitAndLossService,
    private val createTransaction: CreateTransactionUseCase,
    private val recurringTemplateRepository: RecurringTemplateRepository? = null,
    private val budgetRepository: BudgetRepository? = null,
    private val savingsGoalRepository: SavingsGoalRepository? = null,
    private val debtRepository: DebtRepository? = null,
    private val balanceForecastLoader: BalanceForecastLoader? = null,
) {
    private val draftLock = Mutex()
    private val draftsById = LinkedHashMap<String, McpPreparedDraft>()
    private val draftIdByIdempotency = LinkedHashMap<String, String>()

    suspend fun handleJsonRpc(
        body: String,
        allowWrites: Boolean,
        onAudit: (operation: String, status: String) -> Unit = { _, _ -> },
    ): String {
        val req = runCatching { JSONObject(body) }.getOrElse {
            return jsonRpcError(JSONObject.NULL, -32700, "Invalid JSON")
        }
        val id = req.opt("id") ?: JSONObject.NULL
        val method = req.optString("method", "")
        return when (method) {
            "initialize" -> {
                onAudit("mcp.initialize", "ok")
                jsonRpcResult(
                    id,
                    JSONObject()
                        .put("protocolVersion", "2025-06-18")
                        .put("capabilities", JSONObject().put("tools", JSONObject()))
                        .put(
                            "serverInfo",
                            JSONObject().put("name", "nomoney-mcp").put("version", "0.3.0"),
                        ),
                )
            }
            "notifications/initialized" -> {
                jsonRpcResult(id, JSONObject())
            }
            "ping" -> {
                jsonRpcResult(id, JSONObject())
            }
            "tools/list" -> {
                onAudit("mcp.tools/list", "ok")
                jsonRpcResult(id, JSONObject().put("tools", buildToolsManifest(allowWrites)))
            }
            "tools/call" -> {
                val params = req.optJSONObject("params") ?: JSONObject()
                val name = params.optString("name", "")
                val args = params.optJSONObject("arguments") ?: JSONObject()
                dispatchTool(id, name, args, allowWrites, onAudit)
            }
            else -> jsonRpcError(id, -32601, "Method not found: $method")
        }
    }

    private suspend fun dispatchTool(
        id: Any,
        name: String,
        args: JSONObject,
        allowWrites: Boolean,
        onAudit: (String, String) -> Unit,
    ): String {
        val isWriteTool = name in WRITE_TOOLS
        if (isWriteTool && !allowWrites) {
            onAudit("tool.$name", "forbidden_readonly")
            return jsonRpcError(id, -32003, "Write permission is disabled on this NoMoney MCP server")
        }
        return runCatching {
            val payload: JSONObject = when (name) {
                "list_accounts" -> toolListAccounts()
                "get_balances" -> toolGetBalances()
                "list_transactions" -> toolListTransactions(args.optInt("limit", 25).coerceIn(1, 100))
                "list_categories" -> toolListCategories()
                "get_financial_summary" -> toolFinancialSummary(args.optString("currency", "").ifBlank { null })
                "list_debts" -> toolListDebts()
                "list_goals" -> toolListGoals()
                "list_budgets" -> toolListBudgets()
                "list_recurring" -> toolListRecurring()
                "get_balance_forecast" -> toolBalanceForecast(args.optString("currency", "").ifBlank { null })
                "prepare_transaction" -> toolPrepareTransaction(args)
                "list_pending_drafts" -> toolListPendingDrafts()
                "commit_draft" -> toolCommitDraft(args.optString("draft_id", ""))
                "discard_draft" -> toolDiscardDraft(args.optString("draft_id", ""))
                else -> {
                    onAudit("tool.$name", "not_found")
                    return jsonRpcError(id, -32602, "Unknown tool: $name")
                }
            }
            onAudit("tool.$name", "ok")
            val content = JSONArray().put(
                JSONObject()
                    .put("type", "text")
                    .put("text", payload.toString()),
            )
            jsonRpcResult(id, JSONObject().put("content", content).put("structuredContent", payload))
        }.getOrElse { err ->
            onAudit("tool.$name", "error")
            jsonRpcError(id, -32000, err.message ?: "Tool execution failed")
        }
    }

    internal fun remoteProfileId(): String? = activeProfileConfig.activeProfileId

    /** Only explicitly profile-scoped tools are reachable from the Sites transport. */
    internal suspend fun remoteRead(profileId: String, tool: String): JSONObject {
        require(profileId.isNotBlank() && remoteProfileId() == profileId)
        val payload = when (tool) {
            "get_balances" -> toolGetBalances(profileId)
            "list_accounts" -> toolListAccounts(profileId)
            else -> error("Unsupported remote tool")
        }
        require(remoteProfileId() == profileId)
        payload.put("observedAt", Clock.System.now().toString())
        return JSONObject().put("structuredContent", payload).put(
            "content", JSONArray().put(JSONObject().put("type", "text").put("text", payload.toString())),
        )
    }
    private suspend fun toolListAccounts(profileId: String? = activeProfileConfig.activeProfileId): JSONObject {
        val accounts = accountRepository.getActive().first()
            .filter { profileId == null || it.profileId == profileId }
        val arr = JSONArray()
        accounts.forEach { acc ->
            arr.put(
                JSONObject()
                    .put("id", acc.id)
                    .put("name", acc.name)
                    .put("currency", acc.currency.value)
                    .put("type", acc.accountType.name)
                    .put("profileId", acc.profileId),
            )
        }
        return JSONObject().put("accounts", arr)
    }

    private suspend fun toolGetBalances(profileId: String? = activeProfileConfig.activeProfileId): JSONObject {
        val accounts = accountRepository.getActive().first()
            .filter { profileId == null || it.profileId == profileId }
        val entries = ledgerEntryRepository.getAll().first()
        val postings = entries.flatMap { e ->
            e.postings.map { p -> PostingWithArchiveFlag(p, e.archivedAt != null) }
        }
        val arr = JSONArray()
        accounts.forEach { acc ->
            val bal = balanceService.calculateBalance(acc, postings)
            arr.put(
                JSONObject()
                    .put("accountId", acc.id)
                    .put("accountName", acc.name)
                    .put("amount", bal.amount.toStringExpanded())
                    .put("currency", bal.currency.value),
            )
        }
        return JSONObject().put("balances", arr)
    }

    private suspend fun toolListTransactions(limit: Int): JSONObject {
        val profileId = activeProfileConfig.activeProfileId
        val accountIds = accountRepository.getActive().first()
            .filter { profileId == null || it.profileId == profileId }
            .map { it.id }
            .toSet()
        val entries = ledgerEntryRepository.getAll().first()
            .filter { it.archivedAt == null && it.postings.any { p -> p.accountId in accountIds } }
            .sortedByDescending { it.occurredAt }
            .take(limit)
        val arr = JSONArray()
        entries.forEach { entry ->
            val firstPosting = entry.postings.firstOrNull()
            arr.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("type", entry.entryType.name)
                    .put("occurredAt", entry.occurredAt.toString())
                    .put("amount", firstPosting?.amount?.abs()?.toStringExpanded() ?: "0")
                    .put("currency", firstPosting?.currency?.value ?: "")
                    .put("payee", entry.payee ?: JSONObject.NULL)
                    .put("note", entry.note ?: JSONObject.NULL),
            )
        }
        return JSONObject().put("transactions", arr)
    }

    private suspend fun toolListCategories(): JSONObject {
        val arr = JSONArray()
        categoryRepository.getActive().first().forEach { cat ->
            arr.put(
                JSONObject()
                    .put("id", cat.id)
                    .put("name", cat.name)
                    .put("kind", cat.kind.name),
            )
        }
        return JSONObject().put("categories", arr)
    }

    private suspend fun toolFinancialSummary(currencyCode: String?): JSONObject {
        val currency = currencyCode?.let { CurrencyCode(it.uppercase()) } ?: baseCurrencyConfig.baseCurrency
        val profileId = activeProfileConfig.activeProfileId
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val monthStart = LocalDate(today.year, today.monthNumber, 1)
        val monthEnd = monthStart.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1))
        val accountIds = accountRepository.getActive().first()
            .filter { profileId == null || it.profileId == profileId }
            .map { it.id }
            .toSet()
        val entries = ledgerEntryRepository.getAll().first()
            .filter { it.postings.any { p -> p.accountId in accountIds } }
        val categories = categoryRepository.getAll().first()
        val pnl = profitAndLossService.summarize(
            entries = entries,
            categories = categories,
            from = monthStart,
            to = monthEnd,
            reportingCurrency = currency,
            debtFilter = DebtFilter.ALL,
        )
        return JSONObject()
            .put("currency", currency.value)
            .put("from", monthStart.toString())
            .put("to", monthEnd.toString())
            .put("totalIncome", pnl.totalIncome.amount.toStringExpanded())
            .put("totalExpenses", pnl.totalExpenses.amount.toStringExpanded())
            .put("net", pnl.net.amount.toStringExpanded())
    }

    private suspend fun toolListDebts(): JSONObject {
        val profileId = activeProfileConfig.activeProfileId
        val debts = debtRepository?.observe(profileId)?.first().orEmpty()
        val arr = JSONArray()
        debts.forEach { d ->
            arr.put(
                JSONObject()
                    .put("id", d.commitment.id)
                    .put("counterparty", d.commitment.counterpartyName)
                    .put("direction", d.commitment.direction.name)
                    .put("currency", d.commitment.promised.currency.value)
                    .put("promised", d.commitment.promised.amount.toStringExpanded()),
            )
        }
        return JSONObject().put("debts", arr)
    }

    private suspend fun toolListGoals(): JSONObject {
        val arr = JSONArray()
        savingsGoalRepository?.getActive()?.first().orEmpty().forEach { g ->
            arr.put(
                JSONObject()
                    .put("id", g.id)
                    .put("name", g.name)
                    .put("targetAmount", g.targetAmount.amount.toStringExpanded())
                    .put("currency", g.targetAmount.currency.value),
            )
        }
        return JSONObject().put("goals", arr)
    }

    private suspend fun toolListBudgets(): JSONObject {
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val monthStart = LocalDate(today.year, today.monthNumber, 1)
        val arr = JSONArray()
        budgetRepository?.getForMonth(monthStart)?.first().orEmpty().forEach { b ->
            arr.put(
                JSONObject()
                    .put("id", b.id)
                    .put("categoryId", b.categoryId)
                    .put("limit", b.limit.amount.toStringExpanded())
                    .put("currency", b.limit.currency.value),
            )
        }
        return JSONObject().put("budgets", arr)
    }

    private suspend fun toolListRecurring(): JSONObject {
        val arr = JSONArray()
        recurringTemplateRepository?.getAll()?.first().orEmpty().forEach { t ->
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("name", t.name)
                    .put("direction", t.direction.name)
                    .put("frequency", t.frequency.name)
                    .put("status", t.status.name)
                    .put("amount", t.amount.amount.toStringExpanded())
                    .put("currency", t.amount.currency.value),
            )
        }
        return JSONObject().put("recurring", arr)
    }

    private suspend fun toolBalanceForecast(currencyCode: String?): JSONObject {
        val currency = currencyCode?.let { CurrencyCode(it.uppercase()) } ?: baseCurrencyConfig.baseCurrency
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val forecast = balanceForecastLoader?.invoke(currency, today)
            ?: return JSONObject().put("available", false).put("currency", currency.value)
        return JSONObject()
            .put("available", true)
            .put("currency", currency.value)
            .put("availableToday", forecast.availableToday.amount.toStringExpanded())
            .put("day7", forecast.balances[7]?.amount?.toStringExpanded())
            .put("day15", forecast.balances[15]?.amount?.toStringExpanded())
            .put("day30", forecast.balances[30]?.amount?.toStringExpanded())
    }

    private suspend fun toolPrepareTransaction(args: JSONObject): JSONObject {
        val idempotencyKey = args.optString("idempotency_key", "").trim()
        require(idempotencyKey.isNotEmpty()) { "idempotency_key is required" }
        val accountId = args.optString("account_id", "").trim()
        val account = accountRepository.getActive().first().firstOrNull { it.id == accountId }
            ?: throw IllegalArgumentException("Active account not found: $accountId")
        val rawAmount = args.optString("amount", "").trim()
        val amountDecimal = parsePositiveAmount(rawAmount)
            ?: throw IllegalArgumentException("Amount must be a positive decimal")
        val kindStr = args.optString("type", "EXPENSE").uppercase()
        val entryType = when (kindStr) {
            "EXPENSE" -> EntryType.EXPENSE
            "INCOME" -> EntryType.INCOME
            else -> throw IllegalArgumentException("Supported types: EXPENSE, INCOME")
        }
        val categoryId = args.optString("category_id", "").trim().ifBlank { null }
        val payee = args.optString("payee", "").trim().ifBlank { null }
        val note = args.optString("note", "").trim().ifBlank { null }

        return draftLock.withLock {
            val existingId = draftIdByIdempotency[idempotencyKey]
            val draft = if (existingId != null && draftsById.containsKey(existingId)) {
                draftsById.getValue(existingId)
            } else {
                val newId = "mcp-draft-${Clock.System.now().toEpochMilliseconds()}-${draftsById.size + 1}"
                val created = McpPreparedDraft(
                    draftId = newId,
                    idempotencyKey = idempotencyKey,
                    entryType = entryType,
                    accountId = account.id,
                    amount = Money(amountDecimal, account.currency),
                    categoryId = categoryId,
                    payee = payee,
                    note = note,
                )
                draftsById[newId] = created
                draftIdByIdempotency[idempotencyKey] = newId
                created
            }
            JSONObject()
                .put("draft_id", draft.draftId)
                .put("idempotency_key", draft.idempotencyKey)
                .put("status", if (draft.committedEntryId != null) "committed" else "pending")
                .put("entry_id", draft.committedEntryId ?: JSONObject.NULL)
                .put("amount", draft.amount.amount.toStringExpanded())
                .put("currency", draft.amount.currency.value)
        }
    }

    private suspend fun toolListPendingDrafts(): JSONObject = draftLock.withLock {
        val arr = JSONArray()
        draftsById.values.filter { it.committedEntryId == null }.forEach { d ->
            arr.put(
                JSONObject()
                    .put("draft_id", d.draftId)
                    .put("type", d.entryType.name)
                    .put("account_id", d.accountId)
                    .put("amount", d.amount.amount.toStringExpanded())
                    .put("currency", d.amount.currency.value)
                    .put("payee", d.payee ?: JSONObject.NULL)
                    .put("note", d.note ?: JSONObject.NULL),
            )
        }
        JSONObject().put("drafts", arr)
    }

    private suspend fun toolCommitDraft(draftId: String): JSONObject = draftLock.withLock {
        val draft = draftsById[draftId] ?: throw IllegalArgumentException("Draft not found: $draftId")
        if (draft.committedEntryId != null) {
            return@withLock JSONObject()
                .put("draft_id", draft.draftId)
                .put("status", "already_committed")
                .put("entry_id", draft.committedEntryId)
        }
        val now = Clock.System.now()
        val entryId = "mcp-tx-${now.toEpochMilliseconds()}"
        val signedAmount = if (draft.entryType == EntryType.EXPENSE) {
            draft.amount.amount.negate()
        } else {
            draft.amount.amount
        }
        val entry = LedgerEntry(
            id = entryId,
            entryType = draft.entryType,
            occurredAt = now,
            recordedAt = now,
            categoryId = draft.categoryId,
            payee = draft.payee,
            note = draft.note,
            postings = listOf(
                Posting(
                    id = "$entryId-p1",
                    ledgerEntryId = entryId,
                    accountId = draft.accountId,
                    amount = signedAmount,
                    currency = draft.amount.currency,
                ),
            ),
        )
        createTransaction(entry)
        draftsById[draftId] = draft.copy(committedEntryId = entryId)
        JSONObject()
            .put("draft_id", draft.draftId)
            .put("status", "committed")
            .put("entry_id", entryId)
    }

    private suspend fun toolDiscardDraft(draftId: String): JSONObject = draftLock.withLock {
        val removed = draftsById.remove(draftId)
            ?: throw IllegalArgumentException("Draft not found: $draftId")
        draftIdByIdempotency.remove(removed.idempotencyKey)
        JSONObject().put("draft_id", draftId).put("status", "discarded")
    }

    private fun buildToolsManifest(allowWrites: Boolean): JSONArray {
        val arr = JSONArray()
        READ_TOOLS.forEach { (name, desc) ->
            arr.put(
                JSONObject()
                    .put("name", name)
                    .put("description", desc)
                    .put("inputSchema", JSONObject().put("type", "object")),
            )
        }
        if (allowWrites) {
            WRITE_TOOL_SPECS.forEach { (name, desc) ->
                arr.put(
                    JSONObject()
                        .put("name", name)
                        .put("description", desc)
                        .put("inputSchema", JSONObject().put("type", "object")),
                )
            }
        }
        return arr
    }

    private fun jsonRpcResult(id: Any, result: JSONObject): String = JSONObject()
        .put("jsonrpc", "2.0")
        .put("id", id)
        .put("result", result)
        .toString()

    private fun jsonRpcError(id: Any, code: Int, message: String): String = JSONObject()
        .put("jsonrpc", "2.0")
        .put("id", id)
        .put("error", JSONObject().put("code", code).put("message", message))
        .toString()

    companion object {
        private val READ_TOOLS = listOf(
            "list_accounts" to "List active accounts for the current profile",
            "get_balances" to "Get exact balances per account in native currency",
            "list_transactions" to "List recent transactions for the current profile",
            "list_categories" to "List active categories",
            "get_financial_summary" to "Get monthly income, expenses, and net flow in one currency",
            "list_debts" to "List active debt commitments",
            "list_goals" to "List active savings goals",
            "list_budgets" to "List current month budgets",
            "list_recurring" to "List recurring templates",
            "get_balance_forecast" to "Get 7/15/30-day projected balances and available-to-spend today",
        )
        private val WRITE_TOOL_SPECS = listOf(
            "prepare_transaction" to "Prepare an EXPENSE or INCOME draft with an idempotency_key",
            "list_pending_drafts" to "List prepared MCP drafts awaiting confirmation",
            "commit_draft" to "Commit a prepared draft exactly once into the ledger",
            "discard_draft" to "Discard a prepared MCP draft",
        )
        private val WRITE_TOOLS = setOf("prepare_transaction", "list_pending_drafts", "commit_draft", "discard_draft")
    }
}
