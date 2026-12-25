package com.nomoney.categorization.domain

/**
 * Validates proposed changes to a category tree against the tree's structural invariants.
 *
 * Pure domain logic with no persistence: callers pass in the current set of categories and
 * get back a [CategoryTreeResult] describing whether the proposed create or move is safe.
 */
class CategoryTreeService {

    /** Returns the active categories directly beneath [parentId], preserving their input order. */
    fun childrenOf(categories: List<Category>, parentId: String?): List<Category> =
        categories.filter { it.parentId == parentId && it.archivedAt == null }

    /** Returns the available ancestor path ending at [category], stopping on missing links or cycles. */
    fun pathTo(categories: List<Category>, category: Category): List<Category> {
        val byId = categories.associateBy { it.id }
        val visited = mutableSetOf<String>()
        val path = mutableListOf<Category>()
        var current: Category? = category
        while (current != null && visited.add(current.id)) {
            path.add(current)
            current = current.parentId?.let { byId[it] }
        }
        return path.asReversed()
    }

    /**
     * Validates creating a new category named [name] under [parentId].
     *
     * Checked in order: the name must be non-blank; the parent must exist and be active;
     * the resulting depth must not exceed [MAX_DEPTH]; and no non-archived sibling may
     * already use the same name.
     */
    fun validateCreate(
        existing: List<Category>,
        name: String,
        parentId: String?,
    ): CategoryTreeResult {
        if (name.isBlank()) return CategoryTreeResult.BlankName

        val byId = existing.associateBy { it.id }

        if (parentId != null) {
            val parent = byId[parentId] ?: return CategoryTreeResult.ParentNotFound
            if (parent.archivedAt != null) return CategoryTreeResult.ArchivedParent
            if (levelOf(parent, byId) >= MAX_DEPTH) {
                return CategoryTreeResult.MaxDepthExceeded
            }
        }

        if (hasSiblingWithName(existing, parentId, name, excludingId = null)) {
            return CategoryTreeResult.DuplicateSiblingName
        }

        return CategoryTreeResult.Valid
    }

    /**
     * Validates moving the category identified by [categoryId] to become a child of
     * [newParentId] (null means moving it to the root), optionally renaming it to [name]
     * in the same operation ([name] = null keeps the current name).
     *
     * A category can never become its own ancestor (checked before depth so a
     * descendant-parent reports as a cycle, not a depth error), and the moved subtree's
     * deepest descendant must still fit within [MAX_DEPTH] once re-nested.
     */
    fun validateMove(
        existing: List<Category>,
        categoryId: String,
        newParentId: String?,
        name: String? = null,
    ): CategoryTreeResult {
        val byId = existing.associateBy { it.id }
        val category = byId[categoryId] ?: return CategoryTreeResult.ParentNotFound

        val effectiveName = name ?: category.name
        if (effectiveName.isBlank()) return CategoryTreeResult.BlankName

        // the moved category carries its whole subtree; its deepest descendant must still
        // fit within MAX_DEPTH once re-nested under the new parent
        val movedHeight = subtreeHeight(categoryId, existing)

        if (newParentId != null) {
            val newParent = byId[newParentId] ?: return CategoryTreeResult.ParentNotFound
            if (newParent.archivedAt != null) return CategoryTreeResult.ArchivedParent

            // walking up from the new parent must never reach the category being moved,
            // otherwise the category would become its own ancestor
            var ancestor: Category? = newParent
            val visited = mutableSetOf<String>()
            while (ancestor != null && visited.add(ancestor.id)) {
                if (ancestor.id == categoryId) return CategoryTreeResult.CyclicParent
                ancestor = ancestor.parentId?.let { byId[it] }
            }

            // new parent sits at level L; the moved subtree's deepest node lands at
            // L + movedHeight, which must not exceed MAX_DEPTH
            if (levelOf(newParent, byId) + movedHeight > MAX_DEPTH) {
                return CategoryTreeResult.MaxDepthExceeded
            }
        } else if (movedHeight > MAX_DEPTH) {
            // moving to root: the subtree itself must not be taller than the allowed depth
            return CategoryTreeResult.MaxDepthExceeded
        }

        if (hasSiblingWithName(existing, newParentId, effectiveName, excludingId = categoryId)) {
            return CategoryTreeResult.DuplicateSiblingName
        }

        return CategoryTreeResult.Valid
    }

    /**
     * Root categories are level 1; each `parentId` hop adds one level. The visited set is a
     * defensive guard: should a cycle ever reach storage, walking stops instead of looping
     * forever.
     */
    private fun levelOf(category: Category, byId: Map<String, Category>): Int {
        var level = 1
        var current = category
        val visited = mutableSetOf(current.id)
        while (true) {
            val parent = current.parentId?.let { byId[it] } ?: return level
            if (!visited.add(parent.id)) return level
            level += 1
            current = parent
        }
    }

    /**
     * Number of levels in the subtree rooted at [categoryId], counting the root itself as 1.
     * [visited] guards against a corrupt stored cycle causing unbounded recursion.
     */
    private fun subtreeHeight(
        categoryId: String,
        existing: List<Category>,
        visited: MutableSet<String> = mutableSetOf(),
    ): Int {
        if (!visited.add(categoryId)) return 1
        val children = existing.filter { it.parentId == categoryId }
        if (children.isEmpty()) return 1
        return 1 + children.maxOf { subtreeHeight(it.id, existing, visited) }
    }

    private fun hasSiblingWithName(
        existing: List<Category>,
        parentId: String?,
        name: String,
        excludingId: String?,
    ): Boolean {
        val normalized = name.trim().lowercase()
        return existing.any { candidate ->
            candidate.id != excludingId &&
                candidate.parentId == parentId &&
                candidate.archivedAt == null &&
                candidate.name.trim().lowercase() == normalized
        }
    }

    companion object {
        /** Root = level 1, child = level 2, grandchild = level 3. No level 4 is allowed. */
        const val MAX_DEPTH = 3
    }
}
