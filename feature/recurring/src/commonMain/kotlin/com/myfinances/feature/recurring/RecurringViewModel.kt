package com.myfinances.feature.recurring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.categorization.repository.CategoryRepository
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.money.BaseCurrencyConfig
import com.myfinances.money.Money
import com.myfinances.recurring.domain.EntryDirection
import com.myfinances.recurring.domain.RecurringFrequency
import com.myfinances.recurring.domain.RecurringTemplateStatus
import com.myfinances.recurring.repository.RecurringTemplateRepository
import com.myfinances.recurring.usecase.CancelRecurringTemplateUseCase
import com.myfinances.recurring.usecase.CreateRecurringTemplateUseCase
import com.myfinances.recurring.usecase.EditRecurringTemplateUseCase
import com.myfinances.recurring.usecase.PauseRecurringTemplateUseCase
import com.myfinances.recurring.usecase.ProcessDueRecurringTemplatesUseCase
import com.myfinances.recurring.usecase.ResumeRecurringTemplateUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class RecurringViewModel(
    private val templateRepository: RecurringTemplateRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val baseCurrencyConfig: BaseCurrencyConfig,
    private val createTemplate: CreateRecurringTemplateUseCase,
    private val editTemplate: EditRecurringTemplateUseCase,
    private val pauseTemplate: PauseRecurringTemplateUseCase,
    private val resumeTemplate: ResumeRecurringTemplateUseCase,
    private val cancelTemplate: CancelRecurringTemplateUseCase,
    private val processDueTemplates: ProcessDueRecurringTemplatesUseCase,
) : ViewModel() {

    private companion object {
        val MONTHLY_MODE = DecimalMode(decimalPrecision = 12, roundingMode = RoundingMode.ROUND_HALF_TO_EVEN, scale = 4L)
    }

    private val _state = MutableStateFlow(
        RecurringUiState(
            baseCurrency = baseCurrencyConfig.baseCurrency,
            monthlyExpenseBurn = Money.zero(baseCurrencyConfig.baseCurrency),
            monthlyIncomeEstimate = Money.zero(baseCurrencyConfig.baseCurrency),
        ),
    )
    val state: StateFlow<RecurringUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val baseCurrency = baseCurrencyConfig.baseCurrency
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val today = todayLocalDate()
                val templates = templateRepository.getAll().first()
                val accounts = accountRepository.getActive().first()
                val allAccountsById = accountRepository.getAll().first().associateBy { it.id }
                val categories = categoryRepository.getActive().first()
                val allCategoriesById = categoryRepository.getAll().first().associateBy { it.id }
                val dueTemplates = templateRepository.findDueForProcessing(today)
                    .filterNot { tpl ->
                        val last = tpl.lastOccurrence
                        last != null && last >= today
                    }
                val dueIds = dueTemplates.map { it.id }.toSet()

                var monthlyExpense = BigDecimal.ZERO
                var monthlyIncome = BigDecimal.ZERO
                templates
                    .filter { it.status == RecurringTemplateStatus.ACTIVE && it.amount.currency == baseCurrency }
                    .forEach { tpl ->
                        val monthlyAmt = normalizeToMonthly(tpl.amount.amount, tpl.frequency)
                        if (tpl.direction == EntryDirection.EXPENSE) {
                            monthlyExpense += monthlyAmt
                        } else {
                            monthlyIncome += monthlyAmt
                        }
                    }

                val rows = templates.map { tpl ->
                    val accountId = tpl.sourceId ?: tpl.destinationId
                    val accountName = accountId?.let { allAccountsById[it]?.name } ?: "Cuenta"
                    val categoryName = tpl.categoryId?.let { allCategoriesById[it]?.name }
                    val effectiveNext = tpl.nextOccurrence ?: tpl.startDate
                    RecurringRowItem(
                        id = tpl.id,
                        name = tpl.name,
                        amount = tpl.amount,
                        direction = tpl.direction,
                        frequency = tpl.frequency,
                        status = tpl.status,
                        accountName = accountName,
                        categoryId = tpl.categoryId,
                        categoryName = categoryName,
                        nextDate = effectiveNext,
                        daysUntilNext = today.daysUntil(effectiveNext),
                        isDueNow = tpl.id in dueIds,
                    )
                }.sortedWith(compareByDescending<RecurringRowItem> { it.isDueNow }.thenBy { it.nextDate })

                _state.update {
                    it.copy(
                        isLoading = false,
                        baseCurrency = baseCurrency,
                        monthlyExpenseBurn = Money(monthlyExpense, baseCurrency),
                        monthlyIncomeEstimate = Money(monthlyIncome, baseCurrency),
                        items = rows,
                        dueCount = dueTemplates.size,
                        activeAccounts = accounts,
                        activeCategories = categories,
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "No se pudieron cargar las plantillas recurrentes",
                    )
                }
            }
        }
    }

    fun selectFilter(filter: RecurringFilter) {
        _state.update { it.copy(filter = filter) }
    }

    fun processDueNow(onMutated: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                val summary = processDueTemplates(asOfDate = todayLocalDate())
                val count = summary.generatedEntryIds.size
                val msg = if (count > 0) {
                    "Se registraron $count movimientos pendientes"
                } else {
                    "No había movimientos pendientes por registrar"
                }
                _state.update { it.copy(statusMessage = msg, errorMessage = null) }
                refresh()
                if (count > 0) onMutated()
            }.onFailure { err ->
                _state.update { it.copy(errorMessage = err.message ?: "Error al procesar pendientes") }
            }
        }
    }

    fun create(
        name: String,
        rawAmount: String,
        direction: EntryDirection,
        accountId: String,
        categoryId: String?,
        frequency: RecurringFrequency,
        onSuccess: () -> Unit,
    ) {
        val parsed = parsePositive(rawAmount)
        if (parsed == null) {
            _state.update { it.copy(errorMessage = "Ingresa un monto mayor a cero") }
            return
        }
        val account = _state.value.activeAccounts.firstOrNull { it.id == accountId }
        if (account == null) {
            _state.update { it.copy(errorMessage = "Selecciona una cuenta válida") }
            return
        }
        viewModelScope.launch {
            val now = Clock.System.now()
            val today = todayLocalDate()
            val id = "rec-${now.toEpochMilliseconds()}"
            val result = createTemplate(
                id = id,
                name = name.trim(),
                amount = Money(parsed, account.currency),
                sourceId = if (direction == EntryDirection.EXPENSE) account.id else null,
                destinationId = if (direction == EntryDirection.INCOME) account.id else null,
                categoryId = categoryId,
                startDate = today,
                frequency = frequency,
                now = now,
            )
            when (result) {
                is CreateRecurringTemplateUseCase.Result.Created -> {
                    _state.update { it.copy(statusMessage = "Recurrente creado", errorMessage = null) }
                    refresh()
                    onSuccess()
                }
                CreateRecurringTemplateUseCase.Result.BlankName -> {
                    _state.update { it.copy(errorMessage = "Escribe un nombre para el recurrente") }
                }
                CreateRecurringTemplateUseCase.Result.InvalidAmount -> {
                    _state.update { it.copy(errorMessage = "El monto debe ser mayor a cero") }
                }
                CreateRecurringTemplateUseCase.Result.InvalidEndDate,
                CreateRecurringTemplateUseCase.Result.InvalidAccountReference,
                -> {
                    _state.update { it.copy(errorMessage = "Revisa la cuenta y fecha seleccionadas") }
                }
            }
        }
    }

    fun edit(
        templateId: String,
        name: String,
        rawAmount: String,
        currency: com.myfinances.money.CurrencyCode,
        categoryId: String?,
        frequency: RecurringFrequency,
        onSuccess: () -> Unit,
    ) {
        val parsed = parsePositive(rawAmount)
        if (parsed == null) {
            _state.update { it.copy(errorMessage = "Ingresa un monto mayor a cero") }
            return
        }
        viewModelScope.launch {
            val result = editTemplate(
                id = templateId,
                name = name.trim(),
                description = null,
                amount = Money(parsed, currency),
                categoryId = categoryId,
                endDate = null,
                frequency = frequency,
                now = Clock.System.now(),
            )
            when (result) {
                EditRecurringTemplateUseCase.Result.Updated -> {
                    _state.update { it.copy(statusMessage = "Recurrente actualizado", errorMessage = null) }
                    refresh()
                    onSuccess()
                }
                EditRecurringTemplateUseCase.Result.BlankName -> {
                    _state.update { it.copy(errorMessage = "Escribe un nombre válido") }
                }
                EditRecurringTemplateUseCase.Result.InvalidAmount -> {
                    _state.update { it.copy(errorMessage = "El monto debe ser mayor a cero") }
                }
                EditRecurringTemplateUseCase.Result.TemplateNotFound,
                EditRecurringTemplateUseCase.Result.InvalidEndDate,
                -> {
                    _state.update { it.copy(errorMessage = "No se pudo actualizar la plantilla") }
                }
            }
        }
    }

    fun pause(templateId: String) {
        viewModelScope.launch {
            pauseTemplate(templateId, Clock.System.now())
            _state.update { it.copy(statusMessage = "Plantilla pausada") }
            refresh()
        }
    }

    fun resume(templateId: String) {
        viewModelScope.launch {
            resumeTemplate(templateId, Clock.System.now())
            _state.update { it.copy(statusMessage = "Plantilla reactivada") }
            refresh()
        }
    }

    fun cancel(templateId: String) {
        viewModelScope.launch {
            cancelTemplate(templateId, Clock.System.now())
            _state.update { it.copy(statusMessage = "Plantilla cancelada") }
            refresh()
        }
    }

    fun clearMessage() {
        _state.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun normalizeToMonthly(amount: BigDecimal, frequency: RecurringFrequency): BigDecimal = when (frequency) {
        RecurringFrequency.DAILY -> amount * BigDecimal.fromInt(30)
        RecurringFrequency.WEEKLY -> amount * BigDecimal.fromInt(4)
        RecurringFrequency.BIWEEKLY -> amount * BigDecimal.fromInt(2)
        RecurringFrequency.MONTHLY -> amount
        RecurringFrequency.QUARTERLY -> amount.divide(BigDecimal.fromInt(3), MONTHLY_MODE)
        RecurringFrequency.SEMIANNUAL -> amount.divide(BigDecimal.fromInt(6), MONTHLY_MODE)
        RecurringFrequency.ANNUAL -> amount.divide(BigDecimal.fromInt(12), MONTHLY_MODE)
    }

    private fun todayLocalDate(): LocalDate =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

    private fun parsePositive(raw: String): BigDecimal? {
        val clean = raw.trim().replace(',', '.')
        if (clean.isEmpty()) return null
        val parsed = runCatching { BigDecimal.parseString(clean) }.getOrNull() ?: return null
        return if (parsed <= BigDecimal.ZERO) null else parsed
    }
}
