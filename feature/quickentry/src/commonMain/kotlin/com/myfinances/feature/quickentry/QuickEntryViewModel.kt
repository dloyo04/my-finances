package com.myfinances.feature.quickentry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.categorization.repository.CategoryRepository
import com.myfinances.categorization.usecase.CreateCategoryUseCase
import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
import com.myfinances.ledger.domain.ActiveProfileConfig
import com.myfinances.ledger.domain.CategoryAllocation
import com.myfinances.ledger.domain.DebtDirection
import com.myfinances.ledger.domain.DebtInfo
import com.myfinances.ledger.domain.DebtStatus
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.usecase.CreateTransactionUseCase
import com.myfinances.ledger.usecase.CreateTransferResult
import com.myfinances.ledger.usecase.CreateTransferUseCase
import com.myfinances.ledger.usecase.TransferRequest
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private val rateCalcMode = DecimalMode(decimalPrecision = 8, roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)

@OptIn(ExperimentalUuidApi::class)
class QuickEntryViewModel(
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val quoteRepository: ExchangeRateQuoteRepository,
    private val activeProfileConfig: ActiveProfileConfig,
    private val createTransactionUseCase: CreateTransactionUseCase,
    private val createTransferUseCase: CreateTransferUseCase,
    private val createCategoryUseCase: CreateCategoryUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(QuickEntryUiState())
    val state: StateFlow<QuickEntryUiState> = _state.asStateFlow()

    private var pendingPrefill: QuickEntryPrefill? = null

    init {
        viewModelScope.launch {
            combine(
                accountRepository.getActive(),
                categoryRepository.getActive(),
                quoteRepository.getAllQuotes(),
                activeProfileConfig.activeProfileIdFlow,
            ) { allAccounts, categories, quotes, activeProfileId ->
                val accounts = if (activeProfileId == null) {
                    allAccounts
                } else {
                    val scoped = allAccounts.filter { it.profileId == activeProfileId }
                    scoped.ifEmpty { allAccounts }
                }
                val bcvUsd = quotes.filter { it.sourceId == "default-bcv" }.maxByOrNull { it.effectiveDate }?.rate
                val usdt = (
                    quotes.filter { it.sourceId == "default-binance-usdt" }.maxByOrNull { it.effectiveDate }
                        ?: quotes.filter { it.sourceId == "default-paralelo" }.maxByOrNull { it.effectiveDate }
                    )?.rate
                Triple(accounts, categories, bcvUsd to usdt)
            }.collect { (accounts, categories, rates) ->
                _state.update { current ->
                    val prefill = pendingPrefill
                    val mode = prefill?.mode ?: current.mode
                    val desiredCurrency = prefill?.currencyCode ?: current.currencyCode
                    val matchedAccount = prefill?.accountName?.let { name ->
                        accounts.firstOrNull { it.name.equals(name, ignoreCase = true) }
                    }
                        ?: prefill?.favoriteAccountId?.let { favId ->
                            accounts.firstOrNull { it.id == favId }
                        }
                        ?: accounts.firstOrNull { it.id == current.selectedAccountId }
                        ?: accounts.firstOrNull { it.currency.value == desiredCurrency }
                        ?: accounts.firstOrNull()

                    val destAccount = accounts.firstOrNull { it.id == current.destinationAccountId && it.id != matchedAccount?.id }
                        ?: accounts.firstOrNull { it.id != matchedAccount?.id }

                    val targetKind = if (mode == QuickEntryMode.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
                    val filteredCats = categories.filter { it.kind == targetKind }
                    val matchedCategory = prefill?.categoryName?.let { name ->
                        filteredCats.firstOrNull { it.name.contains(name, ignoreCase = true) }
                    }
                        ?: filteredCats.firstOrNull { it.id == current.selectedCategoryId }
                        ?: filteredCats.firstOrNull { it.parentId == null }
                        ?: filteredCats.firstOrNull()

                    if (accounts.isNotEmpty() && prefill != null) {
                        pendingPrefill = null
                    }

                    current.copy(
                        mode = mode,
                        rawAmount = prefill?.amount?.takeIf { it.isNotBlank() } ?: current.rawAmount,
                        currencyCode = matchedAccount?.currency?.value ?: desiredCurrency,
                        accounts = accounts,
                        selectedAccountId = matchedAccount?.id,
                        destinationAccountId = destAccount?.id,
                        categories = categories,
                        selectedCategoryId = matchedCategory?.id,
                        bcvUsdRate = rates.first,
                        usdtRate = rates.second,
                    )
                }
            }
        }
    }

    fun applyPrefill(prefill: QuickEntryPrefill) {
        pendingPrefill = prefill
        val current = _state.value
        if (current.accounts.isNotEmpty()) {
            val matchedAccount = prefill.accountName?.let { name ->
                current.accounts.firstOrNull { it.name.equals(name, ignoreCase = true) }
            }
                ?: prefill.favoriteAccountId?.takeIf { prefill.amount.isBlank() }?.let { favId ->
                    current.accounts.firstOrNull { it.id == favId }
                }
                ?: current.accounts.firstOrNull { it.currency.value == prefill.currencyCode }
                ?: current.accounts.firstOrNull()
            val targetKind = if (prefill.mode == QuickEntryMode.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
            val filteredCats = current.categories.filter { it.kind == targetKind }
            val matchedCategory = prefill.categoryName?.let { name ->
                filteredCats.firstOrNull { it.name.contains(name, ignoreCase = true) }
            } ?: filteredCats.firstOrNull { it.parentId == null } ?: filteredCats.firstOrNull()

            pendingPrefill = null
            _state.update {
                it.copy(
                    mode = prefill.mode,
                    rawAmount = prefill.amount.ifBlank { "0" },
                    currencyCode = matchedAccount?.currency?.value ?: prefill.currencyCode,
                    selectedAccountId = matchedAccount?.id,
                    selectedCategoryId = matchedCategory?.id,
                    errorMessage = null,
                )
            }
        }
    }

    fun applyTemplate(template: QuickEntryTemplate) {
        applyPrefill(
            QuickEntryPrefill(
                mode = QuickEntryMode.EXPENSE,
                amount = template.amount,
                currencyCode = template.currency,
                categoryName = template.categoryName,
            ),
        )
    }

    fun setMode(mode: QuickEntryMode) {
        _state.update { current ->
            val targetKind = if (mode == QuickEntryMode.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
            val cat = current.categories.firstOrNull { it.kind == targetKind && it.parentId == null }
                ?: current.categories.firstOrNull { it.kind == targetKind }
            current.copy(
                mode = mode,
                selectedCategoryId = cat?.id,
                splitAllocations = emptyList(),
                errorMessage = null,
            )
        }
    }

    fun setCurrency(currencyCode: String) {
        _state.update { current ->
            val matchedAccount = current.accounts.firstOrNull { it.currency.value == currencyCode }
                ?: current.accounts.firstOrNull { it.id == current.selectedAccountId }
            current.copy(
                currencyCode = currencyCode,
                selectedAccountId = matchedAccount?.id,
                errorMessage = null,
            )
        }
    }

    fun toggleRateSource() {
        _state.update { current ->
            val next = if (current.rateSource == QuickEntryRateSource.BCV) {
                QuickEntryRateSource.USDT
            } else {
                QuickEntryRateSource.BCV
            }
            current.copy(rateSource = next)
        }
    }

    fun selectAccount(accountId: String) {
        _state.update { current ->
            val acc = current.accounts.firstOrNull { it.id == accountId } ?: return@update current
            val newDest = if (current.destinationAccountId == accountId) {
                current.accounts.firstOrNull { it.id != accountId }?.id
            } else {
                current.destinationAccountId
            }
            current.copy(
                selectedAccountId = acc.id,
                destinationAccountId = newDest,
                currencyCode = acc.currency.value,
                errorMessage = null,
            )
        }
    }

    fun selectDestinationAccount(accountId: String) {
        _state.update { it.copy(destinationAccountId = accountId, errorMessage = null) }
    }

    fun selectCategory(categoryId: String) {
        _state.update { it.copy(selectedCategoryId = categoryId, splitAllocations = emptyList(), errorMessage = null) }
    }

    fun addTag(rawTag: String) {
        val clean = rawTag.trim()
        if (clean.isEmpty()) return
        _state.update { current ->
            if (clean in current.tags) current else current.copy(tags = current.tags + clean, errorMessage = null)
        }
    }

    fun removeTag(tag: String) {
        _state.update { current -> current.copy(tags = current.tags.filterNot { it == tag }) }
    }

    fun setDebt(enabled: Boolean, direction: DebtDirection, counterparty: String) {
        _state.update {
            it.copy(
                debtEnabled = enabled,
                debtDirection = direction,
                debtCounterparty = counterparty.trim(),
                errorMessage = null,
            )
        }
    }

    fun setSplitAllocations(allocations: List<QuickEntrySplitDraft>) {
        _state.update { it.copy(splitAllocations = allocations, errorMessage = null) }
    }

    fun createInlineCategory(
        name: String,
        parentId: String?,
        onResult: (error: String?) -> Unit,
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            onResult("Ingresa un nombre")
            return
        }
        val current = _state.value
        val kind = if (current.mode == QuickEntryMode.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
        viewModelScope.launch {
            val newId = "ucat-" + Clock.System.now().toEpochMilliseconds().toString(36) +
                "-" + Random.nextInt(0x10000, 0xFFFFF).toString(16)
            when (
                createCategoryUseCase(
                    id = newId,
                    name = trimmed,
                    parentId = parentId,
                    kind = kind,
                    icon = null,
                    color = null,
                )
            ) {
                is CreateCategoryUseCase.Result.Created -> {
                    _state.update { it.copy(selectedCategoryId = newId, errorMessage = null) }
                    onResult(null)
                }
                CreateCategoryUseCase.Result.DuplicateSiblingName -> onResult("Ya existe esa categoría")
                CreateCategoryUseCase.Result.MaxDepthExceeded -> onResult("Profundidad máxima alcanzada")
                else -> onResult("No se pudo crear la categoría")
            }
        }
    }

    fun pressKey(key: String) {
        _state.update { current ->
            val next = when (key) {
                "C" -> "0"
                "del" -> if (current.rawAmount.length > 1) current.rawAmount.dropLast(1) else "0"
                "." -> if ('.' in current.rawAmount) current.rawAmount else "${current.rawAmount}."
                "00" -> when {
                    current.rawAmount == "0" -> "0"
                    current.rawAmount.length <= 8 -> current.rawAmount + "00"
                    else -> current.rawAmount
                }
                else -> when {
                    current.rawAmount == "0" -> key
                    current.rawAmount.length < 10 -> current.rawAmount + key
                    else -> current.rawAmount
                }
            }
            current.copy(rawAmount = next, errorMessage = null)
        }
    }

    fun clearAmount() {
        _state.update { it.copy(rawAmount = "0", errorMessage = null) }
    }

    fun toggleNoteInput() {
        _state.update { it.copy(showNoteInput = !it.showNoteInput) }
    }

    fun setNote(value: String) {
        _state.update { it.copy(note = value, errorMessage = null) }
    }

    fun setDateTime(dayOffset: Int, hour: Int?, minute: Int?) {
        _state.update {
            it.copy(
                dayOffset = dayOffset,
                selectedHour = hour,
                selectedMinute = minute,
                errorMessage = null,
            )
        }
    }

    fun save(onSaved: () -> Unit) {
        val current = _state.value
        val parsed = runCatching { BigDecimal.parseString(current.rawAmount) }.getOrNull()
        if (parsed == null || parsed <= BigDecimal.ZERO) {
            _state.update { it.copy(errorMessage = "Ingresa un monto mayor a 0") }
            return
        }

        val sourceAccount = current.accounts.firstOrNull { it.id == current.selectedAccountId }
        if (sourceAccount == null) {
            _state.update { it.copy(errorMessage = "Crea o selecciona una cuenta primero") }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            val now = Clock.System.now()
            val tz = TimeZone.currentSystemDefault()
            val baseInstant = if (current.dayOffset == 0) now else now + current.dayOffset.days
            val occurredAt = if (current.selectedHour != null && current.selectedMinute != null) {
                val baseDate = baseInstant.toLocalDateTime(tz).date
                LocalDateTime(
                    year = baseDate.year,
                    month = baseDate.month,
                    day = baseDate.day,
                    hour = current.selectedHour.coerceIn(0, 23),
                    minute = current.selectedMinute.coerceIn(0, 59),
                ).toInstant(tz)
            } else {
                baseInstant
            }
            val cleanNote = current.note.trim().takeIf { it.isNotEmpty() }

            if (current.mode == QuickEntryMode.TRANSFER) {
                val destAccount = current.accounts.firstOrNull { it.id == current.destinationAccountId }
                if (destAccount == null || destAccount.id == sourceAccount.id) {
                    _state.update {
                        it.copy(isSaving = false, errorMessage = "Selecciona una cuenta destino distinta")
                    }
                    return@launch
                }

                val activeRate = if (current.rateSource == QuickEntryRateSource.USDT) {
                    current.usdtRate ?: current.bcvUsdRate
                } else {
                    current.bcvUsdRate
                }
                val rate = resolveCrossRate(
                    from = sourceAccount.currency,
                    to = destAccount.currency,
                    bcvUsd = activeRate,
                    usdt = current.usdtRate,
                )

                val result = createTransferUseCase(
                    TransferRequest(
                        id = Uuid.random().toString(),
                        sourceAccountId = sourceAccount.id,
                        destinationAccountId = destAccount.id,
                        sourceAmount = Money(parsed, sourceAccount.currency),
                        destinationCurrency = destAccount.currency,
                        rate = rate,
                        occurredAt = occurredAt,
                        payee = "${sourceAccount.name} → ${destAccount.name}",
                        note = cleanNote,
                        sourcePostingId = Uuid.random().toString(),
                        destinationPostingId = Uuid.random().toString(),
                    ),
                )
                when (result) {
                    is CreateTransferResult.Created -> {
                        _state.update {
                            it.copy(
                                isSaving = false,
                                rawAmount = "0",
                                note = "",
                                dayOffset = 0,
                                selectedHour = null,
                                selectedMinute = null,
                                showNoteInput = false,
                            )
                        }
                        onSaved()
                    }
                    else -> _state.update {
                        it.copy(isSaving = false, errorMessage = "Sincroniza tasas antes de cambiar entre monedas")
                    }
                }
                return@launch
            }

            // INCOME or EXPENSE
            val entryType = if (current.mode == QuickEntryMode.INCOME) EntryType.INCOME else EntryType.EXPENSE
            val postingAmount = if (entryType == EntryType.EXPENSE) parsed.negate() else parsed
            val category = current.categories.firstOrNull { it.id == current.selectedCategoryId }

            // Validate Debt Mode if enabled
            val debtInfo = if (current.debtEnabled) {
                val cp = current.debtCounterparty.trim()
                if (cp.isEmpty()) {
                    _state.update {
                        it.copy(isSaving = false, errorMessage = "Indica la persona o contraparte de la deuda")
                    }
                    return@launch
                }
                DebtInfo(
                    direction = current.debtDirection,
                    counterpartyName = cp,
                    status = DebtStatus.OPEN,
                    settledAt = null,
                )
            } else {
                null
            }

            // Validate split allocations if enabled (2+ slices summing exactly to posting amount)
            val allocations: List<CategoryAllocation> = if (current.splitAllocations.isNotEmpty()) {
                if (current.splitAllocations.size < 2) {
                    _state.update {
                        it.copy(isSaving = false, errorMessage = "Una división requiere al menos 2 categorías")
                    }
                    return@launch
                }
                val parsedAllocations = current.splitAllocations.mapNotNull { draft ->
                    val sliceAmt = runCatching { BigDecimal.parseString(draft.rawAmount.trim().replace(',', '.')) }.getOrNull()
                    if (sliceAmt == null || sliceAmt <= BigDecimal.ZERO) {
                        null
                    } else {
                        CategoryAllocation(
                            categoryId = draft.categoryId,
                            amount = Money(sliceAmt, sourceAccount.currency),
                        )
                    }
                }
                if (parsedAllocations.size != current.splitAllocations.size) {
                    _state.update {
                        it.copy(isSaving = false, errorMessage = "Cada parte de la división debe ser mayor a 0")
                    }
                    return@launch
                }
                val sum = parsedAllocations.fold(BigDecimal.ZERO) { acc, item -> acc + item.amount.amount }
                if (sum.compareTo(parsed) != 0) {
                    _state.update {
                        it.copy(isSaving = false, errorMessage = "La suma de la división debe coincidir con el total")
                    }
                    return@launch
                }
                parsedAllocations
            } else {
                emptyList()
            }

            val entryId = Uuid.random().toString()
            val entry = LedgerEntry(
                id = entryId,
                entryType = entryType,
                postings = listOf(
                    Posting(
                        id = Uuid.random().toString(),
                        ledgerEntryId = entryId,
                        accountId = sourceAccount.id,
                        amount = postingAmount,
                        currency = sourceAccount.currency,
                    ),
                ),
                occurredAt = occurredAt,
                recordedAt = now,
                payee = cleanNote ?: debtInfo?.counterpartyName ?: category?.name,
                categoryId = if (allocations.isNotEmpty()) null else category?.id,
                note = cleanNote,
                categoryAllocations = allocations,
                tags = current.tags,
                debtInfo = debtInfo,
            )

            runCatching { createTransactionUseCase(entry) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            isSaving = false,
                            rawAmount = "0",
                            note = "",
                            tags = emptyList(),
                            splitAllocations = emptyList(),
                            debtEnabled = false,
                            debtCounterparty = "",
                            dayOffset = 0,
                            selectedHour = null,
                            selectedMinute = null,
                            showNoteInput = false,
                        )
                    }
                    onSaved()
                }
                .onFailure { err ->
                    _state.update { it.copy(isSaving = false, errorMessage = err.message ?: "Error al guardar") }
                }
        }
    }

    private fun resolveCrossRate(
        from: CurrencyCode,
        to: CurrencyCode,
        bcvUsd: BigDecimal?,
        usdt: BigDecimal?,
    ): BigDecimal? {
        if (from == to) return BigDecimal.ONE
        val ves = CurrencyCode("VES")
        val usd = CurrencyCode("USD")
        val usdtCode = CurrencyCode("USDT")
        return when {
            from == usd && to == ves -> bcvUsd
            from == ves && to == usd -> bcvUsd?.takeIf { it > BigDecimal.ZERO }?.let { BigDecimal.ONE.divide(it, rateCalcMode) }
            from == usdtCode && to == ves -> usdt ?: bcvUsd
            from == ves && to == usdtCode -> (usdt ?: bcvUsd)?.takeIf { it > BigDecimal.ZERO }?.let { BigDecimal.ONE.divide(it, rateCalcMode) }
            from == usd && to == usdtCode -> if (bcvUsd != null && usdt != null && usdt > BigDecimal.ZERO) {
                bcvUsd.divide(usdt, rateCalcMode)
            } else {
                BigDecimal.ONE
            }
            from == usdtCode && to == usd -> if (bcvUsd != null && usdt != null && bcvUsd > BigDecimal.ZERO) {
                usdt.divide(bcvUsd, rateCalcMode)
            } else {
                BigDecimal.ONE
            }
            else -> null
        }
    }
}
