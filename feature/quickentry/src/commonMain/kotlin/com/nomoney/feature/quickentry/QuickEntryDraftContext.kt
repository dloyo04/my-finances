package com.nomoney.feature.quickentry

import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.domain.CategoryKind
import com.nomoney.ingestion.domain.AccountOption
import com.nomoney.ingestion.domain.CategoryOption
import com.nomoney.ingestion.domain.DraftContext
import com.nomoney.ingestion.domain.MovementKind
import com.nomoney.ledger.domain.Account

/** Voice and manual entry must offer the model the same choices for the active profile. */
fun quickEntryDraftContext(profile: String, accounts: List<Account>, categories: List<Category>): DraftContext =
    DraftContext(
        profile,
        accounts.filter { it.profileId == profile && it.archivedAt == null }
            .map { AccountOption(it.id, it.name, it.currency.value) },
        categories.filter { it.archivedAt == null }.map { category ->
            val kinds = when (category.kind) {
                CategoryKind.INCOME -> setOf(MovementKind.INCOME)
                CategoryKind.EXPENSE -> setOf(MovementKind.EXPENSE)
                CategoryKind.BOTH -> setOf(MovementKind.INCOME, MovementKind.EXPENSE)
            }
            CategoryOption(category.id, category.name, kinds)
        },
    )
