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

    private fun activeGroups(): List<CategoryGroupUiState> {
        val active = categories.filter { it.archivedAt == null }
        return active
            .filter { it.parentId == null }
            .sortedBy { it.sortOrder }
            .map { root ->
                CategoryGroupUiState(
                    root = root.toRow(),
                    children = active
                        .filter { it.parentId == root.id }
                        .sortedBy { it.sortOrder }
                        .map { it.toRow() },
                )
            }
    }

    /**
     * A flat list, not a tree. An archived child whose parent is still active
     * has nowhere to nest, and one whose parent is also archived would hide
     * under a collapsed row — so the archived tab spells out each row's place
     * instead of drawing it.
     */
    private fun archivedGroups(): List<CategoryGroupUiState> {
        val namesById = categories.associate { it.id to it.name }
        return categories
            .filter { it.archivedAt != null }
            .sortedBy { it.sortOrder }
            .map { archived ->
                val parentName = archived.parentId?.let { namesById[it] }
                CategoryGroupUiState(
                    root = archived.toRow(
                        breadcrumb = if (parentName == null) {
                            CategoriesLabels.BREADCRUMB_ROOT
                        } else {
                            parentName + CategoriesLabels.BREADCRUMB_CHILD_SUFFIX
                        },
                    ),
                )
            }
    }

    private fun Category.toRow(breadcrumb: String? = null) = CategoryRowUiState(
        id = id,
        name = name,
        iconKey = icon,
        colorKey = color,
        isSystem = isSystemDefault,
        breadcrumb = breadcrumb,
    )
}
