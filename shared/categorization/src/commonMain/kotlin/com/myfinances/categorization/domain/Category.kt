package com.myfinances.categorization.domain

import kotlinx.datetime.Instant

/**
 * A node in the user's category tree, used to classify ledger entries.
 *
 * [parentId] is a nullable self-reference: null means a root-level category.
 * Categories carry no money — amounts and currencies belong to the ledger.
 *
 * Invariants:
 *  - [name] must be non-blank.
 */
data class Category(
    val id: String,
    val name: String,
    val parentId: String? = null,
    val kind: CategoryKind,
    val isSystemDefault: Boolean = false,
    val sortOrder: Int = 0,
    val icon: String? = null,
    val color: String? = null,
    val archivedAt: Instant? = null,
) {
    init {
        require(name.isNotBlank()) { "Category name must not be blank" }
    }
}
