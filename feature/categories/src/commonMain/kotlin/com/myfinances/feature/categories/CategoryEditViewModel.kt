package com.myfinances.feature.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.categorization.usecase.CreateCategoryUseCase
import com.myfinances.categorization.usecase.EditCategoryUseCase
import com.myfinances.designsystem.color.EntitySwatch
import com.myfinances.designsystem.icon.EntityIcon
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Clock

/** Creates one new category, reporting the use case's own result vocabulary unchanged. */
typealias CreateCategory = suspend (
    id: String,
    name: String,
    parentId: String?,
    kind: CategoryKind,
    icon: String?,
    color: String?,
) -> CreateCategoryUseCase.Result

/** Renames, reparents and/or restyles an existing category. */
typealias EditCategory = suspend (
    categoryId: String,
    name: String,
    parentId: String?,
    kind: CategoryKind?,
    icon: String?,
    color: String?,
) -> EditCategoryUseCase.Result

/**
 * State holder for creating or editing one category.
 *
 * [categoryId] is `null` for create mode. [creationKind] carries what the
 * two-step add sheet already decided: a fixed [CategoryKind] for a root
 * category, or nothing at all for a nested one — its kind is not known until
 * the user picks a parent, at which point [onParentSelect] inherits it.
 *
 * Cross-kind reparenting is decided ENTIRELY by [parentOptions]' own filter,
 * not by a new domain rule: `EditCategoryUseCase` has no kind check of its own
 * (a verified fact, not an assumption), so a picker that never offers a
 * different-kind parent is what keeps the case from arising at all. Nothing
 * here calls into `:shared:categorization` differently because of it.
 */
