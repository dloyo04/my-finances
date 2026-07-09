package com.myfinances.backup.data.dto

import com.myfinances.backup.data.serialization.InstantIsoSerializer
import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable

/**
 * `backupFormatVersion` is owned by `:shared:backup` and decoupled from every module's
 * own Room schema version — a Room migration in any in-scope module must never, by
 * itself, force this number to change.
 */
const val BACKUP_FORMAT_VERSION: Int = 1

@Serializable
data class BackupManifest(
    val backupFormatVersion: Int,
    val appVersion: String,
    @Serializable(with = InstantIsoSerializer::class)
    val createdAt: Instant,
    val entityCounts: Map<String, Int>,
)
