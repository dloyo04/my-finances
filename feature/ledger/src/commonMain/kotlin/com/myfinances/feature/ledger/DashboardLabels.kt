package com.myfinances.feature.ledger

import com.myfinances.ledger.domain.EntryType
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Every human-facing string the Dashboard renders, in one object.
 */
object DashboardLabels {
    const val BRAND_TITLE = "NoMoney"
    const val CONSOLIDATED_BALANCE = "BALANCE CONSOLIDADO"
    const val MY_BALANCES = "MIS BALANCES"
    const val MONTH_INCOME = "INGRESOS MES"
    const val MONTH_EXPENSE = "EGRESOS MES"
    const val MASKED_BALANCE = "••••••"
    const val MASKED_SHORT = "••••"
    const val TOGGLE_PRIVACY = "Mostrar u ocultar saldos"
    const val OPEN_CONVERTER = "Abrir conversor de tasas"
    const val RATE_BCV = "BCV"
    const val RATE_EUR = "EUR"
    const val RATE_USDT = "USDT"
    const val RATE_PLACEHOLDER = "--.--"

    const val EMPTY_TITLE = "Sin movimientos"
    const val EMPTY_SUBTITLE = "Registra un gasto o ingreso para ver tu balance aquí."
    const val EMPTY_CTA = "Registrar movimiento"

    const val ADD_ENTRY_CTA = "Registrar movimiento"

    const val FAILED_TITLE = "No se pudo cargar el resumen"
    const val FAILED_MESSAGE = "Intenta de nuevo. Si el problema persiste, reinicia la aplicación."
    const val RETRY = "Reintentar"

    const val MONTH_CHIP = "ESTE MES"

    const val RECENT_MOVEMENTS_TITLE = "MOVIMIENTOS RECIENTES"
    const val SEE_ALL = "VER TODOS"

    const val ENTRY_TYPE_INCOME = "Ingreso"
    const val ENTRY_TYPE_EXPENSE = "Gasto"
    const val ENTRY_TYPE_TRANSFER = "Cambio"
    const val ENTRY_TYPE_ADJUSTMENT = "Ajuste de saldo"

    const val MOVEMENT_FALLBACK_TITLE = "Movimiento"

    fun entryTypeLabel(entryType: EntryType): String = when (entryType) {
        EntryType.INCOME -> ENTRY_TYPE_INCOME
        EntryType.EXPENSE -> ENTRY_TYPE_EXPENSE
        EntryType.TRANSFER -> ENTRY_TYPE_TRANSFER
        EntryType.ADJUSTMENT -> ENTRY_TYPE_ADJUSTMENT
    }

    fun monthTag(monthNumber: Int, year: Int): String {
        val abbr = monthAbbr(monthNumber)
        return "$abbr $year"
    }

    fun formatShortDateTime(instant: Instant): String {
        val dt = instant.toLocalDateTime(TimeZone.currentSystemDefault())
        val month = monthAbbr(dt.month.ordinal + 1).lowercase()
        val hour = dt.hour.toString().padStart(2, '0')
        val minute = dt.minute.toString().padStart(2, '0')
        return "${dt.day} $month · $hour:$minute"
    }

    private fun monthAbbr(monthNumber: Int): String = when (monthNumber) {
        1 -> "ENE"
        2 -> "FEB"
        3 -> "MAR"
        4 -> "ABR"
        5 -> "MAY"
        6 -> "JUN"
        7 -> "JUL"
        8 -> "AGO"
        9 -> "SEP"
        10 -> "OCT"
        11 -> "NOV"
        12 -> "DIC"
        else -> "---"
    }
}
