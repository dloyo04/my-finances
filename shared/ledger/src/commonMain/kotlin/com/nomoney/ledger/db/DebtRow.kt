package com.nomoney.ledger.db

import androidx.room.Embedded

data class DebtRow(
    @Embedded(prefix = "c_") val commitment: DebtCommitmentEntity,
    @Embedded(prefix = "m_") val movement: DebtMovementEntity?,
    val accountId: String?,
    val occurredAt: Long?,
    val archivedAt: Long?,
)
