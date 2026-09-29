package com.myfinances.feature.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myfinances.categorization.domain.Category
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The stream of every category, archived ones included. A function type rather
 * than the repository itself — same seam the ledger's state holders use: this
 * needs "something that answers a list of categories", not a port with five
 * other methods on it.
 */
typealias ObserveCategories = () -> Flow<List<Category>>

/** Archives one category by id, reporting nothing this screen acts on. */
typealias ArchiveCategory = suspend (String) -> Unit

/** Restores one archived category by id. */
typealias UnarchiveCategory = suspend (String) -> Unit

/**
 * State holder for the categories screen.
 *
 * It owns the two answers the screen is not allowed to work out for itself:
 * which sentence a blank list shows, and whether a request to archive is a
 * question or a refusal. The screen reports that the user tapped; this decides
 * what that means.
 *
 * The tree is rebuilt from the flow on every emission rather than mutated in
 * place. Archiving a category changes which rows exist AND which tab they are
 * on, so an incremental update would have to reproduce the same grouping
 * anyway — and the two copies would be the thing that drifts.
 */
class CategoriesViewModel(
    observeCategories: ObserveCategories,
    private val archiveCategory: ArchiveCategory,
    private val unarchiveCategory: UnarchiveCategory,
) : ViewModel() {

    private val _state = MutableStateFlow(CategoriesUiState())
    val state: StateFlow<CategoriesUiState> = _state.asStateFlow()

    private var categories: List<Category> = emptyList()

    init {
        viewModelScope.launch {
            observeCategories().collect { latest ->
                categories = latest
                _state.value = _state.value.rebuilt()
            }
        }
    }

    fun onTabSelect(tab: CategoriesTab) {
        _state.value = _state.value.copy(tab = tab).rebuilt()
    }

    fun onToggleGroup(categoryId: String) {
        val collapsed = _state.value.collapsedIds
        _state.value = _state.value.copy(
            collapsedIds = if (categoryId in collapsed) collapsed - categoryId else collapsed + categoryId,
        )
    }

    /**
     * The one gesture with three answers, which is why it lives here.
     *
     * On the archived tab the same trailing control restores rather than
     * archives, and restoring asks nothing: it puts a row back where it was and
     * the user can archive it again in one tap. Only the destructive direction
     * is worth a confirmation.
     */
    fun onArchiveClick(categoryId: String) {
        val category = categories.firstOrNull { it.id == categoryId } ?: return

        when {
            _state.value.tab == CategoriesTab.Archived -> {
                viewModelScope.launch { unarchiveCategory(categoryId) }
            }

            category.isSystemDefault -> {
                _state.value = _state.value.copy(
                    dialog = CategoriesDialog.SystemBlocked(name = category.name),
                )
            }

            else -> {
                _state.value = _state.value.copy(
                    dialog = CategoriesDialog.ConfirmArchive(
                        categoryId = category.id,
                        name = category.name,
                    ),
                )
            }
        }
    }

    fun onConfirmArchive(categoryId: String) {
        _state.value = _state.value.copy(dialog = null)
        viewModelScope.launch { archiveCategory(categoryId) }
    }

    fun onAddClick() {
        _state.value = _state.value.copy(dialog = CategoriesDialog.AddChoice)
    }

    /** Choosing a root category does not commit yet — it still needs a kind. */
    fun onAddRootChosen() {
        _state.value = _state.value.copy(dialog = CategoriesDialog.AddRootKind)
    }

    /** Returns from the kind step to the first choice, losing nothing but the step. */
    fun onBackToAddChoice() {
        _state.value = _state.value.copy(dialog = CategoriesDialog.AddChoice)
    }

    /**
     * Picking a kind is the sheet's last question — nothing is left for it to
     * hold open. What happens with the answer is the caller's own concern, the
     * same split [onAddClick]'s sheet already draws for the nested branch.
     */
    fun onRootKindChosen() {
        _state.value = _state.value.copy(dialog = null)
    }

    fun onDismissDialog() {
        _state.value = _state.value.copy(dialog = null)
    }

    /**
     * Rebuilds [CategoriesUiState.groups] and [CategoriesUiState.emptyReason]
     * for whichever tab is showing, leaving the user's own choices — which tab,
     * which groups are closed, what is open over the list — untouched.
     */
    private fun CategoriesUiState.rebuilt(): CategoriesUiState {
        val groups = when (tab) {
            CategoriesTab.Active -> activeGroups()
            CategoriesTab.Archived -> archivedGroups()
        }
        val emptyReason = when {
            groups.isNotEmpty() -> null
            tab == CategoriesTab.Archived -> CategoriesEmptyReason.NothingArchived
            else -> CategoriesEmptyReason.NoCategoriesYet
        }
        return copy(groups = groups, emptyReason = emptyReason)
    }

    /**
     * Every level the domain allows, not only the first two.
     *
     * `CategoryTreeService.MAX_DEPTH` is 3 — root, child, grandchild — and a
     * group that stopped at direct children made a legal grandchild vanish
     * from the screen while it still existed and still collected entries.
     *
     * The descendants arrive FLAT, in draw order, each carrying its own depth.
     * A nested structure would model the tree more faithfully and buy nothing:
     * the collapse belongs to the root, so a per-level one is a control the
     * reference screen does not have and nobody asked for.
     */
    private fun activeGroups(): List<CategoryGroupUiState> {
        val active = categories.filter { it.archivedAt == null }
        val childrenByParent = active.groupBy { it.parentId }

        fun descendantsOf(parentId: String, depth: Int): List<CategoryRowUiState> =
            childrenByParent[parentId]
                .orEmpty()
                .sortedBy { it.sortOrder }
                .flatMap { child ->
                    listOf(child.toRow(depth = depth)) + descendantsOf(child.id, depth + 1)
                }

        return childrenByParent[null]
            .orEmpty()
            .sortedBy { it.sortOrder }
            .map { root ->
                CategoryGroupUiState(
                    root = root.toRow(),
                    descendants = descendantsOf(root.id, depth = 1),
                )
            }
    }

    /**
     * A flat list, not a tree. An archived child whose parent is still active
     * has nowhere to nest, and one whose parent is also archived would hide
     * under a collapsed row — so the archived tab spells out each row's place
     * instead of drawing it.
     *
     * The breadcrumb names the WHOLE ancestry, outermost first. One parent
     * name stopped being enough the moment three levels became possible: an
     * archived grandchild labelled only with its parent reads as though it
     * hung directly off that parent's parent.
     */
    private fun archivedGroups(): List<CategoryGroupUiState> {
        return categories
            .filter { it.archivedAt != null }
            .sortedBy { it.sortOrder }
            .map { archived ->
                CategoryGroupUiState(
                    root = archived.toRow(breadcrumb = CategoriesLabels.breadcrumb(ancestorNames(archived))),
                )
            }
    }

    /**
     * Every ancestor of [category], outermost first.
     *
     * Walks the whole chain rather than reading one parent: an archived
     * grandchild named after its parent alone reads as though it hung directly
     * off that parent's parent. Guarded against a cycle the domain forbids but
     * a corrupt row could still hold — a breadcrumb is not the place to hang
     * the app.
     */
    private fun ancestorNames(category: Category): List<String> {
        val byId = categories.associateBy { it.id }
        val names = mutableListOf<String>()
        val seen = mutableSetOf(category.id)
        var parent = category.parentId?.let { byId[it] }
        while (parent != null && seen.add(parent.id)) {
            names += parent.name
            parent = parent.parentId?.let { byId[it] }
        }
        return names.asReversed()
    }

    private fun Category.toRow(breadcrumb: String? = null, depth: Int = 0) = CategoryRowUiState(
        id = id,
        name = name,
        iconKey = icon,
        colorKey = color,
        isSystem = isSystemDefault,
        breadcrumb = breadcrumb,
        depth = depth,
    )
}
