package com.myfinances.goals.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for [com.myfinances.goals.domain.GoalContribution].
 *
 * [delta] is stored as a full-precision signed string, restored via
 * `BigDecimal.parseString(...)`. The foreign key to [SavingsGoalEntity] cascades deletes —
 * contributions have no independent lifecycle apart from their goal (there is no delete use
 * case for a [SavingsGoalEntity] in v1, only archive, so this cascade is inert today but
 * guards data integrity if a goal is ever hard-deleted in the future).
 */
@Entity(
    tableName = "goal_contributions",
    foreignKeys = [
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["goal_id"])],
)
data class GoalContributionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "goal_id") val goalId: String,
    val delta: String,
    @ColumnInfo(name = "delta_currency") val deltaCurrency: String,
    val note: String?,
    val source: String,
    @ColumnInfo(name = "related_transaction_id") val relatedTransactionId: String?,
    @ColumnInfo(name = "created_at") val createdAt: String,
)
