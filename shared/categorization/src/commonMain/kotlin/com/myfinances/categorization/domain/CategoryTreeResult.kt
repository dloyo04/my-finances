package com.myfinances.categorization.domain

/**
 * Outcome of validating a proposed category tree edit against [CategoryTreeService].
 */
sealed class CategoryTreeResult {
    /** The proposed edit does not violate any tree invariant. */
    data object Valid : CategoryTreeResult()

    /** The proposed parent is already at the deepest allowed level. */
    data object MaxDepthExceeded : CategoryTreeResult()

    /** Another non-archived category with the same parent already uses this name. */
    data object DuplicateSiblingName : CategoryTreeResult()

    /** The referenced parent category does not exist among the current categories. */
    data object ParentNotFound : CategoryTreeResult()

    /** Reparenting would make the category its own ancestor. */
    data object CyclicParent : CategoryTreeResult()

    /** The proposed name is blank (empty or whitespace only). */
    data object BlankName : CategoryTreeResult()

    /** The referenced parent exists but is archived, so it cannot take new children. */
    data object ArchivedParent : CategoryTreeResult()
}
