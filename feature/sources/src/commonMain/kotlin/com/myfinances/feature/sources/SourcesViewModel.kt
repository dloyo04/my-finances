package com.myfinances.feature.sources

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myfinances.sources.domain.IncomeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The stream of every income source, archived ones included. A function type
 * rather than the repository itself, same seam `ObserveCategories` uses.
 */
typealias ObserveIncomeSources = () -> Flow<List<IncomeSource>>

/** Archives one income source by id, reporting nothing this screen acts on. */
typealias ArchiveIncomeSource = suspend (String) -> Unit

/** Restores one archived income source by id. */
typealias UnarchiveIncomeSource = suspend (String) -> Unit

/**
 * State holder for the sources screen.
 *
 * Structurally simpler than `CategoriesViewModel` on purpose: income sources
 * have no hierarchy and no system concept, so there is no tree to rebuild, no
 * collapsed-group bookkeeping, and no refusal dialog to raise — only which
 * sentence a blank list shows, and whether a tap on the trailing action is a
 * question or an immediate restore.
 */
class SourcesViewModel(
    observeIncomeSources: ObserveIncomeSources,
    private val archiveIncomeSource: ArchiveIncomeSource,
    private val unarchiveIncomeSource: UnarchiveIncomeSource,
) : ViewModel() {

    private val _state = MutableStateFlow(SourcesUiState())
    val state: StateFlow<SourcesUiState> = _state.asStateFlow()

    private var sources: List<IncomeSource> = emptyList()

    init {
        viewModelScope.launch {
            observeIncomeSources().collect { latest ->
                sources = latest
                _state.value = _state.value.rebuilt()
            }
        }
    }

    fun onTabSelect(tab: SourcesTab) {
        _state.value = _state.value.copy(tab = tab).rebuilt()
    }

    /**
     * The one gesture with two answers, same split `CategoriesViewModel`'s own
     * KDoc gives for its three-way version — this one has no system branch at
     * all, because a source can always be archived.
     */
    fun onArchiveClick(sourceId: String) {
        val source = sources.firstOrNull { it.id == sourceId } ?: return

        if (_state.value.tab == SourcesTab.Archived) {
            viewModelScope.launch { unarchiveIncomeSource(sourceId) }
        } else {
            _state.value = _state.value.copy(
                dialog = SourcesDialog.ConfirmArchive(sourceId = source.id, name = source.name),
            )
        }
    }

    fun onConfirmArchive(sourceId: String) {
        _state.value = _state.value.copy(dialog = null)
        viewModelScope.launch { archiveIncomeSource(sourceId) }
    }

    fun onDismissDialog() {
        _state.value = _state.value.copy(dialog = null)
    }

    private fun SourcesUiState.rebuilt(): SourcesUiState {
        val active = sources.filter { it.archivedAt == null }
        val archived = sources.filter { it.archivedAt != null }
        val rows = when (tab) {
            SourcesTab.Active -> active
            SourcesTab.Archived -> archived
        }.sortedBy { it.sortOrder }.map { it.toRow() }

        val emptyReason = when {
            rows.isNotEmpty() -> null
            tab == SourcesTab.Archived -> SourcesEmptyReason.NothingArchived
            else -> SourcesEmptyReason.NoSourcesYet
        }
        return copy(rows = rows, emptyReason = emptyReason)
    }

    private fun IncomeSource.toRow() = SourceRowUiState(
        id = id,
        name = name,
        iconKey = icon,
        colorKey = color,
        isSeparateContext = isSeparateContext,
    )
}
