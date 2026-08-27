package com.myfinances.feature.categories

import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.designsystem.icon.entityIconFallbackKey

/** Whether the screen is naming something new or restyling something that already exists. */
enum class CategoryEditMode {
    Create,
    Edit,
}

/** One legal destination for the parent selector — already filtered to same-kind, reachable options. */
data class CategoryParentOptionUiState(
    val id: String,
    val name: String,
)

/**
 * Everything the category edit screen renders.
 *
 * [canSave] is computed rather than stored: it is a pure function of [name],
 * and a stored duplicate is a second place the same rule could drift from the
 * one every caller actually cares about.
 *
 * [parentId] is `null` for a root category — the same meaning [Category.parentId]
 * already carries, so the screen never invents a second "no parent" sentinel.
 * [parentName] is `null` for exactly that case; the screen substitutes its own
 * placeholder copy rather than storing it here, so a locale change is one
 * label away instead of a second field to keep in sync with `null`.
 *
 * [isSystem] gates the name field and the parent selector only — never icon or
 * colour, which is the whole falsifiable point of the system-lock scenarios.
 */
data class CategoryEditUiState(
    val mode: CategoryEditMode = CategoryEditMode.Create,
    val categoryId: String? = null,
    val name: String = "",
    val iconKey: String = entityIconFallbackKey,
    val colorKey: String = "green",
    val kind: CategoryKind = CategoryKind.EXPENSE,
    val parentId: String? = null,
    val parentName: String? = null,
    val isSystem: Boolean = false,
    val parentOptions: List<CategoryParentOptionUiState> = emptyList(),
    val isParentPickerVisible: Boolean = false,
    val refusalMessage: String? = null,
    val saved: Boolean = false,
) {
    val canSave: Boolean get() = name.trim().isNotEmpty()
}
