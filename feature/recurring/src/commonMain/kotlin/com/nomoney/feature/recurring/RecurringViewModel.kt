package com.nomoney.feature.recurring

import com.nomoney.money.parsePositiveAmount
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.usecase.CreateTransactionUseCase
import com.nomoney.money.BaseCurrencyConfig
import com.nomoney.money.Money
import com.nomoney.recurring.domain.EntryDirection
import com.nomoney.recurring.domain.RecurringFrequency
import com.nomoney.recurring.domain.RecurringTemplateStatus
import com.nomoney.recurring.repository.RecurringTemplateRepository
import com.nomoney.recurring.usecase.CancelRecurringTemplateUseCase
import com.nomoney.recurring.usecase.CreateRecurringTemplateUseCase
import com.nomoney.recurring.usecase.EditRecurringTemplateUseCase
import com.nomoney.recurring.usecase.PauseRecurringTemplateUseCase
import com.nomoney.recurring.usecase.ProcessDueRecurringTemplatesUseCase
import com.nomoney.recurring.usecase.ResumeRecurringTemplateUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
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
    private val createTransaction: CreateTransactionUseCase,
    private val detectedSubscriptionsLoader: DetectedSubscriptionsLoader? = null,
) : ViewModel() {

    private val dismissedSubscriptionPayees = mutableSetOf<String>()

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
                        endDate = tpl.endDate,
                        installmentBadge = tpl.endDate?.let { end ->
                            "CUOTAS · FIN ${end.day}/${end.month.ordinal + 1}"
                        },
                        daysUntilNext = today.daysUntil(effectiveNext),
                        isDueNow = tpl.id in dueIds,
                    )
                }.sortedWith(compareByDescending<RecurringRowItem> { it.isDueNow }.thenBy { it.nextDate })

                val detected = runCatching {
                    detectedSubscriptionsLoader?.load().orEmpty()
                }.getOrDefault(emptyList())
                    .filterNot { it.payee.trim().lowercase() in dismissedSubscriptionPayees }

                _state.update {
                    it.copy(
                        isLoading = false,
                        baseCurrency = baseCurrency,
                        monthlyExpenseBurn = Money(monthlyExpense, baseCurrency),
                        monthlyIncomeEstimate = Money(monthlyIncome, baseCurrency),
                        items = rows,
                        dueCount = dueTemplates.size,
                        detectedSubscriptions = detected,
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
        val parsed = parsePositiveAmount(rawAmount)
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

    /**
     * Creates a BNPL / installment plan (Cashea, Krece, credit card, etc.):
     * 1. Records the down payment immediately as an expense (when > 0).
     * 2. Creates a bounded [RecurringTemplate] with exact BigDecimal installment amount and [endDate].
     */
    fun createInstallmentPlan(
        provider: String,
        concept: String,
        rawTotal: String,
        rawInitial: String,
        installmentCount: Int,
        frequency: RecurringFrequency,
        accountId: String,
        categoryId: String?,
        onSuccess: () -> Unit,
    ) {
        val cleanConcept = concept.trim()
        if (cleanConcept.isEmpty()) {
            _state.update { it.copy(errorMessage = "Escribe el concepto de la compra") }
            return
        }
        val total = parsePositiveAmount(rawTotal)
        if (total == null) {
            _state.update { it.copy(errorMessage = "Ingresa un monto total mayor a cero") }
            return
        }
        val initial = if (rawInitial.trim().isEmpty()) {
            BigDecimal.ZERO
        } else {
            val cleaned = rawInitial.trim().replace(',', '.')
            runCatching { BigDecimal.parseString(cleaned) }.getOrNull()?.takeIf { it >= BigDecimal.ZERO }
        }
        if (initial == null || initial >= total) {
            _state.update { it.copy(errorMessage = "La inicial debe ser menor al monto total") }
            return
        }
        if (installmentCount !in 2..36) {
            _state.update { it.copy(errorMessage = "Elige entre 2 y 36 cuotas") }
            return
        }
        val account = _state.value.activeAccounts.firstOrNull { it.id == accountId }
        if (account == null) {
            _state.update { it.copy(errorMessage = "Selecciona una cuenta válida") }
            return
        }

        val financed = total - initial
        val installmentAmount = financed.divide(
            BigDecimal.fromInt(installmentCount),
            DecimalMode(decimalPrecision = 12, roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO, scale = 2L),
        )
        if (installmentAmount <= BigDecimal.ZERO) {
            _state.update { it.copy(errorMessage = "Cada cuota debe ser mayor a cero") }
            return
        }

        val cleanProvider = provider.trim().ifEmpty { "Cuotas" }
        val templateName = "$cleanProvider · $cleanConcept"

        viewModelScope.launch {
            val now = Clock.System.now()
            val today = todayLocalDate()
            val firstDue = when (frequency) {
                RecurringFrequency.BIWEEKLY -> today.plus(14, DateTimeUnit.DAY)
                RecurringFrequency.WEEKLY -> today.plus(7, DateTimeUnit.DAY)
                else -> today.plus(1, DateTimeUnit.MONTH)
            }
            val endDate = when (frequency) {
                RecurringFrequency.BIWEEKLY -> firstDue.plus((installmentCount - 1) * 14, DateTimeUnit.DAY)
                RecurringFrequency.WEEKLY -> firstDue.plus((installmentCount - 1) * 7, DateTimeUnit.DAY)
                else -> firstDue.plus(installmentCount - 1, DateTimeUnit.MONTH)
            }

            if (initial > BigDecimal.ZERO) {
                val entryId = Uuid.random().toString()
                val roundedInitial = initial.roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)
                val entry = LedgerEntry(
                    id = entryId,
                    entryType = EntryType.EXPENSE,
                    postings = listOf(
                        Posting(
                            id = Uuid.random().toString(),
                            ledgerEntryId = entryId,
                            accountId = account.id,
                            amount = roundedInitial.negate(),
                            currency = account.currency,
                        ),
                    ),
                    occurredAt = now,
                    recordedAt = now,
                    payee = "$templateName (Inicial)",
                    note = "Inicial $cleanProvider · $installmentCount cuotas pendientes",
                    categoryId = categoryId,
                )
                runCatching { createTransaction(entry) }
            }

            val result = createTemplate(
                id = "bnpl-${now.toEpochMilliseconds()}",
                name = templateName,
                description = "CUOTAS · $cleanProvider · $installmentCount cuotas",
                amount = Money(installmentAmount, account.currency),
                sourceId = account.id,
                destinationId = null,
                categoryId = categoryId,
                startDate = firstDue,
                endDate = endDate,
                frequency = frequency,
                now = now,
            )
            when (result) {
                is CreateRecurringTemplateUseCase.Result.Created -> {
                    _state.update {
                        it.copy(
                            statusMessage = "Plan de $installmentCount cuotas creado",
                            errorMessage = null,
                        )
                    }
                    refresh()
                    onSuccess()
                }
                else -> {
                    _state.update { it.copy(errorMessage = "No se pudo crear el plan de cuotas") }
                }
            }
        }
    }

    fun edit(
        templateId: String,
        name: String,
        rawAmount: String,
        currency: com.nomoney.money.CurrencyCode,
        categoryId: String?,
        frequency: RecurringFrequency,
        onSuccess: () -> Unit,
    ) {
        val parsed = parsePositiveAmount(rawAmount)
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

    fun pause(templateId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (pauseTemplate(templateId, Clock.System.now())) {
                PauseRecurringTemplateUseCase.Result.Paused -> {
                    _state.update { it.copy(statusMessage = "Plantilla pausada", errorMessage = null) }
                    refresh()
                    onSuccess()
                }
                PauseRecurringTemplateUseCase.Result.TemplateNotFound -> {
                    _state.update { it.copy(statusMessage = null, errorMessage = "No se encontró la plantilla") }
                }
                PauseRecurringTemplateUseCase.Result.InvalidStatusTransition -> {
                    _state.update { it.copy(statusMessage = null, errorMessage = "No se puede pausar esta plantilla") }
                }
            }
        }
    }

    fun resume(templateId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (resumeTemplate(templateId, Clock.System.now())) {
                ResumeRecurringTemplateUseCase.Result.Resumed -> {
                    _state.update { it.copy(statusMessage = "Plantilla reactivada", errorMessage = null) }
                    refresh()
                    onSuccess()
                }
                ResumeRecurringTemplateUseCase.Result.TemplateNotFound -> {
                    _state.update { it.copy(statusMessage = null, errorMessage = "No se encontró la plantilla") }
                }
                ResumeRecurringTemplateUseCase.Result.InvalidStatusTransition -> {
                    _state.update { it.copy(statusMessage = null, errorMessage = "No se puede reactivar esta plantilla") }
                }
            }
        }
    }

    fun cancel(templateId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (cancelTemplate(templateId, Clock.System.now())) {
                CancelRecurringTemplateUseCase.Result.Cancelled -> {
                    _state.update { it.copy(statusMessage = "Plantilla cancelada", errorMessage = null) }
                    refresh()
                    onSuccess()
                }
                CancelRecurringTemplateUseCase.Result.TemplateNotFound -> {
                    _state.update { it.copy(statusMessage = null, errorMessage = "No se encontró la plantilla") }
                }
                CancelRecurringTemplateUseCase.Result.InvalidStatusTransition -> {
                    _state.update { it.copy(statusMessage = null, errorMessage = "No se puede cancelar esta plantilla") }
                }
            }
        }
    }

    fun dismissDetectedSubscription(payee: String) {
        dismissedSubscriptionPayees += payee.trim().lowercase()
        _state.update { current ->
            current.copy(
                detectedSubscriptions = current.detectedSubscriptions.filterNot {
                    it.payee.trim().lowercase() in dismissedSubscriptionPayees
                },
            )
        }
    }

    fun confirmDetectedSubscription(item: DetectedSubscription, onMutated: () -> Unit = {}) {
        val current = _state.value
        val account = current.activeAccounts.firstOrNull { it.currency == item.amount.currency }
            ?: current.activeAccounts.firstOrNull()
        if (account == null) {
            _state.update { it.copy(errorMessage = "Crea una cuenta activa antes de confirmar la suscripción") }
            return
        }
        viewModelScope.launch {
            val now = Clock.System.now()
            val today = todayLocalDate()
            val formattedName = item.payee.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase() else ch.toString()
            }
            val result = createTemplate(
                id = "sub-${now.toEpochMilliseconds()}",
                name = formattedName,
                amount = Money(item.amount.amount, account.currency),
                sourceId = account.id,
                destinationId = null,
                categoryId = null,
                startDate = today,
                frequency = RecurringFrequency.MONTHLY,
                now = now,
            )
            when (result) {
                is CreateRecurringTemplateUseCase.Result.Created -> {
                    dismissedSubscriptionPayees += item.payee.trim().lowercase()
                    _state.update { it.copy(statusMessage = "Suscripción confirmada: $formattedName", errorMessage = null) }
                    refresh()
                    onMutated()
                }
                else -> {
                    _state.update { it.copy(errorMessage = "No se pudo confirmar la suscripción") }
                }
            }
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
}
