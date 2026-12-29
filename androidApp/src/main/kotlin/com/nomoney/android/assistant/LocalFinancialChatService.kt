package com.nomoney.android.assistant

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.budgets.repository.BudgetRepository
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.goals.repository.GoalContributionRepository
import com.nomoney.goals.repository.SavingsGoalRepository
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.domain.BalanceService
import com.nomoney.ledger.domain.DebtFilter
import com.nomoney.ledger.domain.PostingWithArchiveFlag
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.DebtRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.ledger.repository.ProfileRepository
import com.nomoney.money.BaseCurrencyConfig
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.money.MoneyDisplayFormatter
import com.nomoney.recurring.domain.RecurringTemplateStatus
import com.nomoney.recurring.repository.RecurringTemplateRepository
import com.nomoney.reporting.domain.BalanceForecastLoader
import com.nomoney.reporting.domain.ProfitAndLossService
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

data class AssistantChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val evidence: String? = null,
    val usedLocalModel: Boolean = false,
)

data class AssistantAccountBalance(
    val name: String,
    val balance: Money,
)

data class AssistantRecentTx(
    val date: LocalDate,
    val label: String,
    val type: String,
    val amount: Money,
)

data class AssistantDebtItem(
    val counterparty: String,
    val direction: String,
    val outstanding: Money,
)

data class AssistantGoalItem(
    val name: String,
    val saved: Money,
    val target: Money,
)

data class AssistantBudgetItem(
    val categoryName: String,
    val limit: Money,
)

data class AssistantRecurringItem(
    val name: String,
    val amount: Money,
    val frequency: String,
    val nextDate: LocalDate,
)

data class AssistantFinancialSnapshot(
    val profileId: String?,
    val profileName: String,
    val currency: CurrencyCode,
    val periodLabel: String,
    val totalIncome: Money,
    val totalExpenses: Money,
    val prevExpenses: Money,
    val topCategories: List<Pair<String, Money>>,
    val availableToday: Money?,
    val projected30d: Money?,
    val accountBalances: List<AssistantAccountBalance> = emptyList(),
    val recentTransactions: List<AssistantRecentTx> = emptyList(),
    val debts: List<AssistantDebtItem> = emptyList(),
    val goals: List<AssistantGoalItem> = emptyList(),
    val budgets: List<AssistantBudgetItem> = emptyList(),
    val recurringItems: List<AssistantRecurringItem> = emptyList(),
)

fun interface LocalReplyGenerator {
    suspend fun generate(systemPrompt: String, userPrompt: String): String?
}

/**
 * Strictly read-only, profile-isolated financial assistant grounded in all NoMoney domain repositories.
 * Never invents figures, never mixes currencies, and never mutates the ledger.
 */
