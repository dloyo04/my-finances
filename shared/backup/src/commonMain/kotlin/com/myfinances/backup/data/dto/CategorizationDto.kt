package com.myfinances.backup.data.dto

import com.myfinances.backup.data.serialization.InstantIsoSerializer
import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable

@Serializable
data class CategoryDto(
    val id: String,
    val name: String,
    val parentId: String? = null,
    val kind: String,
    val isSystemDefault: Boolean = false,
    val sortOrder: Int = 0,
    val icon: String? = null,
    val color: String? = null,
    @Serializable(with = InstantIsoSerializer::class)
    val archivedAt: Instant? = null,
)

@Serializable
data class CategorizationPayload(
    val categories: List<CategoryDto>,
)
