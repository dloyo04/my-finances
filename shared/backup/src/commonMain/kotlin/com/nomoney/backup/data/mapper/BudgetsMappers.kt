package com.nomoney.backup.data.mapper

import com.nomoney.backup.data.dto.BudgetDto
import com.nomoney.backup.data.dto.toDomain
import com.nomoney.backup.data.dto.toDto
import com.nomoney.budgets.domain.Budget

fun Budget.toDto(): BudgetDto = BudgetDto(
    id = id,
    categoryId = categoryId,
    month = month,
    limit = limit.toDto(),
)

fun BudgetDto.toDomain(): Budget = Budget(
    id = id,
    categoryId = categoryId,
    month = month,
    limit = limit.toDomain(),
)
