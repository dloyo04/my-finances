package com.myfinances.categorization.domain

/**
 * Validates proposed changes to a category tree against the tree's structural invariants.
 *
 * Pure domain logic with no persistence: callers pass in the current set of categories and
 * get back a [CategoryTreeResult] describing whether the proposed create or move is safe.
 */
class CategoryTreeService {

    /**
     * Validates creating a new category named [name] under [parentId].
     *
     * Checked in order: the parent must exist, the resulting depth must not exceed
     * [MAX_DEPTH], and no non-archived sibling may already use the same name.
     */
    fun validateCreate(
        existing: List<Category>,
        name: String,
        parentId: String?,
    ): CategoryTreeResult {
        val byId = existing.associateBy { it.id }

        if (parentId != null) {
            val parent = byId[parentId] ?: return CategoryTreeResult.ParentNotFound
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
     * [newParentId] (null means moving it to the root).
     *
     * A category can never become its own ancestor: this is checked both for a direct
     * cycle and for any deeper subtree that would be pushed past [MAX_DEPTH] as a result
     * of nesting under one of its own descendants.
     */
    fun validateMove(
        existing: List<Category>,
        categoryId: String,
        newParentId: String?,
    ): CategoryTreeResult {
        val byId = existing.associateBy { it.id }
        val category = byId[categoryId] ?: return CategoryTreeResult.ParentNotFound

        // the moved category carries its whole subtree; its deepest descendant must still
        // fit within MAX_DEPTH once re-nested under the new parent
        val movedHeight = subtreeHeight(categoryId, existing)

        if (newParentId != null) {
            val newParent = byId[newParentId] ?: return CategoryTreeResult.ParentNotFound

            // walking up from the new parent must never reach the category being moved,
            // otherwise the category would become its own ancestor
            var ancestor: Category? = newParent
            while (ancestor != null) {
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

        if (hasSiblingWithName(existing, newParentId, category.name, excludingId = categoryId)) {
            return CategoryTreeResult.DuplicateSiblingName
        }

        return CategoryTreeResult.Valid
    }

    /** Root categories are level 1; each `parentId` hop adds one level. */
    private fun levelOf(category: Category, byId: Map<String, Category>): Int {
        var level = 1
        var current = category
        while (true) {
            val parent = current.parentId?.let { byId[it] } ?: return level
            level += 1
            current = parent
        }
    }

    /** Number of levels in the subtree rooted at [categoryId], counting the root itself as 1. */
    private fun subtreeHeight(categoryId: String, existing: List<Category>): Int {
        val children = existing.filter { it.parentId == categoryId }
        if (children.isEmpty()) return 1
        return 1 + children.maxOf { subtreeHeight(it.id, existing) }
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
