package com.myfinances.ledger.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String? = null,
    @ColumnInfo(name = "default_currency", defaultValue = "'USD'") val defaultCurrency: String = "USD",
    @ColumnInfo(name = "is_archived", defaultValue = "0") val isArchived: Boolean = false,
)
