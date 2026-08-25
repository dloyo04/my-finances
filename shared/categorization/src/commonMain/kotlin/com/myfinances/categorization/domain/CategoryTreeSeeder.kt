package com.myfinances.categorization.domain

import com.myfinances.categorization.repository.CategoryRepository
import kotlinx.coroutines.flow.first

/**
 * Populates a fresh install with [DefaultCategoryTree.categories].
 *
 * Idempotent: if any category already exists, seeding is skipped entirely so re-running
 * it (e.g. on every app start) never duplicates the default tree. The whole tree is written
 * through [CategoryRepository.createAll] in a single atomic insert, so a process death
 * mid-seed can never leave a partial tree that the emptiness check would then treat as
 * "already seeded".
 */
class CategoryTreeSeeder(
    private val categoryRepository: CategoryRepository,
) {
    suspend fun seedIfEmpty() {
        val existing = categoryRepository.getAll().first()
        if (existing.isNotEmpty()) return

        categoryRepository.createAll(DefaultCategoryTree.categories())
    }

    /**
     * Brings already-seeded system categories back in line with the canonical
     * tree.
     *
     * [seedIfEmpty] runs once, during first-run setup, and never again — which
     * means an install seeded before the tree's display copy changed keeps the
     * old copy forever. That is not hypothetical: the tree shipped in English,
     * was translated, and every install predating the translation still reads
     * "Housing" and "Rent". The same gap left those rows with no icon and no
     * colour, so they all draw as one indistinguishable grey tile.
     *
     * The two halves are reconciled differently, and the difference is the whole
     * design:
     *
     *  - **The name is always restored.** A system category cannot be renamed —
     *    `EditCategoryUseCase` refuses it — so a name that diverges from the
     *    canonical tree cannot be something the user chose. It can only be copy
     *    this install predates.
     *  - **The icon and colour are only FILLED IN, never overwritten.** Restyling
     *    a system category is explicitly allowed, so overwriting would silently
     *    undo a choice the user was invited to make. Null is the only state that
     *    means nobody has chosen yet.
     *
     * A system row whose id is not in the canonical tree is left completely
     * alone. It can only be a category some earlier version shipped and this one
     * dropped, and ledger entries may still point at it — deleting or rewriting
     * history to match a newer catalogue is the one thing this must not do.
     *
     * Writes only what actually changed, so on an up-to-date install this is a
     * single read and nothing else.
     */
    suspend fun reconcileSystemCategories() {
        val canonicalById = DefaultCategoryTree.categories().associateBy { it.id }

        categoryRepository.getAll().first()
            .filter { it.isSystemDefault }
            .forEach { current ->
                val canonical = canonicalById[current.id] ?: return@forEach
                val reconciled = current.copy(
                    name = canonical.name,
                    icon = current.icon ?: canonical.icon,
                    color = current.color ?: canonical.color,
                )
                if (reconciled != current) categoryRepository.update(reconciled)
            }
    }
}
