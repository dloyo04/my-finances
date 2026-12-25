package com.nomoney.ui.format

import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

private val monthNames = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
)

fun spanishMonthName(month: Int): String = monthNames.getOrNull(month - 1).orEmpty()

fun formatMonthTitle(date: LocalDate): String = "${spanishMonthName(date.month.number)} ${date.year}"
