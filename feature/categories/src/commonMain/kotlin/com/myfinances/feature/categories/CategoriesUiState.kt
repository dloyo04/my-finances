package com.myfinances.feature.categories

import com.myfinances.categorization.domain.CategoryKind

/**
 * One row in the tree, already resolved to what the screen draws.
 *
 * [iconKey] and [colorKey] stay as the keys the domain persisted rather than
 * arriving as a glyph and a colour. The screen resolves them through the design
 * system's catalogs, which is the only place that mapping is allowed to live —
 * a state holder that reached for an `ImageVector` would be making a design
 * decision on a background thread.
 */
data class CategoryRowUiState(
    val id: String,
    val name: String,
    val iconKey: String?,
    val colorKey: String?,
    val isSystem: Boolean,
    /**
     * Where this row sits in the tree, spelled out. Carried only on the
     * archived tab, which is a flat list: without it, "Streaming" and
     * "Suscripciones" look like peers when one of them is nested three levels
     * away from the other.
     */
    val breadcrumb: String? = null,
    /**
     * How far down the tree this row sits: 0 for a root, 1 for its child, 2
     * for a grandchild. `CategoryTreeService` allows three levels, so a group
     * is a flat list carrying its depth rather than a nested structure — the
     * collapse still belongs to the ROOT, and nesting the type would invite a
     * per-level collapse the reference screen does not have.
     */
    val depth: Int = 0,
)

/**
 * A root and every descendant under it, flattened in the order they are drawn
 * and each carrying its own [CategoryRowUiState.depth].
 *
 * [descendants] rather than `children`, because the list is no longer only one
 * level: a grandchild is legal — `CategoryTreeService.MAX_DEPTH` is 3 — and a
 * name that says "children" is how one went missing from this screen.
 */
data class CategoryGroupUiState(
    val root: CategoryRowUiState,
    val descendants: List<CategoryRowUiState> = emptyList(),
)

/**
 * Why the list is showing nothing.
 *
 * Two cases rather than three, and the missing third is worth naming: there is
 * no "you archived everything" state, because system categories cannot be
 * archived at all. Once the tree is seeded the active tab can never empty out,
 * so an empty active tab means the seeding never happened — which is what
 * [NoCategoriesYet] says.
 */
enum class CategoriesEmptyReason {
    NoCategoriesYet,
    NothingArchived,
}

enum class CategoriesTab {
    Active,
    Archived,
}

/**
 * Whatever is currently sitting over the list, or `null` for nothing.
 *
 * One nullable slot rather than a flag per surface, because these are mutually
 * exclusive in a way three booleans cannot express: two of them open on the
 * same gesture and differ only by an answer the screen is not allowed to know.
 * A set of flags would make "confirming an archive while the add sheet is up" a
 * representable state that nothing would ever mean to produce.
 */
sealed interface CategoriesDialog {

    /**
     * Carries [categoryId] as well as [name] because confirming has to act on
     * the row that was tapped, and a name is not an identity — two categories
     * under different parents may share one.
     */
    data class ConfirmArchive(val categoryId: String, val name: String) : CategoriesDialog

    /**
     * The refusal, which is an ACKNOWLEDGEMENT and not a question: there is
     * nothing here for the user to decide, so it offers no cancel.
     */
    data class SystemBlocked(val name: String) : CategoriesDialog

    /** Which kind of category to create — the sheet the header's action opens. */
    data object AddChoice : CategoriesDialog

    /**
     * The sheet's second step, reached only from [AddChoice] by choosing a root
     * category. A root needs an explicit income-or-expense answer before it can
     * exist at all — a nested category never reaches this step, because it
     * inherits its parent's kind instead.
     */
    data object AddRootKind : CategoriesDialog
}

/**
 * Everything the categories screen renders.
 *
 * [collapsedIds] rather than an expanded set, which is not a coin flip: the
 * reference opens every group by default and the user closes the ones they are
 * done with, so the set holds the exceptions. Storing the inverse would mean a
 * newly created category arrives closed, hidden under a root the user just
 * chose to put it in.
 *
 * [emptyReason] is decided by the state holder, not derived here from a pair of
 * flags. Which sentence a user reads when a list is blank is a product answer,
 * and a screen that worked it out itself would be the second place that answer
 * lived.
 */
data class CategoriesUiState(
    val tab: CategoriesTab = CategoriesTab.Active,
    val groups: List<CategoryGroupUiState> = emptyList(),
    val collapsedIds: Set<String> = emptySet(),
    val emptyReason: CategoriesEmptyReason? = null,
    val dialog: CategoriesDialog? = null,
)

/**
 * Which of the two things the add sheet offers the user picked, and — for a
 * root category — which [CategoryKind] it will carry.
 *
 * A sealed interface rather than a bare enum because [Root] is not complete
 * without an answer the sheet's second step collects: a root category cannot
 * exist without a kind, so the type that reports the choice is the type that
 * carries it. [Nested] stays a plain object — it carries no parent id, because
 * at this point there is no parent: choosing "subcategoría" opens a form whose
 * parent field is the next thing filled in, and the nested category inherits
 * its kind from whichever parent is chosen there.
 */
sealed interface CategoryCreationKind {
    data class Root(val kind: CategoryKind) : CategoryCreationKind
    data object Nested : CategoryCreationKind

    companion object {
        /**
         * Rebuilds a [Root] from the plain string a navigation route carried.
         *
         * The route cannot carry [CategoryKind] itself — serializing it would
         * put a navigation concern on a shared domain type — so it carries the
         * name, and the translation back belongs HERE rather than in the
         * composition root. The shell knows how to push a destination; what
         * that string meant is this module's own vocabulary.
         */
        fun rootOf(kindName: String): Root = Root(CategoryKind.valueOf(kindName))
    }
}
