package com.myfinances.backup.data.mapper

import com.myfinances.backup.data.dto.BudgetDto
import com.myfinances.backup.data.dto.toDomain
import com.myfinances.backup.data.dto.toDto
import com.myfinances.budgets.domain.Budget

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
