package com.myfinances.feature.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.domain.ActiveProfileConfig
import com.myfinances.ledger.domain.BalanceAlertService
import com.myfinances.ledger.domain.BalanceService
import com.myfinances.ledger.domain.PostingWithArchiveFlag
import com.myfinances.ledger.domain.Profile
import com.myfinances.ledger.domain.ReconciliationResult
import com.myfinances.ledger.domain.ReconciliationService
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.ledger.repository.ProfileRepository
import com.myfinances.ledger.usecase.ArchiveAccountUseCase
import com.myfinances.ledger.usecase.CreateAccountUseCase
import com.myfinances.ledger.usecase.CreateTransferResult
import com.myfinances.ledger.usecase.CreateTransferUseCase
import com.myfinances.ledger.usecase.EditAccountUseCase
import com.myfinances.ledger.usecase.TransferRequest
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class AccountsViewModel(
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val profileRepository: ProfileRepository,
    private val activeProfileConfig: ActiveProfileConfig,
    private val balanceService: BalanceService,
    private val reconciliationService: ReconciliationService,
    private val createAccountUseCase: CreateAccountUseCase,
    private val editAccountUseCase: EditAccountUseCase,
    private val archiveAccountUseCase: ArchiveAccountUseCase,
    private val createTransferUseCase: CreateTransferUseCase,
    private val balanceAlertService: BalanceAlertService = BalanceAlertService(),
) : ViewModel() {

    private val _state = MutableStateFlow(AccountsUiState())
    val state: StateFlow<AccountsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                accountRepository.getActive(),
                ledgerEntryRepository.getAll(),
                profileRepository.getActive(),
                activeProfileConfig.activeProfileIdFlow,
            ) { accounts, entries, profiles, activeProfileId ->
                val postings = entries.flatMap { entry ->
                    val archived = entry.archivedAt != null
                    entry.postings.map { posting ->
                        PostingWithArchiveFlag(posting = posting, entryIsArchived = archived)
                    }
                }
                val visibleAccounts = if (activeProfileId == null) {
                    accounts
                } else {
                    accounts.filter { it.profileId == activeProfileId }
                }
                val items = visibleAccounts.map { account ->
                    val balance = balanceService.calculateBalance(account, postings)
                    AccountBalanceItem(
                        account = account,
                        balance = balance,
                        alertLevel = balanceAlertService.classify(account, balance),
                    )
                }
                Triple(items, profiles, activeProfileId)
            }.collect { (items, profiles, activeProfileId) ->
                _state.update {
                    it.copy(
                        accounts = items,
                        profiles = profiles,
                        activeProfileId = activeProfileId,
                        isLoading = false,
                    )
                }
            }
        }
    }

    fun clearBanner() {
        _state.update { it.copy(message = null, errorMessage = null) }
    }

    fun createAccount(
        name: String,
        type: AccountType,
        currencyCode: String,
        openingBalanceRaw: String,
        profileId: String? = null,
        alertEnabled: Boolean = false,
        minimumBalanceRaw: String = "",
        onSuccess: (createdAccountId: String) -> Unit = {},
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            _state.update { it.copy(errorMessage = "Ingresa un nombre para la cuenta") }
            return
        }
        val openingAmount = parseDecimal(openingBalanceRaw) ?: BigDecimal.ZERO
        if (openingAmount < BigDecimal.ZERO) {
            _state.update { it.copy(errorMessage = "El saldo inicial debe ser mayor o igual a 0") }
            return
        }

        val resolvedProfileId = profileId ?: activeProfileConfig.activeProfileId ?: Profile.DEFAULT_PROFILE_ID
        val currency = CurrencyCode(currencyCode)
        val parsedMin = parseDecimal(minimumBalanceRaw)?.takeIf { it >= BigDecimal.ZERO }
        val effectiveAlertEnabled = alertEnabled && parsedMin != null
        val minimumMoney = if (effectiveAlertEnabled) Money(parsedMin!!, currency) else null

        viewModelScope.launch {
            val newAccountId = Uuid.random().toString()
            runCatching {
                val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
                createAccountUseCase(
                    Account(
                        id = newAccountId,
                        name = trimmedName,
                        accountType = type,
                        currency = currency,
                        openingBalance = Money(openingAmount, currency),
                        openingDate = today,
                        minimumBalance = minimumMoney,
                        alertEnabled = effectiveAlertEnabled,
                        profileId = resolvedProfileId,
                    ),
                )
            }.onSuccess {
                _state.update { it.copy(message = "Cuenta creada", errorMessage = null) }
                onSuccess(newAccountId)
            }.onFailure { err ->
                _state.update { it.copy(errorMessage = err.message ?: "No se pudo crear la cuenta") }
            }
        }
    }

    fun editAccount(
        accountId: String,
        name: String,
        type: AccountType,
        currencyCode: String? = null,
        profileId: String? = null,
        alertEnabled: Boolean = false,
        minimumBalanceRaw: String = "",
        onSuccess: () -> Unit = {},
    ) {
        val existingAccount = _state.value.accounts.firstOrNull { it.account.id == accountId }?.account
        val targetCurrency = currencyCode?.let(::CurrencyCode) ?: existingAccount?.currency
        val parsedMin = parseDecimal(minimumBalanceRaw)?.takeIf { it >= BigDecimal.ZERO }
        val effectiveAlertEnabled = alertEnabled && parsedMin != null
        val minimumMoney = if (effectiveAlertEnabled && targetCurrency != null) {
            Money(parsedMin!!, targetCurrency)
        } else {
            null
        }
        viewModelScope.launch {
            when (
                editAccountUseCase(
                    accountId = accountId,
                    name = name.trim(),
                    accountType = type,
                    currency = targetCurrency,
                    profileId = profileId,
                    updateAlert = true,
                    alertEnabled = effectiveAlertEnabled,
                    minimumBalance = minimumMoney,
                )
            ) {
                EditAccountUseCase.Result.Updated -> {
                    _state.update { it.copy(message = "Cuenta actualizada", errorMessage = null) }
                    onSuccess()
                }
                EditAccountUseCase.Result.BlankName -> _state.update {
                    it.copy(errorMessage = "Ingresa un nombre para la cuenta")
                }
                EditAccountUseCase.Result.AccountNotFound -> _state.update {
                    it.copy(errorMessage = "No se encontró la cuenta")
                }
            }
        }
    }

    fun archiveAccount(
        accountId: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            when (archiveAccountUseCase(accountId)) {
                ArchiveAccountUseCase.Result.Archived -> {
                    _state.update { it.copy(message = "Cuenta archivada", errorMessage = null) }
                    onSuccess()
                }
                ArchiveAccountUseCase.Result.CannotArchiveLastActiveAccount -> _state.update {
                    it.copy(errorMessage = "Debe quedar al menos una cuenta activa")
                }
            }
        }
    }

    fun transfer(
        sourceAccountId: String,
        destinationAccountId: String,
        sourceAmountRaw: String,
        destinationAmountRaw: String?,
        note: String? = null,
        onSuccess: () -> Unit = {},
    ) {
        val current = _state.value.accounts
        val source = current.firstOrNull { it.account.id == sourceAccountId }?.account
        val destination = current.firstOrNull { it.account.id == destinationAccountId }?.account
        if (source == null || destination == null) {
            _state.update { it.copy(errorMessage = "Selecciona cuenta origen y destino") }
            return
        }

        val sourceAmount = parseDecimal(sourceAmountRaw)
        if (sourceAmount == null || sourceAmount <= BigDecimal.ZERO) {
            _state.update { it.copy(errorMessage = "Ingresa un monto válido mayor a 0") }
            return
        }

        val sameCurrency = source.currency == destination.currency
        val destinationMoney = if (sameCurrency) {
            null
        } else {
            val destDecimal = destinationAmountRaw?.let(::parseDecimal)
            if (destDecimal == null || destDecimal <= BigDecimal.ZERO) {
                _state.update { it.copy(errorMessage = "Ingresa el monto recibido en ${destination.currency.value}") }
                return
            }
            Money(destDecimal, destination.currency)
        }

        viewModelScope.launch {
            val now = Clock.System.now()
            val result = createTransferUseCase(
                TransferRequest(
                    id = Uuid.random().toString(),
                    sourceAccountId = source.id,
                    destinationAccountId = destination.id,
                    sourceAmount = Money(sourceAmount, source.currency),
                    destinationCurrency = destination.currency,
                    destinationAmount = destinationMoney,
                    occurredAt = now,
                    payee = "${source.name} → ${destination.name}",
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    sourcePostingId = Uuid.random().toString(),
                    destinationPostingId = Uuid.random().toString(),
                ),
            )
            when (result) {
                is CreateTransferResult.Created -> {
                    _state.update { it.copy(message = "Transferencia registrada", errorMessage = null) }
                    onSuccess()
                }
                CreateTransferResult.SameAccount -> _state.update {
                    it.copy(errorMessage = "Origen y destino no pueden ser la misma cuenta")
                }
                CreateTransferResult.MissingConversionInfo -> _state.update {
                    it.copy(errorMessage = "Indica el monto destino para el cambio de moneda")
                }
                CreateTransferResult.InvalidAmount -> _state.update {
                    it.copy(errorMessage = "El monto debe ser mayor a 0")
                }
            }
        }
    }

    fun reconcile(accountId: String, realBalanceRaw: String, onSuccess: () -> Unit = {}) {
        val item = _state.value.accounts.firstOrNull { it.account.id == accountId } ?: return
        val realDecimal = parseDecimal(realBalanceRaw)
        if (realDecimal == null) {
            _state.update { it.copy(errorMessage = "Ingresa el saldo real actual") }
            return
        }

        viewModelScope.launch {
            val result = reconciliationService.reconcile(
                account = item.account,
                realBalance = Money(realDecimal, item.account.currency),
                derivedBalance = item.balance,
                at = Clock.System.now(),
            )
            when (result) {
                ReconciliationResult.NoAdjustmentNeeded -> _state.update {
                    it.copy(message = "El saldo ya coincide", errorMessage = null)
                }
                is ReconciliationResult.AdjustmentEntry -> {
                    ledgerEntryRepository.saveEntry(result.entry)
                    _state.update {
                        it.copy(message = "Saldo ajustado", errorMessage = null)
                    }
                    onSuccess()
                }
            }
        }
    }

    private fun parseDecimal(raw: String): BigDecimal? {
        val normalized = raw.trim().replace(',', '.')
        if (normalized.isEmpty() || normalized == "." || normalized == "-") return null
        return runCatching { BigDecimal.parseString(normalized) }.getOrNull()
    }
}
