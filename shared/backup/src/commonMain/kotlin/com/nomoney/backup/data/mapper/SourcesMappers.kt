package com.nomoney.backup.data.mapper

import com.nomoney.backup.data.dto.IncomeSourceDto
import com.nomoney.sources.domain.IncomeSource

fun IncomeSource.toDto(): IncomeSourceDto = IncomeSourceDto(
    id = id,
    name = name,
    isSeparateContext = isSeparateContext,
    sortOrder = sortOrder,
    icon = icon,
    color = color,
    archivedAt = archivedAt,
)

fun IncomeSourceDto.toDomain(): IncomeSource = IncomeSource(
    id = id,
    name = name,
    isSeparateContext = isSeparateContext,
    sortOrder = sortOrder,
    icon = icon,
    color = color,
    archivedAt = archivedAt,
)
