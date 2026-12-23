package com.nomoney.feature.ledger.debtposition

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.feature.ledger.KeypadInput
import com.nomoney.ledger.domain.ConfirmedDebtRate
import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.domain.DebtMovementKind
import com.nomoney.money.CurrencyCode
import com.nomoney.money.CurrencyDefinition
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate

/** IDs are supplied by the caller, not generated or persisted by the form. */
data class DebtCreationDraft(
    val id: String,
    val direction: DebtDirection,
    val counterpartyName: String,
    val currency: CurrencyCode,
    val amount: String,
)

data class DebtAccountOption(val id: String, val name: String, val currency: CurrencyCode)

/** Amounts and rate remain text while the user is editing them. */
data class DebtMovementDraft(
    val id: String,
    val ledgerEntryId: String,
    val accountId: String?,
    val date: LocalDate?,
    val actualAmount: String,
    val commitmentAmount: String,
    val rate: String,
)

/** The parent owns the atomic write of this movement, its account and date. */
data class DebtMovementSubmission(val movement: DebtMovement, val accountId: String, val date: LocalDate)

sealed interface DebtFormResult<out T> {
    data class Valid<T>(val value: T) : DebtFormResult<T>
    data class Invalid(val message: String) : DebtFormResult<Nothing>
}

fun validateDebtCreation(draft: DebtCreationDraft): DebtFormResult<DebtCommitment> {
    if (draft.id.isBlank() || draft.counterpartyName.isBlank()) return DebtFormResult.Invalid("Indica la persona y vuelve a intentarlo.")
    val amount = parseMoney(draft.amount, draft.currency)
        ?: return DebtFormResult.Invalid("Ingresa un monto acordado válido y mayor que cero.")
    return runCatching { DebtCommitment(draft.id, draft.direction, draft.counterpartyName.trim(), amount) }
        .fold({ DebtFormResult.Valid(it) }, { DebtFormResult.Invalid("No se pudo validar el compromiso.") })
}

fun validateDebtEdit(draft: DebtCreationDraft, delivered: Money): DebtFormResult<DebtCommitment> {
    if (draft.currency != delivered.currency) {
        return DebtFormResult.Invalid("La moneda del compromiso no puede cambiarse.")
    }
    val created = validateDebtCreation(draft)
    if (created !is DebtFormResult.Valid) return created
    if (created.value.promised.amount < delivered.amount) {
        return DebtFormResult.Invalid("El monto acordado no puede ser menor que lo ya entregado.")
    }
    return created
}

fun validateDebtMovement(
    draft: DebtMovementDraft,
    commitment: DebtCommitment,
    kind: DebtMovementKind,
    accounts: List<DebtAccountOption>,
    today: LocalDate,
): DebtFormResult<DebtMovementSubmission> {
    val account = accounts.singleOrNull { it.id == draft.accountId && it.id.isNotBlank() }
        ?: return DebtFormResult.Invalid("Selecciona una cuenta válida.")
    val date = draft.date ?: return DebtFormResult.Invalid("Selecciona una fecha.")
    if (date > today) return DebtFormResult.Invalid("La fecha no puede estar en el futuro.")
    val actual = parseMoney(draft.actualAmount, account.currency)
        ?: return DebtFormResult.Invalid("Ingresa un monto real válido y mayor que cero.")
    val crossCurrency = account.currency != commitment.promised.currency
    val equivalent = if (crossCurrency) {
        parseMoney(draft.commitmentAmount, commitment.promised.currency)
            ?: return DebtFormResult.Invalid("Confirma un equivalente válido en la moneda del compromiso.")
    } else actual
    val rate = if (crossCurrency) parseDecimal(draft.rate)?.takeIf { it > BigDecimal.ZERO }
        ?: return DebtFormResult.Invalid("Confirma una tasa válida y mayor que cero.") else null
    return runCatching {
        val confirmed = rate?.let { ConfirmedDebtRate(account.currency, commitment.promised.currency, it) }
        val movement = DebtMovement(draft.id, commitment.id, draft.ledgerEntryId, kind, actual, equivalent, confirmed)
        DebtMovementSubmission(movement, account.id, date)
    }.fold(
        { DebtFormResult.Valid(it) },
        { DebtFormResult.Invalid("Los importes y la tasa deben coincidir con el redondeo de la moneda. Revisa también los datos del movimiento.") },
    )
}

/** Returns no preview until the account, amount and cross-currency rate are valid. */
fun expectedDebtEquivalent(
    draft: DebtMovementDraft,
    commitment: DebtCommitment,
    accounts: List<DebtAccountOption>,
): Money? {
    val account = accounts.singleOrNull { it.id == draft.accountId && it.id.isNotBlank() } ?: return null
    val quote = commitment.promised.currency
    if (account.currency == quote || !CurrencyDefinition.isValid(quote.value)) return null
    val actual = parseMoney(draft.actualAmount, account.currency) ?: return null
    val rate = parseDecimal(draft.rate)?.takeIf { it > BigDecimal.ZERO } ?: return null
    return runCatching { ConfirmedDebtRate(account.currency, quote, rate).equivalent(actual) }.getOrNull()
}

internal fun confirmDebtEquivalent(
    draft: DebtMovementDraft,
    commitment: DebtCommitment,
    accounts: List<DebtAccountOption>,
): DebtMovementDraft = expectedDebtEquivalent(draft, commitment, accounts)?.let {
    draft.copy(commitmentAmount = it.amount.toStringExpanded())
} ?: draft

internal fun applyDebtRateSuggestion(draft: DebtMovementDraft, suggestion: String?): DebtMovementDraft =
    if (draft.rate.isBlank() && suggestion != null && (parseDecimal(suggestion) ?: BigDecimal.ZERO) > BigDecimal.ZERO) {
        changeDebtRate(draft, suggestion)
    } else draft

internal fun selectDebtAccount(
    draft: DebtMovementDraft,
    previous: DebtAccountOption?,
    selected: DebtAccountOption,
    commitmentCurrency: CurrencyCode,
): DebtMovementDraft =
    if (draft.accountId != selected.id && (previous == null || previous.currency != selected.currency)) {
        draft.copy(accountId = selected.id, actualAmount = "", commitmentAmount = "", rate = "")
    } else {
        draft.copy(accountId = selected.id, rate = if (selected.currency == commitmentCurrency) "" else draft.rate)
    }

internal fun changeDebtActualAmount(draft: DebtMovementDraft, amount: String): DebtMovementDraft =
    draft.copy(actualAmount = amount, commitmentAmount = if (amount == draft.actualAmount) draft.commitmentAmount else "")

internal fun changeDebtRate(draft: DebtMovementDraft, rate: String): DebtMovementDraft =
    draft.copy(rate = rate, commitmentAmount = if (rate == draft.rate) draft.commitmentAmount else "")

private fun parseDecimal(text: String): BigDecimal? =
    runCatching { KeypadInput.toDecimalOrNull(text.trim().replace(',', '.')) }.getOrNull()

private fun parseMoney(text: String, currency: CurrencyCode): Money? {
    if (!CurrencyDefinition.isValid(currency.value)) return null
    val canonical = text.trim().replace(',', '.')
    val decimals = canonical.substringAfter('.', "").trimEnd('0').length
    if (decimals > CurrencyDefinition.forCode(currency.value).decimalPlaces) return null
    val amount = parseDecimal(canonical) ?: return null
    return if (amount > BigDecimal.ZERO) Money(amount, currency) else null
}
