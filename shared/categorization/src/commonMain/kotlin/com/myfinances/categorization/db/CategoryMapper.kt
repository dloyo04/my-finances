package com.myfinances.categorization.db

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import kotlinx.datetime.Instant

/** Converts a persisted [CategoryEntity] back into the domain [Category] it represents. */
fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    parentId = parentId,
    kind = CategoryKind.valueOf(kind),
    isSystemDefault = isSystemDefault,
    sortOrder = sortOrder,
    icon = icon,
    color = color,
    archivedAt = archivedAt?.let { Instant.fromEpochMilliseconds(it) },
)

/** Converts a domain [Category] into its Room persistence adapter. */
fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    parentId = parentId,
    kind = kind.name,
    isSystemDefault = isSystemDefault,
    sortOrder = sortOrder,
    icon = icon,
    color = color,
    archivedAt = archivedAt?.toEpochMilliseconds(),
)
