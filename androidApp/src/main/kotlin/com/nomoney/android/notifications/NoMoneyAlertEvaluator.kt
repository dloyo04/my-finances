package com.nomoney.android.notifications

import android.content.Context
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.budgets.domain.BudgetStatus
import com.nomoney.budgets.usecase.GetBudgetMonthViewUseCase
import com.nomoney.goals.domain.GoalState
import com.nomoney.goals.usecase.GetGoalsUseCase
import com.nomoney.money.BaseCurrencyConfig
import com.nomoney.money.MoneyDisplayFormatter
import com.nomoney.recurring.repository.RecurringTemplateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.core.context.GlobalContext
import kotlin.time.Clock

/**
 * Evaluates real domain data (budgets, savings goals, and due installments/recurring payments)
 * and fires [NoMoneyAlertNotifier] notifications — which in turn activate the corresponding
 * persistent Nothing Phone (3) Glyph Matrix animation until opened or dismissed.
 *
 * Uses local SharedPreferences deduplication so each alert fires once per threshold/day
 * and never spams the user.
 */
object NoMoneyAlertEvaluator {

    private const val PREFS_NAME = "nomoney_alert_eval_prefs"
    private val EIGHTY = BigDecimal.fromInt(80)
    private val HUNDRED = BigDecimal.fromInt(100)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun evaluateAsync(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching { evaluateNow(appContext) }
        }
    }

    private suspend fun evaluateNow(context: Context) {
        if (!BankDraftNotifier.canPostNotifications(context)) return
        val koin = GlobalContext.getOrNull() ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val tz = TimeZone.currentSystemDefault()
        val today = Clock.System.now().toLocalDateTime(tz).date
        val todayKey = today.toString()
        val currentMonth = LocalDate(today.year, today.month, 1)
        val baseCurrency = koin.get<BaseCurrencyConfig>().baseCurrency

        // 1. Budgets >= 80% or >= 100%
        runCatching {
            val getBudgetMonthView = koin.get<GetBudgetMonthViewUseCase>()
            val monthView = getBudgetMonthView(month = currentMonth, baseCurrency = baseCurrency)
            for (row in monthView.rows) {
                val pct = row.percentSpent
                val band = when {
                    row.status == BudgetStatus.Over || pct >= HUNDRED -> 100
                    row.status == BudgetStatus.Warn || pct >= EIGHTY -> 80
                    else -> null
                } ?: continue

                val dedupKey = "budget_${row.budgetId}_${currentMonth}_$band"
                if (!prefs.getBoolean(dedupKey, false)) {
                    val pctInt = pct.toStringExpanded().substringBefore('.').toIntOrNull() ?: band
                    NoMoneyAlertNotifier.notifyBudgetAlert(
                        context = context,
                        budgetName = row.categoryName.ifBlank { "Presupuesto" },
                        percentUsed = pctInt,
                    )
                    prefs.edit().putBoolean(dedupKey, true).apply()
                    break
                }
            }
        }

        // 2. Savings Goals reached 100%
        runCatching {
            val getGoals = koin.get<GetGoalsUseCase>()
            val goals = getGoals(asOf = today)
            for (goal in goals) {
                if (goal.state != GoalState.Completed) continue
                val dedupKey = "goal_done_${goal.goalId}"
                if (!prefs.getBoolean(dedupKey, false)) {
                    NoMoneyAlertNotifier.notifyGoalReached(context = context, goalName = goal.name)
                    prefs.edit().putBoolean(dedupKey, true).apply()
                    break
                }
            }
        }

        // 3. Due installments / recurring templates
        runCatching {
            val recurringRepo = koin.get<RecurringTemplateRepository>()
            val due = recurringRepo.findDueForProcessing(today).filterNot { tpl ->
                val last = tpl.lastOccurrence
                last != null && last >= today
            }
            for (tpl in due) {
                val dedupKey = "due_${tpl.id}_$todayKey"
                if (!prefs.getBoolean(dedupKey, false)) {
                    val fmt = MoneyDisplayFormatter.format(tpl.amount)
                    val dueDate = (tpl.nextOccurrence ?: tpl.startDate).toString()
                    NoMoneyAlertNotifier.notifyInstallmentDue(
                        context = context,
                        titleLabel = tpl.name,
                        detail = "${fmt.symbol} ${fmt.amount} · vence $dueDate",
                    )
                    prefs.edit().putBoolean(dedupKey, true).apply()
                    break
                }
            }
        }
    }
}
