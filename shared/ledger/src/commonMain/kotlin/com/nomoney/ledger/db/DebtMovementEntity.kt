package com.nomoney.ledger.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "debt_movements",
    foreignKeys = [
        ForeignKey(entity = DebtCommitmentEntity::class, parentColumns = ["id"], childColumns = ["commitment_id"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = LedgerEntryEntity::class, parentColumns = ["id"], childColumns = ["ledger_entry_id"], onDelete = ForeignKey.RESTRICT),
    ],
    indices = [Index("commitment_id"), Index(value = ["ledger_entry_id"], unique = true)],
)
data class DebtMovementEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "commitment_id") val commitmentId: String,
    @ColumnInfo(name = "ledger_entry_id") val ledgerEntryId: String,
    val kind: String,
    @ColumnInfo(name = "actual_amount") val actualAmount: String,
    @ColumnInfo(name = "actual_currency") val actualCurrency: String,
    @ColumnInfo(name = "commitment_amount") val commitmentAmount: String,
    @ColumnInfo(name = "commitment_currency") val commitmentCurrency: String,
    @ColumnInfo(name = "rate_base_currency") val rateBaseCurrency: String?,
    @ColumnInfo(name = "rate_quote_currency") val rateQuoteCurrency: String?,
    @ColumnInfo(name = "confirmed_rate") val confirmedRate: String?,
    val revision: Long,
)
