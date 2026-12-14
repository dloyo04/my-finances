package com.myfinances.feature.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.goals.domain.GoalState
import com.myfinances.goals.repository.GoalContributionRepository
import com.myfinances.goals.usecase.ArchiveSavingsGoalUseCase
import com.myfinances.goals.usecase.CreateSavingsGoalUseCase
import com.myfinances.goals.usecase.EditSavingsGoalUseCase
import com.myfinances.goals.usecase.GetGoalProjectionUseCase
import com.myfinances.goals.usecase.GetGoalsUseCase
import com.myfinances.goals.usecase.RecordGoalContributionUseCase
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.money.BaseCurrencyConfig
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class GoalsViewModel(
    private val getGoals: GetGoalsUseCase,
    private val getGoalProjection: GetGoalProjectionUseCase,
    private val goalContributionRepository: GoalContributionRepository,
    private val createSavingsGoal: CreateSavingsGoalUseCase,
    private val editSavingsGoal: EditSavingsGoalUseCase,
    private val archiveSavingsGoal: ArchiveSavingsGoalUseCase,
    private val recordGoalContribution: RecordGoalContributionUseCase,
    private val accountRepository: AccountRepository,
    private val baseCurrencyConfig: BaseCurrencyConfig,
) : ViewModel() {

    private companion object {
        val PACE_MODE = DecimalMode(decimalPrecision = 12, roundingMode = RoundingMode.ROUND_HALF_TO_EVEN, scale = 4L)
    }

    private val _state = MutableStateFlow(
        GoalsUiState(
            baseCurrency = baseCurrencyConfig.baseCurrency,
            activeSavedTotal = Money.zero(baseCurrencyConfig.baseCurrency),
            activeTargetTotal = Money.zero(baseCurrencyConfig.baseCurrency),
        ),
    )
    val state: StateFlow<GoalsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val baseCurrency = baseCurrencyConfig.baseCurrency
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val today = todayLocalDate()
                val items = getGoals(asOf = today)
                val accounts = accountRepository.getActive().first()
                val activeGoals = items.filter { it.state == GoalState.Active }
                val completedGoals = items.filter { it.state == GoalState.Completed }
                val savedInBase = activeGoals
                    .filter { it.currentAmount.currency == baseCurrency }
                    .fold(Money.zero(baseCurrency)) { acc, goal -> acc + goal.currentAmount }
                val targetInBase = activeGoals
                    .filter { it.targetAmount.currency == baseCurrency }
                    .fold(Money.zero(baseCurrency)) { acc, goal -> acc + goal.targetAmount }

                val enriched = items.map { goal ->
                    val remaining = if (goal.targetAmount.currency == goal.currentAmount.currency) {
                        val diff = goal.targetAmount.amount - goal.currentAmount.amount
                        Money(if (diff > BigDecimal.ZERO) diff else BigDecimal.ZERO, goal.targetAmount.currency)
                    } else {
                        goal.targetAmount
                    }
                    val contributions = runCatching {
                        goalContributionRepository.getForGoal(goal.goalId).first()
                            .sortedByDescending { it.createdAt }
                    }.getOrDefault(emptyList())

                    val projection = when (val proj = getGoalProjection(goal.goalId, asOf = today)) {
                        is GetGoalProjectionUseCase.Result.Found -> proj.projection
                        GetGoalProjectionUseCase.Result.NotFound -> null
                    }

                    val requiredMonthly = goal.targetDate?.let { deadline ->
                        if (remaining.amount > BigDecimal.ZERO && deadline > today) {
                            val months = ((deadline.year - today.year) * 12 + (deadline.month.number - today.month.number))
                                .coerceAtLeast(1)
                            Money(
                                remaining.amount.divide(BigDecimal.fromInt(months), PACE_MODE),
                                goal.targetAmount.currency,
                            )
                        } else {
                            null
                        }
                    }

                    GoalEnrichedItem(
                        item = goal,
                        remainingAmount = remaining,
                        averageMonthlyContribution = projection?.averageMonthlyContribution
                            ?.takeIf { it.amount > BigDecimal.ZERO },
                        estimatedCompletionDate = projection?.estimatedCompletionDate,
                        requiredMonthlyToHitTarget = requiredMonthly,
                        contributions = contributions,
                    )
                }.sortedByDescending { it.item.percentComplete ?: BigDecimal.ZERO }

                _state.update {
                    it.copy(
                        isLoading = false,
                        baseCurrency = baseCurrency,
                        activeSavedTotal = savedInBase,
                        activeTargetTotal = targetInBase,
                        activeCount = activeGoals.size,
                        completedCount = completedGoals.size,
                        goals = enriched,
                        activeAccounts = accounts,
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "No se pudieron cargar las metas",
                    )
                }
            }
        }
    }

    fun selectFilter(filter: GoalsFilter) {
        _state.update { it.copy(filter = filter) }
    }

    fun create(
        name: String,
        rawTarget: String,
        currencyCode: CurrencyCode,
        linkedAccountId: String?,
        monthsAhead: Int?,
        onSuccess: () -> Unit,
    ) {
        val parsed = parsePositive(rawTarget)
        if (parsed == null) {
            _state.update { it.copy(errorMessage = "Ingresa una meta mayor a cero") }
            return
        }
        val effectiveCurrency = if (linkedAccountId != null) {
            _state.value.activeAccounts.firstOrNull { it.id == linkedAccountId }?.currency ?: currencyCode
        } else {
            currencyCode
        }
        val targetDate = monthsAhead?.let { todayLocalDate().plus(DatePeriod(months = it)) }

        viewModelScope.launch {
            val id = "goal-${Clock.System.now().toEpochMilliseconds()}"
            val result = createSavingsGoal(
                id = id,
                name = name.trim(),
                targetAmount = Money(parsed, effectiveCurrency),
                currentAmount = Money.zero(effectiveCurrency),
                targetDate = targetDate,
                accountId = linkedAccountId,
            )
            when (result) {
                is CreateSavingsGoalUseCase.Result.Created -> {
                    _state.update { it.copy(statusMessage = "Meta creada", errorMessage = null) }
                    refresh()
                    onSuccess()
                }
                CreateSavingsGoalUseCase.Result.BlankName -> {
                    _state.update { it.copy(errorMessage = "Escribe un nombre para la meta") }
                }
                CreateSavingsGoalUseCase.Result.InvalidTargetAmount -> {
                    _state.update { it.copy(errorMessage = "El monto objetivo debe ser mayor a cero") }
                }
                CreateSavingsGoalUseCase.Result.LinkedAccountNotFound -> {
                    _state.update { it.copy(errorMessage = "La cuenta seleccionada no existe") }
                }
                CreateSavingsGoalUseCase.Result.LinkedAccountCurrencyMismatch -> {
                    _state.update { it.copy(errorMessage = "La moneda debe coincidir con la cuenta vinculada") }
                }
            }
        }
    }

    fun edit(
        goalId: String,
        name: String,
        rawTarget: String,
        currencyCode: CurrencyCode,
        linkedAccountId: String?,
        targetDate: LocalDate?,
        onSuccess: () -> Unit,
    ) {
        val parsed = parsePositive(rawTarget)
        if (parsed == null) {
            _state.update { it.copy(errorMessage = "Ingresa un monto objetivo mayor a cero") }
            return
        }
        viewModelScope.launch {
            val result = editSavingsGoal(
                goalId = goalId,
                name = name.trim(),
                targetAmount = Money(parsed, currencyCode),
                targetDate = targetDate,
                accountId = linkedAccountId,
            )
            when (result) {
                EditSavingsGoalUseCase.Result.Updated -> {
                    _state.update { it.copy(statusMessage = "Meta actualizada", errorMessage = null) }
                    refresh()
                    onSuccess()
                }
                EditSavingsGoalUseCase.Result.BlankName -> {
                    _state.update { it.copy(errorMessage = "Escribe un nombre para la meta") }
                }
                EditSavingsGoalUseCase.Result.InvalidTargetAmount -> {
                    _state.update { it.copy(errorMessage = "El monto objetivo debe ser mayor a cero") }
                }
                EditSavingsGoalUseCase.Result.GoalNotFound,
                EditSavingsGoalUseCase.Result.LinkedAccountNotFound,
                EditSavingsGoalUseCase.Result.LinkedAccountCurrencyMismatch,
                -> {
                    _state.update { it.copy(errorMessage = "No se pudo actualizar la meta") }
                }
            }
        }
    }

    fun contribute(
        goalId: String,
        currency: CurrencyCode,
        rawAmount: String,
        isWithdrawal: Boolean,
        note: String,
        onSuccess: () -> Unit,
    ) {
        val parsed = parsePositive(rawAmount)
        if (parsed == null) {
            _state.update { it.copy(errorMessage = "Ingresa un monto mayor a cero") }
            return
        }
        val delta = if (isWithdrawal) parsed.negate() else parsed
        viewModelScope.launch {
            val now = Clock.System.now()
            val id = "contrib-${now.toEpochMilliseconds()}"
            val result = recordGoalContribution(
                id = id,
                goalId = goalId,
                delta = Money(delta, currency),
                note = note.trim().ifBlank { null },
                createdAt = now,
            )
            when (result) {
                is RecordGoalContributionUseCase.Result.Recorded -> {
                    _state.update {
                        it.copy(
                            statusMessage = if (isWithdrawal) "Retiro registrado" else "Aporte registrado",
                            errorMessage = null,
                        )
                    }
                    refresh()
                    onSuccess()
                }
                RecordGoalContributionUseCase.Result.LinkedGoal -> {
                    _state.update { it.copy(errorMessage = "Esta meta sigue automáticamente el saldo de su cuenta") }
                }
                RecordGoalContributionUseCase.Result.ArchivedGoal -> {
                    _state.update { it.copy(errorMessage = "No se puede aportar a una meta archivada") }
                }
                RecordGoalContributionUseCase.Result.GoalNotFound,
                RecordGoalContributionUseCase.Result.InvalidDelta,
                -> {
                    _state.update { it.copy(errorMessage = "No se pudo registrar el movimiento") }
                }
            }
        }
    }

    fun archive(goalId: String) {
        viewModelScope.launch {
            when (archiveSavingsGoal(goalId)) {
                ArchiveSavingsGoalUseCase.Result.Archived -> {
                    _state.update { it.copy(statusMessage = "Meta archivada", errorMessage = null) }
                    refresh()
                }
                ArchiveSavingsGoalUseCase.Result.GoalNotFound -> {
                    _state.update { it.copy(errorMessage = "No se encontró la meta") }
                }
            }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(statusMessage = null, errorMessage = null) }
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
