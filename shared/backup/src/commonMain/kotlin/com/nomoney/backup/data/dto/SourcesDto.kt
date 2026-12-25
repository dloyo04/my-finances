package com.nomoney.backup.data.dto

import com.nomoney.backup.data.serialization.InstantIsoSerializer
import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
data class IncomeSourceDto(
    val id: String,
    val name: String,
    val isSeparateContext: Boolean = false,
    val sortOrder: Int = 0,
    val icon: String? = null,
    val color: String? = null,
    @Serializable(with = InstantIsoSerializer::class)
    val archivedAt: Instant? = null,
)

@Serializable
data class SourcesPayload(
    val sources: List<IncomeSourceDto>,
)
