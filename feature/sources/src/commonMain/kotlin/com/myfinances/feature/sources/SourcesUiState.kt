package com.myfinances.feature.sources

/**
 * One row in the list, already resolved to what the screen draws.
 *
 * [iconKey] and [colorKey] stay as the keys the domain persisted rather than
 * arriving as a glyph and a colour, same reasoning `CategoryRowUiState`
 * documents: the screen resolves them through the design system's catalogs.
 */
data class SourceRowUiState(
    val id: String,
    val name: String,
    val iconKey: String?,
    val colorKey: String?,
    val isSeparateContext: Boolean,
    val monthlySummary: String? = null,
)

/**
 * Why the list is showing nothing. Two cases, same shape as
 * `CategoriesEmptyReason`'s reasoning: which
 * sentence a blank list reads is a product answer, decided once here rather
 * than re-derived on every tab.
 */
enum class SourcesEmptyReason {
    NoSourcesYet,
    NothingArchived,
}

enum class SourcesTab {
    Active,
    Archived,
}

/**
 * Whatever is currently sitting over the list, or `null` for nothing.
 *
 * One nullable slot, same reasoning `CategoriesDialog`'s KDoc gives. Income
 * sources have no system concept, so there is no third case here — only the
 * one confirmation the trailing action can ever ask for.
 */
sealed interface SourcesDialog {

    /**
     * Carries [sourceId] as well as [name] because confirming has to act on
     * the row that was tapped, and a name is not an identity.
     */
    data class ConfirmArchive(val sourceId: String, val name: String) : SourcesDialog
}

/**
 * Everything the sources screen renders.
 *
 * Deliberately FLAT: no `collapsedIds`, no group type of any kind — income
 * sources have no hierarchy, so there is nothing here to collapse. [rows] are
 * always siblings, whichever tab is showing.
 *
 * [emptyReason] is decided by the state holder, not derived by the screen —
 * same reasoning `CategoriesUiState.emptyReason`'s KDoc gives.
 */
data class SourcesUiState(
    val tab: SourcesTab = SourcesTab.Active,
    val rows: List<SourceRowUiState> = emptyList(),
    val emptyReason: SourcesEmptyReason? = null,
    val dialog: SourcesDialog? = null,
)
