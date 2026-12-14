package com.nomoney.backup.data.mapper

import com.nomoney.backup.data.dto.CategoryDto
import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.domain.CategoryKind

fun Category.toDto(): CategoryDto = CategoryDto(
    id = id,
    name = name,
    parentId = parentId,
    kind = kind.name,
    isSystemDefault = isSystemDefault,
    sortOrder = sortOrder,
    icon = icon,
    color = color,
    archivedAt = archivedAt,
)

fun CategoryDto.toDomain(): Category = Category(
    id = id,
    name = name,
    parentId = parentId,
    kind = CategoryKind.valueOf(kind),
    isSystemDefault = isSystemDefault,
    sortOrder = sortOrder,
    icon = icon,
    color = color,
    archivedAt = archivedAt,
)
