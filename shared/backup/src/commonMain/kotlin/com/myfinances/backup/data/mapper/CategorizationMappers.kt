package com.myfinances.backup.data.mapper

import com.myfinances.backup.data.dto.CategoryDto
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind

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
