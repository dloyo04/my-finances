package com.myfinances.feature.ledger

import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.money.MoneyDisplayFormatter
import com.myfinances.money.MoneySign
import com.myfinances.reporting.domain.EntryAccountOption
import com.myfinances.reporting.domain.EntryCategoryOption
import com.myfinances.reporting.domain.EntrySourceOption
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Every human-facing string the add-entry form renders, in one place, in the same shape as
 * [TransactionDetailLabels]. Tests assert against these so a wording change cannot desync
 * production and test.
 *
 * The currency shown next to an amount or an account is the catalogue symbol (`$`, `Bs.`) the rest
 * of the app already uses, never the ISO code.
 */
object AddEntryLabels {
    const val CLOSE_CONTENT_DESCRIPTION = "Cerrar"
    const val SAVE_CONTENT_DESCRIPTION = "Guardar"
    const val SAVE_BUTTON = "Guardar"
    const val SAVE_AND_ADD_ANOTHER = "Guardar y anotar otra"
    const val BACKSPACE_CONTENT_DESCRIPTION = "Borrar"

    const val ACCOUNT_LABEL = "Cuenta"
    const val CATEGORY_LABEL = "Categoría"
    const val SOURCE_LABEL = "Fuente de ingreso"
    const val PAYEE_LABEL = "Beneficiario"
    const val NOTE_LABEL = "Nota"
    const val DATE_LABEL = "Fecha"

    const val NO_ACCOUNT_VALUE = "Elige una cuenta"
    const val NO_CATEGORY_VALUE = "Sin categoría"
    const val NO_SOURCE_VALUE = "Opcional"
    const val EMPTY_TEXT_VALUE = "Opcional"
    const val SEPARATE_CONTEXT_HINT = "contexto aparte"

    const val NO_SOURCE_OPTION = "Sin fuente de ingreso"
    const val CLEAR_OPTION_DESCRIPTION = "Quitar la selección"
    const val MAIN_CONTEXT_DESCRIPTION = "contexto principal"
    const val TEXT_SHEET_CONFIRM = "Listo"

    const val SAVE_FAILED = "No pudimos guardar el movimiento. Inténtalo de nuevo."
    const val LOAD_FAILED_TITLE = "No pudimos abrir el formulario"
    const val LOAD_FAILED_MESSAGE = "Inténtalo de nuevo. Si sigue fallando, reinicia la aplicación."

    /** Shares the wording of the other screens' retry action. */
    const val RETRY = DashboardLabels.RETRY

    private const val TODAY_PREFIX = "Hoy · "
    private const val SEPARATOR = " · "
    private const val PATH_SEPARATOR = " › "

    /** Placeholder used while no account, and therefore no currency, is known yet. */
    private const val DEFAULT_PLACEHOLDER = "0.00"

    private val monthAbbreviations = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

    fun title(kind: EntryKind): String = when (kind) {
        EntryKind.INCOME -> "Entró biyuyo"
        EntryKind.EXPENSE -> "Salió biyuyo"
    }

    fun amountPrompt(kind: EntryKind): String = when (kind) {
        EntryKind.INCOME -> "¿Cuánto entró?"
        EntryKind.EXPENSE -> "¿Cuánto salió?"
    }

    fun segment(kind: EntryKind): String = when (kind) {
        EntryKind.INCOME -> "Ingreso"
        EntryKind.EXPENSE -> "Gasto"
    }

    /** The symbol shown beside the amount, or nothing while no account is known. */
    fun currencyLabel(currency: CurrencyCode?): String =
        currency?.let { MoneyDisplayFormatter.format(Money.zero(it)).symbol }.orEmpty()

    /** Zero in the currency's own precision, so the empty field never renders blank. */
    fun amountPlaceholder(currency: CurrencyCode?): String =
        currency?.let { MoneyDisplayFormatter.format(Money.zero(it)).amount } ?: DEFAULT_PLACEHOLDER

    fun accountValue(account: EntryAccountOption?): String =
        account?.let { it.name + SEPARATOR + currencyLabel(it.currency) } ?: NO_ACCOUNT_VALUE

    /** What an account holds, for the picker. Only a debt is signed: a plus on a balance is noise. */
    fun balance(account: EntryAccountOption): String {
        val formatted = MoneyDisplayFormatter.format(account.balance)
        val sign = if (formatted.sign == MoneySign.NEGATIVE) formatted.sign.glyph else ""
        return "$sign${formatted.symbol} ${formatted.amount}"
    }

    fun categoryValue(category: EntryCategoryOption?): String = category?.let(::categoryPath) ?: NO_CATEGORY_VALUE

    /** "Parent › Child" for a subcategory, so the same child name under two parents stays distinguishable. */
    fun categoryPath(category: EntryCategoryOption): String =
        category.parentName?.let { it + PATH_SEPARATOR + category.name } ?: category.name

    fun categoryKindLabel(kind: CategoryKind): String = when (kind) {
        CategoryKind.INCOME -> "Ingreso"
        CategoryKind.EXPENSE -> "Gasto"
        CategoryKind.BOTH -> "Ingreso y gasto"
    }

    fun sourceValue(source: EntrySourceOption?): String = source?.name ?: NO_SOURCE_VALUE

    fun sourceHint(source: EntrySourceOption?): String? = if (source?.isSeparateContext == true) SEPARATE_CONTEXT_HINT else null

    /** "Hoy · 2 jul 2025" for today, "30 jun 2025" for any other day, read in the user's own [timeZone]. */
    fun dateValue(occurredAt: Instant, today: LocalDate, timeZone: TimeZone): String {
        val date = occurredAt.toLocalDateTime(timeZone).date
        val text = "${date.dayOfMonth} ${monthAbbreviations[date.monthNumber - 1]} ${date.year}"
        return if (date == today) TODAY_PREFIX + text else text
    }

    /** `null` for a missing amount: nothing typed yet is a state to wait out, not a mistake to report. */
    fun amountProblemMessage(problem: EntryAmountProblem): String? = when (problem) {
        EntryAmountProblem.Missing -> null
        EntryAmountProblem.NotPositive -> "El monto debe ser mayor a cero."
        is EntryAmountProblem.TooPrecise ->
            if (problem.maxDecimals == 0) "Esta cuenta no admite decimales." else "Esta cuenta admite hasta ${problem.maxDecimals} decimales."
    }

    fun dateProblemMessage(problem: EntryDateProblem): String = when (problem) {
        EntryDateProblem.InTheFuture -> "La fecha no puede ser posterior a hoy."
    }
}
