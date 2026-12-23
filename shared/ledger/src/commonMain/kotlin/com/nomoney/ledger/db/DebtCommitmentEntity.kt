package com.nomoney.ledger.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "debt_commitments",
    foreignKeys = [ForeignKey(entity = ProfileEntity::class, parentColumns = ["id"], childColumns = ["profile_id"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("profile_id")],
)
data class DebtCommitmentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "profile_id") val profileId: String,
    val direction: String,
    @ColumnInfo(name = "counterparty_name") val counterpartyName: String,
    @ColumnInfo(name = "promised_amount") val promisedAmount: String,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    val revision: Long,
    @ColumnInfo(name = "archived_at") val archivedAt: Long? = null,
)
