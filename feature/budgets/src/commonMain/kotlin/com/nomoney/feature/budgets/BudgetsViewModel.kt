package com.nomoney.feature.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.budgets.usecase.CreateBudgetUseCase
import com.nomoney.budgets.usecase.DeleteBudgetUseCase
import com.nomoney.budgets.usecase.EditBudgetUseCase
import com.nomoney.budgets.usecase.GetBudgetMonthViewUseCase
import com.nomoney.budgets.usecase.GetUnbudgetedCategoriesUseCase
import com.nomoney.money.BaseCurrencyConfig
import com.nomoney.money.Money
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class BudgetsViewModel(
    private val getBudgetMonthView: GetBudgetMonthViewUseCase,
    private val getUnbudgetedCategories: GetUnbudgetedCategoriesUseCase,
    private val createBudget: CreateBudgetUseCase,
    private val editBudget: EditBudgetUseCase,
    private val deleteBudget: DeleteBudgetUseCase,
    private val baseCurrencyConfig: BaseCurrencyConfig,
) : ViewModel() {

    private companion object {
        val CALC_MODE = DecimalMode(decimalPrecision = 12, roundingMode = RoundingMode.ROUND_HALF_TO_EVEN, scale = 4L)
        val HUNDRED = BigDecimal.fromInt(100)
    }

    private val initialMonth: LocalDate = run {
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        LocalDate(today.year, today.month, 1)
    }

    private val _state = MutableStateFlow(
        BudgetsUiState(
            selectedMonth = initialMonth,
            baseCurrency = baseCurrencyConfig.baseCurrency,
            readyToAssign = Money.zero(baseCurrencyConfig.baseCurrency),
            totalAssigned = Money.zero(baseCurrencyConfig.baseCurrency),
            totalSpent = Money.zero(baseCurrencyConfig.baseCurrency),
            totalRemaining = Money.zero(baseCurrencyConfig.baseCurrency),
        ),
    )
    val state: StateFlow<BudgetsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val month = _state.value.selectedMonth
        val currency = baseCurrencyConfig.baseCurrency
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val monthView = getBudgetMonthView(month = month, baseCurrency = currency)
                val unbudgeted = getUnbudgetedCategories(month = month)
                val totalAssigned = monthView.rows.fold(Money.zero(currency)) { acc, row ->
                    if (row.assigned.currency == currency) acc + row.assigned else acc
                }
                val totalSpent = monthView.rows.fold(Money.zero(currency)) { acc, row ->
                    if (row.spent.currency == currency) acc + row.spent else acc
                }
                val totalRemaining = totalAssigned - totalSpent
                val overallPercent = if (totalAssigned.amount > BigDecimal.ZERO) {
                    totalSpent.amount.multiply(HUNDRED, CALC_MODE)
                        .divide(totalAssigned.amount, CALC_MODE)
                        .toStringExpanded()
                        .substringBefore('.')
                        .toIntOrNull()
                        ?.coerceAtLeast(0)
                        ?: 0
                } else {
                    0
                }

                val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
                val monthEnd = month.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1))
                val totalDays = monthEnd.day.coerceAtLeast(1)
                val (elapsedFraction, daysRemaining) = when {
                    today < month -> 0f to totalDays
                    today > monthEnd -> 1f to 0
                    else -> {
                        val elapsed = today.day.toFloat() / totalDays.toFloat()
                        val remaining = (totalDays - today.day + 1).coerceAtLeast(1)
                        elapsed.coerceIn(0f, 1f) to remaining
                    }
                }
                val safeDaily = if (daysRemaining > 0 && totalAssigned.amount > BigDecimal.ZERO) {
                    val available = if (totalRemaining.amount > BigDecimal.ZERO) totalRemaining.amount else BigDecimal.ZERO
                    Money(available.divide(BigDecimal.fromInt(daysRemaining), CALC_MODE), currency)
                } else {
                    null
                }

                _state.update {
                    it.copy(
                        isLoading = false,
                        baseCurrency = currency,
                        readyToAssign = monthView.readyToAssign,
                        excludesOtherCurrencies = monthView.excludesOtherCurrencies,
                        totalAssigned = totalAssigned,
                        totalSpent = totalSpent,
                        totalRemaining = totalRemaining,
                        overallPercentSpent = overallPercent,
                        monthElapsedFraction = elapsedFraction,
                        daysRemainingInMonth = daysRemaining,
                        safeDailySpend = safeDaily,
                        rows = monthView.rows.sortedByDescending { row -> row.percentSpent },
                        unbudgetedCategories = unbudgeted.sortedBy { cat -> cat.name.lowercase() },
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "No se pudieron cargar los presupuestos",
                    )
                }
            }
        }
    }

    fun previousMonth() {
        val prev = _state.value.selectedMonth.minus(DatePeriod(months = 1))
        _state.update { it.copy(selectedMonth = LocalDate(prev.year, prev.month, 1), statusMessage = null) }
        refresh()
    }

    fun nextMonth() {
        val next = _state.value.selectedMonth.plus(DatePeriod(months = 1))
        _state.update { it.copy(selectedMonth = LocalDate(next.year, next.month, 1), statusMessage = null) }
        refresh()
    }

    fun create(categoryId: String, rawLimit: String, onSuccess: () -> Unit) {
        val parsed = parsePositiveOrZero(rawLimit)
        if (parsed == null) {
            _state.update { it.copy(errorMessage = "Ingresa un monto válido mayor o igual a cero") }
            return
        }
        val month = _state.value.selectedMonth
        val currency = baseCurrencyConfig.baseCurrency
        viewModelScope.launch {
            val id = "budget-${Clock.System.now().toEpochMilliseconds()}"
            when (createBudget(id = id, categoryId = categoryId, month = month, limit = Money(parsed, currency))) {
                is CreateBudgetUseCase.Result.Created -> {
                    _state.update { it.copy(statusMessage = "Presupuesto creado", errorMessage = null) }
                    refresh()
                    onSuccess()
                }
                CreateBudgetUseCase.Result.DuplicateBudget -> {
                    _state.update { it.copy(errorMessage = "Esta categoría ya tiene presupuesto en este mes") }
                }
                CreateBudgetUseCase.Result.InvalidLimit -> {
                    _state.update { it.copy(errorMessage = "El límite no puede ser negativo") }
                }
            }
        }
    }

    fun edit(budgetId: String, rawLimit: String, onSuccess: () -> Unit) {
        val parsed = parsePositiveOrZero(rawLimit)
        if (parsed == null) {
            _state.update { it.copy(errorMessage = "Ingresa un monto válido mayor o igual a cero") }
            return
        }
        val currency = _state.value.rows.firstOrNull { it.budgetId == budgetId }?.assigned?.currency
        if (currency == null) {
            _state.update { it.copy(errorMessage = "No se encontró el presupuesto") }
            return
        }
        viewModelScope.launch {
            when (editBudget(budgetId = budgetId, newLimit = Money(parsed, currency))) {
                EditBudgetUseCase.Result.Updated -> {
                    _state.update { it.copy(statusMessage = "Límite actualizado", errorMessage = null) }
                    refresh()
                    onSuccess()
                }
                EditBudgetUseCase.Result.BudgetNotFound -> {
                    _state.update { it.copy(errorMessage = "No se encontró el presupuesto") }
                }
                EditBudgetUseCase.Result.InvalidLimit -> {
                    _state.update { it.copy(errorMessage = "El límite no puede ser negativo") }
                }
                EditBudgetUseCase.Result.CurrencyMismatch -> {
                    _state.update { it.copy(errorMessage = "La moneda del presupuesto cambió. Vuelve a cargarlo.") }
                }
            }
        }
    }

    fun delete(budgetId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            when (deleteBudget(budgetId)) {
                DeleteBudgetUseCase.Result.Deleted -> {
                    _state.update { it.copy(statusMessage = "Presupuesto eliminado", errorMessage = null) }
                    refresh()
                    onSuccess()
                }
                DeleteBudgetUseCase.Result.BudgetNotFound -> {
                    _state.update { it.copy(errorMessage = "No se encontró el presupuesto") }
                }
            }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun parsePositiveOrZero(raw: String): BigDecimal? {
        val clean = raw.trim().replace(',', '.')
        if (clean.isEmpty()) return null
        val parsed = runCatching { BigDecimal.parseString(clean) }.getOrNull() ?: return null
        return if (parsed < BigDecimal.ZERO) null else parsed
    }
}
