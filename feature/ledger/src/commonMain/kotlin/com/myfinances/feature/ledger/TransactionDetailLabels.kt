package com.myfinances.feature.ledger

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.ledger.domain.DebtDirection
import com.myfinances.ledger.domain.DebtStatus
import com.myfinances.money.Money
import com.myfinances.reporting.domain.CategoryAllocationLine
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Instant

/**
 * Every human-facing string the Transaction Detail screen renders, in one place — same shape as
 * [TransactionsListLabels]/[DashboardLabels] (spec "Copy lives in the feature module" requirement:
 * `:shared:reporting`'s [com.myfinances.reporting.domain.TransactionDetail] carries no rendered
 * copy at all). Tests assert against these constants/functions instead of duplicating the copy.
 *
 * The retry action reuses [DashboardLabels.RETRY], and the reconciliation badge reuses
 * [TransactionsListLabels.reconciliationLabel] — same cross-screen reuse precedent
 * [TransactionsListScreen]'s own failed state already sets, reusing [DashboardLabels.RETRY]
 * instead of a third copy of the same word.
 */
object TransactionDetailLabels {
    const val TITLE = "Detalle"
    const val ARCHIVED_BADGE = "Archivado"
    const val BACK_CONTENT_DESCRIPTION = "Volver"
    const val EDIT_CONTENT_DESCRIPTION = "Editar"

    const val ACCOUNT_SINGLE_LABEL = "Cuenta"
    const val ACCOUNT_FROM_LABEL = "Desde"
    const val ACCOUNT_TO_LABEL = "Hacia"
    const val TRANSFER_RECEIVED_PREFIX = "Recibe"

    const val CATEGORY_LABEL = "Categoría"
    const val PAYEE_LABEL = "Beneficiario"
    const val NOTE_LABEL = "Nota"
    const val DATE_LABEL = "Fecha"
    const val TAGS_LABEL = "Etiquetas"

    const val DEBT_STATUS_OPEN = "Abierta"
    const val DEBT_STATUS_SETTLED = "Liquidada"

    const val FAILED_TITLE = "No se pudo cargar este movimiento"
    const val FAILED_MESSAGE = "Intenta de nuevo. Si el problema persiste, reinicia la aplicación."

    private const val ARCHIVED_SUFFIX = " (archivada)"

    // Duplicated deliberately from `TransactionSections.dateBucketLabel`'s own list rather than
    // sharing it: that function's "Hoy"/"Ayer" bucket economy is wrong for this screen's ONE fixed
    // date field, which always wants the full "day de month de year" form, and the two functions
    // would only share this one list, not their branching logic.
    private val monthNames = listOf(
        "enero", "febrero", "marzo", "abril", "mayo", "junio",
        "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
    )

    /**
     * Appends [ARCHIVED_SUFFIX] to [name] when [isArchived] — the spec's "resolve with a flag,
     * never a blank value" rule for an archived account/category (spec: "Archived category or
     * account resolves with a flag").
     */
    fun archivableValue(name: String, isArchived: Boolean): String =
        if (isArchived) "$name$ARCHIVED_SUFFIX" else name

    /**
     * "5 de marzo de 2026" — always the full date with year, unlike
     * [com.myfinances.feature.ledger.dateBucketLabel]'s "Hoy"/"Ayer" economy: this is one fixed
     * field on a single-record screen, not a grouped section header a user scans quickly.
     */
    fun formatDate(occurredAt: Instant, timeZone: TimeZone = TimeZone.currentSystemDefault()): String {
        val date = occurredAt.toLocalDateTime(timeZone).date
        val month = monthNames[date.monthNumber - 1]
        return "${date.dayOfMonth} de $month de ${date.year}"
    }

    private val percentDecimalMode = DecimalMode(decimalPrecision = 10, roundingMode = RoundingMode.ROUND_HALF_TO_EVEN)

    /**
     * A split line's share of the entry's total amount, DISPLAY-ONLY — the same "`BigDecimal`
     * ratio -> `Float` only at the render boundary, never a stored or compared value" rule
     * `DashboardScreen.toDonutSlice` already follows for its own chart-slice percentages. Neither
     * [CategoryAllocationLine] nor [com.myfinances.reporting.domain.TransactionDetail] carries a
     * pre-computed percentage — `:shared:reporting` stays structural-only, so this trailing hint
     * is the one place a ratio becomes a rendered "50%" string.
     */
    fun splitPercentage(line: CategoryAllocationLine, total: Money): String {
        val totalMagnitude = total.amount.abs()
        if (totalMagnitude.compareTo(BigDecimal.ZERO) == 0) return "0%"
        val ratio = line.amount.amount.abs().divide(totalMagnitude, percentDecimalMode)
        val percent = (ratio.floatValue(exactRequired = false) * 100f).roundToInt()
        return "$percent%"
    }

    fun debtStatusLabel(status: DebtStatus): String = when (status) {
        DebtStatus.OPEN -> DEBT_STATUS_OPEN
        DebtStatus.SETTLED -> DEBT_STATUS_SETTLED
    }

    /** The debt counterparty row's label — direction-first, matching [TransactionsListLabels.debtLabel]'s own phrasing. */
    fun debtDirectionLabel(direction: DebtDirection): String = when (direction) {
        DebtDirection.OWE -> "Debes a"
        DebtDirection.OWED_TO_ME -> "Te debe"
    }
}