class CategoryEditViewModel(
    private val categoryId: String?,
    private val creationKind: CategoryCreationKind?,
    observeCategories: ObserveCategories,
    private val createCategory: CreateCategory,
    private val editCategory: EditCategory,
    private val newId: () -> String = { defaultCategoryId() },
) : ViewModel() {

    private val _state = MutableStateFlow(
        CategoryEditUiState(
            mode = if (categoryId == null) CategoryEditMode.Create else CategoryEditMode.Edit,
            categoryId = categoryId,
            kind = (creationKind as? CategoryCreationKind.Root)?.kind ?: CategoryKind.EXPENSE,
        ),
    )
    val state: StateFlow<CategoryEditUiState> = _state.asStateFlow()

    /**
     * Drawn once, not once per attempt. A refused creation persisted nothing,
     * so a fresh id per retry would be harmless — but it would also mean the
     * row the user finally creates carries an id that depends on how many
     * times they were refused, which is a thing nobody should have to reason
     * about later.
     */
    private val idForCreation: String? = if (categoryId == null) newId() else null

    private var categories: List<Category> = emptyList()
    private var hydrated = false

    init {
        viewModelScope.launch {
            observeCategories().collect { latest ->
                categories = latest
                hydrateIfNeeded()
                _state.value = _state.value.copy(parentOptions = buildParentOptions())
            }
        }
    }

    /** Populates every field from the persisted category exactly once, on its first arrival. */
    private fun hydrateIfNeeded() {
        if (hydrated) return
        val id = categoryId ?: return
        val category = categories.firstOrNull { it.id == id } ?: return
        hydrated = true
        _state.value = _state.value.copy(
            name = category.name,
            iconKey = category.icon ?: _state.value.iconKey,
            colorKey = category.color ?: _state.value.colorKey,
            kind = category.kind,
            parentId = category.parentId,
            parentName = category.parentId?.let { pid -> categories.firstOrNull { it.id == pid }?.name },
            isSystem = category.isSystemDefault,
        )
    }

    /**
     * Same-kind, non-archived, non-self, non-descendant — the whole rule that
     * keeps an illegal reparent unreachable through this screen. In create
     * mode there is no self to exclude; the kind filter still applies for a
     * root creation (its kind was fixed by the add sheet) but not for a
     * nested one, whose kind is exactly what picking a parent decides.
     */
    private fun buildParentOptions(): List<CategoryParentOptionUiState> {
        val self = categoryId?.let { id -> categories.firstOrNull { it.id == id } }
        val excluded: Set<String> = if (self != null) descendantsOf(self.id) + self.id else emptySet()
        val kindFilter: CategoryKind? = when {
            self != null -> self.kind
            creationKind is CategoryCreationKind.Root -> creationKind.kind
            else -> null
        }
        return categories
            .asSequence()
            .filter { it.archivedAt == null }
            .filter { it.id !in excluded }
            .filter { kindFilter == null || it.kind == kindFilter }
            .map { CategoryParentOptionUiState(id = it.id, name = it.name) }
            .toList()
    }

    private fun descendantsOf(id: String): Set<String> {
        val children = categories.filter { it.parentId == id }.map { it.id }
        return children.toSet() + children.flatMap { descendantsOf(it) }.toSet()
    }

    fun onNameChange(name: String) {
        if (_state.value.isSystem) return
        _state.value = _state.value.copy(name = name, refusalMessage = null)
    }

    fun onIconSelect(icon: EntityIcon) {
        _state.value = _state.value.copy(iconKey = icon.key)
    }

    fun onColorSelect(swatch: EntitySwatch) {
        _state.value = _state.value.copy(colorKey = swatch.key)
    }

    fun onParentRowClick() {
        if (_state.value.isSystem) return
        _state.value = _state.value.copy(isParentPickerVisible = true)
    }

    fun onDismissParentPicker() {
        _state.value = _state.value.copy(isParentPickerVisible = false)
    }

    /** [parentId] `null` puts the category back at the root. */
    fun onParentSelect(parentId: String?) {
        val parent = parentId?.let { id -> categories.firstOrNull { it.id == id } }
        _state.value = _state.value.copy(
            parentId = parentId,
            parentName = parent?.name,
            kind = parent?.kind ?: _state.value.kind,
            isParentPickerVisible = false,
        )
    }

    fun onSave() {
        val snapshot = _state.value
        if (!snapshot.canSave) return
        val trimmedName = snapshot.name.trim()

        viewModelScope.launch {
            if (snapshot.mode == CategoryEditMode.Create) {
                val result = createCategory(
                    checkNotNull(idForCreation),
                    trimmedName,
                    snapshot.parentId,
                    snapshot.kind,
                    snapshot.iconKey,
                    snapshot.colorKey,
                )
                _state.value = if (result is CreateCategoryUseCase.Result.Created) {
                    // The refusal is cleared as well as the save recorded: a
                    // retry that succeeds while the previous complaint is still
                    // on screen tells the user their save failed again.
                    _state.value.copy(refusalMessage = null, saved = true)
                } else {
                    _state.value.copy(refusalMessage = CategoryEditLabels.refusalMessage(result))
                }
            } else {
                val result = editCategory(
                    checkNotNull(snapshot.categoryId),
                    trimmedName,
                    snapshot.parentId,
                    null,
                    snapshot.iconKey,
                    snapshot.colorKey,
                )
                _state.value = if (result == EditCategoryUseCase.Result.Updated) {
                    _state.value.copy(refusalMessage = null, saved = true)
                } else {
                    _state.value.copy(refusalMessage = CategoryEditLabels.refusalMessage(result))
                }
            }
        }
    }
}

/**
 * A category-scoped identifier. Called once per ViewModel by the property
 * above, never per attempt — the same reasoning `OnboardingViewModel`'s own
 * generator documents. Prefixed away from `cat-`, which
 * `CreateCategoryUseCase` reserves for the seeded system tree.
 */
private fun defaultCategoryId(): String =
    "ucat-" + Clock.System.now().toEpochMilliseconds().toString(36) +
        "-" + Random.nextInt(from = 0x10000, until = 0xFFFFF).toString(16)