class LocalFinancialChatService(
    private val activeProfileConfig: ActiveProfileConfig,
    private val baseCurrencyConfig: BaseCurrencyConfig,
    private val profileRepository: ProfileRepository,
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val categoryRepository: CategoryRepository,
    private val profitAndLossService: ProfitAndLossService,
    private val balanceService: BalanceService,
    private val recurringTemplateRepository: RecurringTemplateRepository,
    private val budgetRepository: BudgetRepository? = null,
    private val savingsGoalRepository: SavingsGoalRepository? = null,
    private val goalContributionRepository: GoalContributionRepository? = null,
    private val debtRepository: DebtRepository? = null,
    private val balanceForecastLoader: BalanceForecastLoader? = null,
    private val localReplyGenerator: LocalReplyGenerator? = null,
) {
    suspend fun loadSnapshot(
        today: LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
    ): AssistantFinancialSnapshot {
        val profileId = activeProfileConfig.activeProfileId
        val currency = baseCurrencyConfig.baseCurrency
        val zone = TimeZone.currentSystemDefault()
        val profileName = profileId?.let { id ->
            profileRepository.getActive().first().firstOrNull { it.id == id }?.name
        } ?: "Todos los perfiles"

        val monthStart = LocalDate(today.year, today.monthNumber, 1)
        val monthEnd = monthStart.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1))
        val (prevStart, prevEnd) = profitAndLossService.previousMonthRange(monthStart)

        val allAccounts = accountRepository.getActive().first()
        val scopedAccounts = if (profileId == null) {
            allAccounts
        } else {
            allAccounts.filter { it.profileId == profileId }
        }
        val scopedAccountIds = scopedAccounts.map { it.id }.toSet()

        val allEntries = ledgerEntryRepository.getAll().first()
        val postings = allEntries.flatMap { entry ->
            entry.postings.map { posting ->
                PostingWithArchiveFlag(posting, entry.archivedAt != null)
            }
        }
        val accountBalances = scopedAccounts.map { acc ->
            AssistantAccountBalance(acc.name, balanceService.calculateBalance(acc, postings))
        }

        val scopedEntries = if (profileId == null) {
            allEntries
        } else {
            allEntries.filter { entry -> entry.postings.any { it.accountId in scopedAccountIds } }
        }
        val categories = categoryRepository.getAll().first()
        val categoriesById = categories.associateBy { it.id }

        val debtRecords = debtRepository?.observe(profileId)?.first().orEmpty()
        val linkedIds = debtRecords
            .flatMap { r -> r.links.map { it.movement.ledgerEntryId } }
            .toSet()

        val currentPnl = profitAndLossService.summarize(
            entries = scopedEntries,
            categories = categories,
            from = monthStart,
            to = monthEnd,
            reportingCurrency = currency,
            debtFilter = DebtFilter.ALL,
            linkedEntryIds = linkedIds,
        )
        val prevPnl = profitAndLossService.summarize(
            entries = scopedEntries,
            categories = categories,
            from = prevStart,
            to = prevEnd,
            reportingCurrency = currency,
            debtFilter = DebtFilter.ALL,
            linkedEntryIds = linkedIds,
        )
        val topCategories = currentPnl.expensesByCategory
            .filter { it.amount.amount > BigDecimal.ZERO }
            .sortedByDescending { it.amount.amount }
            .take(5)
            .map { it.categoryName.ifBlank { "Sin categoría" } to it.amount }

        val recentTx = scopedEntries
            .filter { it.archivedAt == null }
            .sortedByDescending { it.occurredAt }
            .take(15)
            .mapNotNull { entry ->
                val p = entry.postings.firstOrNull() ?: return@mapNotNull null
                val label = entry.payee?.takeIf { it.isNotBlank() }
                    ?: entry.note?.takeIf { it.isNotBlank() }
                    ?: entry.categoryId?.let { categoriesById[it]?.name }
                    ?: entry.entryType.name
                AssistantRecentTx(
                    date = entry.occurredAt.toLocalDateTime(zone).date,
                    label = label,
                    type = entry.entryType.name,
                    amount = Money(p.amount.abs(), p.currency),
                )
            }

        val debts = debtRecords.map { record ->
            val pos = record.commitment.position(record.links.map { it.movement })
            AssistantDebtItem(
                counterparty = record.commitment.counterpartyName,
                direction = record.commitment.direction.name,
                outstanding = pos.outstanding,
            )
        }

        val goals = savingsGoalRepository?.getActive()?.first().orEmpty().map { goal ->
            val saved = goalContributionRepository?.getForGoal(goal.id)?.first().orEmpty()
                .filter { it.delta.currency == goal.targetAmount.currency }
                .fold(BigDecimal.ZERO) { acc, item -> acc + item.delta.amount }
            AssistantGoalItem(
                name = goal.name,
                saved = Money(saved, goal.targetAmount.currency),
                target = goal.targetAmount,
            )
        }

        val budgets = budgetRepository?.getForMonth(monthStart)?.first().orEmpty().map { b ->
            AssistantBudgetItem(
                categoryName = categoriesById[b.categoryId]?.name ?: b.categoryId,
                limit = b.limit,
            )
        }

        val recurring = recurringTemplateRepository.getAll().first()
            .filter { it.status == RecurringTemplateStatus.ACTIVE }
            .map { tpl ->
                AssistantRecurringItem(
                    name = tpl.name,
                    amount = tpl.amount,
                    frequency = tpl.frequency.name,
                    nextDate = tpl.nextOccurrence ?: tpl.startDate,
                )
            }

        val forecast = runCatching { balanceForecastLoader?.invoke(currency, today) }.getOrNull()

        return AssistantFinancialSnapshot(
            profileId = profileId,
            profileName = profileName,
            currency = currency,
            periodLabel = "${monthStart.year}-${monthStart.monthNumber.toString().padStart(2, '0')}",
            totalIncome = currentPnl.totalIncome,
            totalExpenses = currentPnl.totalExpenses,
            prevExpenses = prevPnl.totalExpenses,
            topCategories = topCategories,
            availableToday = forecast?.availableToday,
            projected30d = forecast?.balances?.get(30),
            accountBalances = accountBalances,
            recentTransactions = recentTx,
            debts = debts,
            goals = goals,
            budgets = budgets,
            recurringItems = recurring,
        )
    }

    suspend fun answer(
        question: String,
        today: LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
    ): AssistantChatMessage {
        val snapshot = loadSnapshot(today)
        val deterministic = buildDeterministicReply(question, snapshot)
        val evidence = "Perfil: ${snapshot.profileName} · Periodo: ${snapshot.periodLabel} · Moneda base: ${snapshot.currency.value}"
        val systemPrompt = buildString {
            appendLine("Eres el asistente financiero offline de NoMoney. Responde en español neutral y conciso.")
            appendLine("Reglas estrictas: usa ÚNICAMENTE las cifras exactas del resumen verificado. Nunca inventes números ni sumes monedas distintas.")
            appendLine("Perfil: ${snapshot.profileName} · Periodo: ${snapshot.periodLabel} · Moneda base: ${snapshot.currency.value}")
            appendLine("Ingresos mes (${snapshot.currency.value}): ${fmt(snapshot.totalIncome)} | Gastos mes: ${fmt(snapshot.totalExpenses)} (mes anterior: ${fmt(snapshot.prevExpenses)})")
            snapshot.availableToday?.let { appendLine("Disponible hoy: ${fmt(it)}") }
            snapshot.projected30d?.let { appendLine("Proyección 30d: ${fmt(it)}") }
            if (snapshot.accountBalances.isNotEmpty()) {
                appendLine("Cuentas: " + snapshot.accountBalances.joinToString("; ") { "${it.name}: ${fmt(it.balance)}" })
            }
            if (snapshot.topCategories.isNotEmpty()) {
                appendLine("Top categorías: " + snapshot.topCategories.joinToString(", ") { "${it.first}: ${fmt(it.second)}" })
            }
            if (snapshot.debts.isNotEmpty()) {
                appendLine("Deudas: " + snapshot.debts.joinToString("; ") { "${it.counterparty} (${it.direction}): ${fmt(it.outstanding)}" })
            }
            if (snapshot.goals.isNotEmpty()) {
                appendLine("Metas: " + snapshot.goals.joinToString("; ") { "${it.name}: ${fmt(it.saved)} / ${fmt(it.target)}" })
            }
            if (snapshot.budgets.isNotEmpty()) {
                appendLine("Presupuestos: " + snapshot.budgets.joinToString("; ") { "${it.categoryName}: ${fmt(it.limit)}" })
            }
            if (snapshot.recurringItems.isNotEmpty()) {
                appendLine("Recurrentes: " + snapshot.recurringItems.take(8).joinToString("; ") { "${it.name} ${fmt(it.amount)} (${it.nextDate})" })
            }
            if (snapshot.recentTransactions.isNotEmpty()) {
                appendLine("Últimos movimientos: " + snapshot.recentTransactions.take(8).joinToString("; ") { "${it.date} ${it.label} ${fmt(it.amount)}" })
            }
        }
        val modelReply = runCatching {
            localReplyGenerator?.generate(systemPrompt, question)
        }.getOrNull()

        return AssistantChatMessage(
            id = "msg-${Clock.System.now().toEpochMilliseconds()}",
            fromUser = false,
            text = modelReply ?: deterministic,
            evidence = evidence,
            usedLocalModel = modelReply != null,
        )
    }

    private fun buildDeterministicReply(question: String, s: AssistantFinancialSnapshot): String {
        val q = question.lowercase()
        return when {
            "cuenta" in q || "saldo" in q -> {
                if (s.accountBalances.isEmpty()) {
                    "No hay cuentas activas en este perfil."
                } else {
                    "Saldos actuales por cuenta:\n" +
                        s.accountBalances.joinToString("\n") { "• ${it.name}: ${fmt(it.balance)}" }
                }
            }
            "deuda" in q -> {
                if (s.debts.isEmpty()) {
                    "No tienes deudas activas registradas en este perfil."
                } else {
                    "Deudas activas:\n" +
                        s.debts.joinToString("\n") { "• ${it.counterparty} (${it.direction}): pendiente ${fmt(it.outstanding)}" }
                }
            }
            "meta" in q || "ahorro" in q -> {
                if (s.goals.isEmpty()) {
                    "No tienes metas de ahorro activas."
                } else {
                    "Metas de ahorro:\n" +
                        s.goals.joinToString("\n") { "• ${it.name}: ${fmt(it.saved)} de ${fmt(it.target)}" }
                }
            }
            "presupuesto" in q -> {
                if (s.budgets.isEmpty()) {
                    "No tienes presupuestos configurados para ${s.periodLabel}."
                } else {
                    "Presupuestos de ${s.periodLabel}:\n" +
                        s.budgets.joinToString("\n") { "• ${it.categoryName}: límite ${fmt(it.limit)}" }
                }
            }
            "movimiento" in q || "reciente" in q || "último" in q || "ultimo" in q -> {
                if (s.recentTransactions.isEmpty()) {
                    "No hay movimientos registrados en este perfil."
                } else {
                    "Últimos movimientos:\n" +
                        s.recentTransactions.take(8).joinToString("\n") { "• ${it.date} · ${it.label}: ${fmt(it.amount)}" }
                }
            }
            "categor" in q || "gasté más" in q || "gaste mas" in q -> {
                if (s.topCategories.isEmpty()) {
                    "No hay gastos registrados en ${s.currency.value} durante ${s.periodLabel} para este perfil."
                } else {
                    val lines = s.topCategories.mapIndexed { idx, (name, amt) -> "${idx + 1}. $name: ${fmt(amt)}" }
                    "Tus principales categorías de gasto en ${s.periodLabel} (${s.currency.value}):\n" + lines.joinToString("\n")
                }
            }
            "anterior" in q || "compar" in q || "mes pasado" in q -> {
                val diff = s.totalExpenses.amount - s.prevExpenses.amount
                val trend = when {
                    diff > BigDecimal.ZERO -> "subieron ${fmt(Money(diff, s.currency))}"
                    diff < BigDecimal.ZERO -> "bajaron ${fmt(Money(diff.abs(), s.currency))}"
                    else -> "se mantuvieron iguales"
                }
                "En ${s.periodLabel} llevas ${fmt(s.totalExpenses)} en gastos frente a ${fmt(s.prevExpenses)} el mes anterior ($trend)."
            }
            "disponible" in q || "cuotas" in q || "compromiso" in q || "proyecc" in q || "recurrente" in q -> {
                val avail = s.availableToday?.let(::fmt) ?: "sin datos suficientes"
                val proj = s.projected30d?.let(::fmt) ?: "sin proyección"
                val recPreview = if (s.recurringItems.isEmpty()) {
                    "Sin recurrentes activos."
                } else {
                    "Próximos recurrentes: " + s.recurringItems.take(5).joinToString(", ") { "${it.name} (${fmt(it.amount)} · ${it.nextDate})" }
                }
                "Disponible hoy tras compromisos y reservas: $avail.\nSaldo proyectado a 30 días: $proj.\n$recPreview"
            }
            else -> {
                buildString {
                    appendLine("Resumen de ${s.periodLabel} (${s.currency.value}):")
                    appendLine("• Ingresos: ${fmt(s.totalIncome)} | Gastos: ${fmt(s.totalExpenses)}")
                    s.availableToday?.let { appendLine("• Disponible hoy: ${fmt(it)}") }
                    if (s.accountBalances.isNotEmpty()) {
                        appendLine("• Cuentas: " + s.accountBalances.take(4).joinToString(", ") { "${it.name} ${fmt(it.balance)}" })
                    }
                    if (s.topCategories.isNotEmpty()) {
                        append("• Mayor categoría: ${s.topCategories.first().first} (${fmt(s.topCategories.first().second)})")
                    }
                }.trim()
            }
        }
    }

    private fun fmt(money: Money): String {
        val f = MoneyDisplayFormatter.format(money)
        return "${f.symbol} ${f.amount}"
    }
}
