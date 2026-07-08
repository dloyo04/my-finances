package com.myfinances.ledger.db

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Room relationship holder that pairs a [LedgerEntryEntity] with all of its
 * [PostingEntity] and [CategoryAllocationEntity] rows, fetched in a single query batch
 * via `@Relation`.
 *
 * Using `@Transaction` on the DAO query that returns this type makes Room execute exactly
 * three queries (one for entries, one for all related postings, one for all related
 * allocations) regardless of how many entries are loaded — eliminating the N+1 pattern
 * where each entry triggered its own lookups.
 */
data class LedgerEntryWithPostings(
    @Embedded val entry: LedgerEntryEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "ledger_entry_id",
    )
    val postings: List<PostingEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "ledger_entry_id",
    )
    val categoryAllocations: List<CategoryAllocationEntity>,
)
