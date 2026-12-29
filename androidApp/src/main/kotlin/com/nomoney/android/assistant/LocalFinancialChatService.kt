package com.nomoney.android.assistant

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.categorization.repository.CategoryRepository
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
    val activeRecurringCount: Int,
    val openDebtsCount: Int,
)

fun interface LocalReplyGenerator {
    suspend fun generate(systemPrompt: String, userPrompt: String): String?
}

/**
 * Strictly read-only, profile-isolated financial assistant grounded in domain services.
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
    private val debtRepository: DebtRepository? = null,
    private val balanceForecastLoader: BalanceForecastLoader? = null,
    private val localReplyGenerator: LocalReplyGenerator? = null,
) {
    suspend fun loadSnapshot(
        today: LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
    ): AssistantFinancialSnapshot {
        val profileId = activeProfileConfig.activeProfileId
        val currency = baseCurrencyConfig.baseCurrency
        val profileName = profileId?.let { id ->
            profileRepository.getActive().first().firstOrNull { it.id == id }?.name
        } ?: "Todos los perfiles"

        val monthStart = LocalDate(today.year, today.monthNumber, 1)
        val monthEnd = monthStart.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1))
        val (prevStart, prevEnd) = profitAndLossService.previousMonthRange(monthStart)

        val allAccounts = accountRepository.getActive().first()
        val scopedAccountIds = if (profileId == null) {
            null
        } else {
            allAccounts.filter { it.profileId == profileId }.map { it.id }.toSet()
        }
        val allEntries = ledgerEntryRepository.getAll().first()
        val scopedEntries = if (scopedAccountIds == null) {
            allEntries
        } else {
            allEntries.filter { entry -> entry.postings.any { it.accountId in scopedAccountIds } }
        }
        val categories = categoryRepository.getAll().first()
        val linkedIds = debtRepository?.observe(profileId)?.first()
            ?.flatMap { r -> r.links.map { it.movement.ledgerEntryId } }
            ?.toSet()
            .orEmpty()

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

        val forecast = runCatching { balanceForecastLoader?.invoke(currency, today) }.getOrNull()
        val activeRecurring = recurringTemplateRepository.getAll().first()
            .count { it.status == RecurringTemplateStatus.ACTIVE && it.amount.currency == currency }
        val openDebts = debtRepository?.observe(profileId)?.first()?.size ?: 0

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
            activeRecurringCount = activeRecurring,
            openDebtsCount = openDebts,
        )
    }

    suspend fun answer(
        question: String,
        today: LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
    ): AssistantChatMessage {
        val snapshot = loadSnapshot(today)
        val deterministic = buildDeterministicReply(question, snapshot)
        val evidence = buildString {
            append("Perfil: ${snapshot.profileName} · Periodo: ${snapshot.periodLabel} · Moneda: ${snapshot.currency.value}")
        }
        val systemPrompt = buildString {
            appendLine("Eres el asistente financiero offline de NoMoney. Responde en español neutral y conciso.")
            appendLine("Reglas estrictas: usa ÚNICAMENTE las cifras exactas del resumen verificado. Nunca inventes números ni conviertas monedas.")
            appendLine("Resumen verificado:")
            appendLine("- Perfil: ${snapshot.profileName} (${snapshot.currency.value}), periodo ${snapshot.periodLabel}")
            appendLine("- Ingresos del mes: ${fmt(snapshot.totalIncome)}")
            appendLine("- Gastos del mes: ${fmt(snapshot.totalExpenses)} (mes anterior: ${fmt(snapshot.prevExpenses)})")
            if (snapshot.topCategories.isNotEmpty()) {
                appendLine("- Top categorías de gasto: " + snapshot.topCategories.joinToString(", ") { "${it.first}: ${fmt(it.second)}" })
            }
            snapshot.availableToday?.let { appendLine("- Disponible hoy tras compromisos/reservas: ${fmt(it)}") }
            snapshot.projected30d?.let { appendLine("- Saldo proyectado a 30 días: ${fmt(it)}") }
            appendLine("- Recurrentes activos en ${snapshot.currency.value}: ${snapshot.activeRecurringCount}")
            appendLine("- Compromisos de deuda activos: ${snapshot.openDebtsCount}")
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
            "disponible" in q || "cuotas" in q || "compromiso" in q || "proyecc" in q -> {
                val avail = s.availableToday?.let(::fmt) ?: "sin datos suficientes"
                val proj = s.projected30d?.let(::fmt) ?: "sin proyección"
                "Disponible hoy tras compromisos y reservas: $avail.\nSaldo proyectado a 30 días: $proj.\nRecurrentes activos: ${s.activeRecurringCount} · Deudas activas: ${s.openDebtsCount}."
            }
            else -> {
                buildString {
                    appendLine("Resumen de ${s.periodLabel} (${s.currency.value}):")
                    appendLine("• Ingresos: ${fmt(s.totalIncome)}")
                    appendLine("• Gastos: ${fmt(s.totalExpenses)} (mes anterior: ${fmt(s.prevExpenses)})")
                    s.availableToday?.let { appendLine("• Disponible hoy: ${fmt(it)}") }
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
