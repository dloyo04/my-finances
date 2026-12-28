package com.nomoney.feature.quickentry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.categorization.domain.CategoryKind
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.categorization.usecase.CreateCategoryUseCase
import com.nomoney.exchange.repository.ExchangeRateQuoteRepository
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.domain.CategoryAllocation
import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtInfo
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.domain.DebtMovementKind
import com.nomoney.ledger.domain.DebtStatus
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ingestion.domain.ConfirmedCategory
import com.nomoney.ingestion.domain.HistoryCategorySuggester
import com.nomoney.ingestion.domain.MovementKind
import com.nomoney.ingestion.domain.LocalFinancialModel
import com.nomoney.categorization.domain.Category
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.SourceOfEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.DebtRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.ledger.usecase.CreateTransactionUseCase
import com.nomoney.ledger.usecase.CreateTransferResult
import com.nomoney.ledger.usecase.CreateTransferUseCase
import com.nomoney.ledger.usecase.TransferRequest
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private val rateCalcMode = DecimalMode(decimalPrecision = 8, roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)

@OptIn(ExperimentalUuidApi::class)
class QuickEntryViewModel(
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val categoryRepository: CategoryRepository,
    private val quoteRepository: ExchangeRateQuoteRepository,
    private val activeProfileConfig: ActiveProfileConfig,
    private val createTransactionUseCase: CreateTransactionUseCase,
    private val createTransferUseCase: CreateTransferUseCase,
    private val createCategoryUseCase: CreateCategoryUseCase,
    private val clock: Clock = Clock.System,
    private val localModel: LocalFinancialModel? = null,
    private val historyDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val debtRepository: DebtRepository? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(QuickEntryUiState())
    val state: StateFlow<QuickEntryUiState> = _state.asStateFlow()

    private var pendingPrefill: QuickEntryPrefill? = null
    private data class SuggestionInput(
        val note: String, val mode: QuickEntryMode,
        val categoryHint: String?,
    )

    init {
        viewModelScope.launch {
            ledgerEntryRepository.getAll().collect { entries ->
                val tagCounts = linkedMapOf<String, Int>()
                entries
                    .asSequence()
                    .filter { it.archivedAt == null }
                    .flatMap { it.tags.asSequence() }
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { tag -> tagCounts[tag] = (tagCounts[tag] ?: 0) + 1 }
                val sortedTags = tagCounts.entries
                    .sortedByDescending { it.value }
                    .map { it.key }
                _state.update { it.copy(existingTags = sortedTags) }
            }
        }

        viewModelScope.launch {
            val choices = state.map { it.accounts to it.categories }.distinctUntilChanged()
            val indexed = combine(choices, ledgerEntryRepository.getAll(), activeProfileConfig.activeProfileIdFlow) {
                (accounts, categories), entries, profile ->
                if (profile == null) return@combine null
                val context = quickEntryDraftContext(profile, accounts, categories)
                val scopedIds = context.accounts.map { it.id }.toSet()
                val history = entries.mapNotNull { entry ->
                    if (entry.archivedAt != null || entry.postings.singleOrNull()?.accountId !in scopedIds) return@mapNotNull null
                    val category = entry.categoryId ?: return@mapNotNull null
                    val note = entry.note?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val kind = when (entry.entryType) {
                        EntryType.INCOME -> MovementKind.INCOME
                        EntryType.EXPENSE -> MovementKind.EXPENSE
                        else -> return@mapNotNull null
                    }
                    ConfirmedCategory(profile, kind, note, category)
                }
                context to HistoryCategorySuggester.index(context, history)
            }.flowOn(historyDispatcher)
            val input = state.map { SuggestionInput(it.note, it.mode, it.review?.categoryId) }.distinctUntilChanged()
            combine(input, indexed, activeProfileConfig.activeProfileIdFlow) { current, index, profile ->
                current to index?.takeIf { it.first.profileId == profile }
            }.collectLatest { (current, index) ->
                _state.update { it.copy(suggestedCategoryIds = emptyList(), isSuggestingCategories = false) }
                if (index == null || current.mode == QuickEntryMode.TRANSFER || current.note.isBlank()) return@collectLatest
                val (context, history) = index
                val profile = context.profileId
                if (activeProfileConfig.activeProfileId != profile) return@collectLatest
                val kind = if (current.mode == QuickEntryMode.INCOME) MovementKind.INCOME else MovementKind.EXPENSE
                val allowed = context.categories.filter { kind in it.kinds }.map { it.id }.toSet()
                val confirmed = history.suggest(current.note, kind)
                val suggested = (listOfNotNull(current.categoryHint) + confirmed).filter { it in allowed }.distinct().take(3)
                _state.update { it.copy(suggestedCategoryIds = suggested) }
                if (suggested.isEmpty() && allowed.isNotEmpty() && localModel != null && current.note.trim().length >= 3) {
                    // A local model cold-load is expensive; wait for a clear typing pause before invoking it.
                    delay(1_200)
                    _state.update { it.copy(isSuggestingCategories = true) }
                    val ids = try { localModel.suggestCategories(current.note, kind, context) }
                        catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Throwable) { emptyList() }
                        finally { _state.update { it.copy(isSuggestingCategories = false) } }
                    if (activeProfileConfig.activeProfileId == profile && _state.value.note == current.note &&
                        _state.value.mode == current.mode) {
                        _state.update { it.copy(suggestedCategoryIds = ids.filter { id -> id in allowed }.distinct().take(3)) }
                    }
                }
            }
        }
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
                    val review = current.review
                    if (review != null) {
                        val scoped = accounts.filter { it.profileId == review.profileId && it.profileId == activeProfileConfig.activeProfileId &&
                            it.currency.value == review.currency && (!review.fromStatement || it.id == review.accountId) }
                        val selected = scoped.firstOrNull { it.id == current.selectedAccountId }
                            ?: scoped.firstOrNull { it.id == review.accountId }
                        return@update current.copy(
                            accounts = scoped, categories = categories, selectedAccountId = selected?.id,
                            selectedCategoryId = current.selectedCategoryId?.takeIf { id -> categories.any { it.id == id } },
                            bcvUsdRate = rates.first, usdtRate = rates.second,
                        )
                    }
                    val prefill = pendingPrefill
                    val mode = prefill?.mode ?: current.mode
                    val desiredCurrency = prefill?.currencyCode ?: current.currencyCode
                    val matchedAccount = prefill?.accountName?.let { name ->
                        accounts.firstOrNull {
                            it.name.equals(name, ignoreCase = true) ||
                                it.name.contains(name, ignoreCase = true) ||
                                name.contains(it.name, ignoreCase = true)
                        }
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
                        note = prefill?.note?.takeIf { it.isNotBlank() } ?: current.note,
                        showNoteInput = !prefill?.note.isNullOrBlank() || current.showNoteInput,
                        bcvUsdRate = rates.first,
                        usdtRate = rates.second,
                    )
                }
            }
        }
    }

    fun applyPrefill(prefill: QuickEntryPrefill) {
        val review = prefill.review
        if (review != null) {
            pendingPrefill = null
            _state.update { current ->
                val scoped = current.accounts.filter { it.profileId == review.profileId &&
                    it.profileId == activeProfileConfig.activeProfileId && it.currency.value == review.currency &&
                    (!review.fromStatement || it.id == review.accountId) }
                current.copy(
                    review = review, mode = prefill.mode, rawAmount = prefill.amount.ifBlank { "0" },
                    currencyCode = review.currency, accounts = scoped,
                    selectedAccountId = scoped.firstOrNull { it.id == review.accountId }?.id,
                    selectedCategoryId = null, destinationAccountId = null, splitAllocations = emptyList(),
                    note = prefill.note.orEmpty(), showNoteInput = true, selectedDate = review.date,
                    selectedHour = null, selectedMinute = null, errorMessage = null,
                )
            }
            return
        }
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
                    note = prefill.note.orEmpty(),
                    showNoteInput = !prefill.note.isNullOrBlank(),
                    errorMessage = null,
                )
            }
        }
    }

    fun applyTemplate(template: QuickEntryTemplate) {
        if (_state.value.review != null) return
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
            if (current.review != null && (mode == QuickEntryMode.TRANSFER || current.review.fromStatement)) return@update current

            val targetKind = if (mode == QuickEntryMode.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
            val cat = current.categories.firstOrNull { it.kind == targetKind && it.parentId == null }
                ?: current.categories.firstOrNull { it.kind == targetKind }
            current.copy(
                mode = mode,
                selectedCategoryId = if (current.review != null) null else cat?.id,
                splitAllocations = emptyList(),
                errorMessage = null,
            )
        }
    }

    fun setCurrency(currencyCode: String) {
        _state.update { current ->
            if (current.review != null) return@update current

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
        _state.update {
            it.copy(
                destinationAccountId = accountId,
                transferReceivedRaw = "",
                transferFeeRaw = "",
                errorMessage = null,
            )
        }
    }

    fun setTransferReceivedRaw(value: String) {
        _state.update { it.copy(transferReceivedRaw = sanitizeDecimalInput(value), errorMessage = null) }
    }

    fun setTransferFeeRaw(value: String) {
        _state.update { it.copy(transferFeeRaw = sanitizeDecimalInput(value), errorMessage = null) }
    }

    private fun sanitizeDecimalInput(raw: String): String {
        val normalized = raw.replace(',', '.')
        val sb = StringBuilder()
        var hasDot = false
        for (ch in normalized) {
            if (ch.isDigit()) {
                sb.append(ch)
            } else if (ch == '.' && !hasDot) {
                hasDot = true
                sb.append(ch)
            }
        }
        return sb.toString().take(12)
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

    fun setDateTime(date: LocalDate, hour: Int?, minute: Int?) {
        _state.update {
            it.copy(
                selectedDate = date,
                selectedHour = hour,
                selectedMinute = minute,
                errorMessage = null,
            )
        }
    }

    fun save(onSaved: () -> Unit) {
        val current = _state.value
        if (current.isSaving) return
        val review = current.review
        if (review != null) {
            if (review.profileId == null || review.profileId != activeProfileConfig.activeProfileId ||
                current.mode == QuickEntryMode.TRANSFER || current.currencyCode != review.currency ||
                (review.fromStatement && current.selectedAccountId != review.accountId)) {
                _state.update { it.copy(errorMessage = "Verifica el perfil y la cuenta del borrador") }
                return
            }
            val category = current.categories.firstOrNull { it.id == current.selectedCategoryId }
            val targetKind = if (current.mode == QuickEntryMode.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
            if (category == null || category.archivedAt != null || category.kind !in setOf(targetKind, CategoryKind.BOTH) ||
                current.splitAllocations.isNotEmpty() || current.debtEnabled) {
                _state.update { it.copy(errorMessage = "Selecciona una categoría válida antes de guardar") }
                return
            }
        }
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

        _state.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            if (review != null) {
                val live = try { accountRepository.getById(sourceAccount.id) to current.selectedCategoryId?.let { categoryRepository.getById(it) } }
                    catch (cancelled: CancellationException) { throw cancelled }
                    catch (_: Exception) {
                        _state.update { it.copy(isSaving = false, errorMessage = "No se pudo comprobar el borrador") }
                        return@launch
                    }
                val (liveAccount, liveCategory) = live
                val targetKind = if (current.mode == QuickEntryMode.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
                if (liveAccount == null || liveAccount.archivedAt != null || liveAccount.profileId != review.profileId ||
                    liveAccount.currency.value != review.currency || activeProfileConfig.activeProfileId != review.profileId ||
                    liveCategory == null || liveCategory.archivedAt != null || liveCategory.kind !in setOf(targetKind, CategoryKind.BOTH)) {
                    _state.update { it.copy(isSaving = false, errorMessage = "La cuenta o categoría cambió. Revisa el borrador.") }
                    return@launch
                }
                val prior = try { ledgerEntryRepository.getById("ingestion-${review.draftId}") }
                    catch (cancelled: CancellationException) { throw cancelled }
                    catch (_: Exception) {
                        _state.update { it.copy(isSaving = false, errorMessage = "No se pudo verificar si el borrador ya se guardó") }
                        return@launch
                    }
                if (prior != null) {
                    _state.update { it.copy(isSaving = false) }
                    onSaved()
                    return@launch
                }
            }
            val now = clock.now()
            val tz = TimeZone.currentSystemDefault()
            val localNow = now.toLocalDateTime(tz)
            val date = current.selectedDate
            val occurredAt = if (date == null && current.selectedHour == null) {
                now
            } else {
                val chosenDate = date ?: localNow.date
                LocalDateTime(
                    year = chosenDate.year,
                    month = chosenDate.month,
                    day = chosenDate.day,
                    hour = (current.selectedHour ?: localNow.hour).coerceIn(0, 23),
                    minute = (current.selectedMinute ?: localNow.minute).coerceIn(0, 59),
                ).toInstant(tz)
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

                val feeAmount = current.transferFeeRaw.trim().takeIf { it.isNotEmpty() }
                    ?.let { runCatching { BigDecimal.parseString(it) }.getOrNull() }
                    ?.takeIf { it >= BigDecimal.ZERO }
                    ?: BigDecimal.ZERO

                val explicitReceived = current.transferReceivedRaw.trim().takeIf { it.isNotEmpty() }
                    ?.let { runCatching { BigDecimal.parseString(it) }.getOrNull() }
                if (current.transferReceivedRaw.isNotBlank() && (explicitReceived == null || explicitReceived <= BigDecimal.ZERO)) {
                    _state.update {
                        it.copy(isSaving = false, errorMessage = "El monto recibido debe ser mayor a 0")
                    }
                    return@launch
                }

                val totalSourceDebit = parsed + feeAmount
                val activeRate = if (current.rateSource == QuickEntryRateSource.USDT) {
                    current.usdtRate ?: current.bcvUsdRate
                } else {
                    current.bcvUsdRate
                }
                val rate = if (explicitReceived != null) {
                    null
                } else {
                    resolveCrossRate(
                        from = sourceAccount.currency,
                        to = destAccount.currency,
                        bcvUsd = activeRate,
                        usdt = current.usdtRate,
                    )
                }
                val destinationMoney = when {
                    explicitReceived != null -> Money(explicitReceived, destAccount.currency)
                    sourceAccount.currency == destAccount.currency && feeAmount > BigDecimal.ZERO ->
                        Money(parsed, destAccount.currency)
                    else -> null
                }

                val rateMeta = buildString {
                    if (explicitReceived != null && sourceAccount.currency != destAccount.currency) {
                        val implied = parsed.divide(explicitReceived, rateCalcMode)
                        append("Tasa: ${implied.roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO).toPlainString()} ${sourceAccount.currency.value}/${destAccount.currency.value}")
                    }
                    if (feeAmount > BigDecimal.ZERO) {
                        if (isNotEmpty()) append(" · ")
                        append("Comisión: ${feeAmount.toPlainString()} ${sourceAccount.currency.value}")
                    }
                }.takeIf { it.isNotEmpty() }
                val finalNote = listOfNotNull(cleanNote, rateMeta).joinToString(" · ").takeIf { it.isNotBlank() }

                val result = createTransferUseCase(
                    TransferRequest(
                        id = Uuid.random().toString(),
                        sourceAccountId = sourceAccount.id,
                        destinationAccountId = destAccount.id,
                        sourceAmount = Money(totalSourceDebit, sourceAccount.currency),
                        destinationCurrency = destAccount.currency,
                        destinationAmount = destinationMoney,
                        rate = rate,
                        occurredAt = occurredAt,
                        payee = "${sourceAccount.name} → ${destAccount.name}",
                        note = finalNote,
                        sourcePostingId = Uuid.random().toString(),
                        destinationPostingId = Uuid.random().toString(),
                    ),
                )
                when (result) {
                    is CreateTransferResult.Created -> {
                        _state.update {
                            it.copy(
                                isSaving = false,
                                transferReceivedRaw = "",
                                transferFeeRaw = "",
                                rawAmount = "0",
                                note = "",
                                selectedDate = null,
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

            val entryId = review?.let { "ingestion-${it.draftId}" } ?: Uuid.random().toString()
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
                externalId = review?.draftId,
                sourceOfEntry = when {
                    review?.fromStatement == true -> SourceOfEntry.IMPORT
                    review != null -> SourceOfEntry.AGENT
                    else -> SourceOfEntry.MANUAL
                },
            )

            runCatching {
                if (debtInfo != null && debtRepository != null) {
                    val commitmentId = Uuid.random().toString()
                    val promised = Money(parsed, sourceAccount.currency)
                    debtRepository.create(
                        profileId = sourceAccount.profileId,
                        commitment = DebtCommitment(
                            id = commitmentId,
                            direction = debtInfo.direction,
                            counterpartyName = debtInfo.counterpartyName,
                            promised = promised,
                        ),
                    )
                    debtRepository.saveMovement(
                        profileId = sourceAccount.profileId,
                        movement = DebtMovement(
                            id = Uuid.random().toString(),
                            commitmentId = commitmentId,
                            ledgerEntryId = entryId,
                            kind = DebtMovementKind.DELIVERY,
                            actualAmount = promised,
                            commitmentAmount = promised,
                        ),
                        accountId = sourceAccount.id,
                        occurredAt = occurredAt,
                    )
                } else {
                    createTransactionUseCase(entry)
                }
            }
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
                            selectedDate = null,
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
