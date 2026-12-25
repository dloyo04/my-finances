package com.nomoney.backup.data.dto

import com.nomoney.backup.data.serialization.LocalDateIsoSerializer
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class BudgetDto(
    val id: String,
    val categoryId: String,
    @Serializable(with = LocalDateIsoSerializer::class)
    val month: LocalDate,
    val limit: MoneyDto,
)

@Serializable
data class BudgetsPayload(
    val budgets: List<BudgetDto>,
)
