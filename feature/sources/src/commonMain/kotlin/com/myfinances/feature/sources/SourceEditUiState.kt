package com.myfinances.feature.sources

import com.myfinances.designsystem.icon.entityIconFallbackKey

/** Whether the screen is naming something new or restyling something that already exists. */
enum class SourceEditMode {
    Create,
    Edit,
}

/**
 * Everything the income source edit screen renders.
 *
 * Structurally the same shape as `CategoryEditUiState` minus the system/parent
 * concepts income sources never carry — see that state's own KDoc for the
 * reasoning behind [canSave] being computed rather than stored.
 *
 * [hasMovements] is resolved ONCE per form open by the ViewModel — see
 * [SourceEditViewModel] — and never re-queried here.
 * [sourceWasSeparate] is the source's OWN [com.myfinances.sources.domain.IncomeSource.isSeparateContext]
 * as it was hydrated from persistence, kept separate from the live
 * [isSeparateContext] the user is currently editing — the two diverge exactly
 * when the user has touched the toggle in this session, which is what
 * [warnsAboutRemerge] needs to tell "always was off" apart from "just turned off".
 *
 * [warnsAboutRemerge] is computed rather than stored: it is a pure function of
 * four inputs, and a stored duplicate is a second place the same rule could
 * drift from the one every caller actually cares about — same reasoning
 * `CategoryEditUiState.canSave`'s own KDoc gives.
 */
data class SourceEditUiState(
    val mode: SourceEditMode = SourceEditMode.Create,
    val sourceId: String? = null,
    val name: String = "",
    val iconKey: String = entityIconFallbackKey,
    val colorKey: String = "green",
    val isSeparateContext: Boolean = false,
    val sourceWasSeparate: Boolean = false,
    val hasMovements: Boolean = false,
    val refusalMessage: String? = null,
    val saved: Boolean = false,
) {
    val canSave: Boolean get() = name.trim().isNotEmpty()

    val warnsAboutRemerge: Boolean
        get() = hasMovements && !isSeparateContext && mode == SourceEditMode.Edit && sourceWasSeparate
}
