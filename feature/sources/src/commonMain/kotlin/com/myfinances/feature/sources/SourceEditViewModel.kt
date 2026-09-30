package com.myfinances.feature.sources

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myfinances.designsystem.color.EntitySwatch
import com.myfinances.designsystem.icon.EntityIcon
import com.myfinances.sources.domain.IncomeSource
import com.myfinances.sources.usecase.CreateIncomeSourceUseCase
import com.myfinances.sources.usecase.EditIncomeSourceUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Clock

/** Looks up one income source by id, or `null` if it no longer exists. */
typealias GetIncomeSource = suspend (id: String) -> IncomeSource?

/**
 * Whether an income source has any active movement recorded against it —
 * queried exactly once per form open, in [SourceEditViewModel.init], and never
 * again: it answers what was true when the form opened, and re-asking mid-edit
 * could flip the warning under the user's fingers.
 */
typealias HasIncomeSourceMovements = suspend (id: String) -> Boolean

/** Creates one new income source, reporting the use case's own result vocabulary unchanged. */
typealias CreateIncomeSource = suspend (
    id: String,
    name: String,
    isSeparateContext: Boolean,
    sortOrder: Int,
    icon: String?,
    color: String?,
) -> CreateIncomeSourceUseCase.Result

/** Renames, retoggles and/or restyles an existing income source. */
typealias EditIncomeSource = suspend (
    sourceId: String,
    name: String,
    isSeparateContext: Boolean,
    icon: String?,
    color: String?,
) -> EditIncomeSourceUseCase.Result

/**
 * State holder for creating or editing one income source.
 *
 * [sourceId] is `null` for create mode, mirroring `CategoryEditViewModel`'s own
 * shape. The movements query in [init] only ever runs for an EXISTING source —
 * a brand-new one cannot have movements yet, so querying for it would only
 * ever waste a call for an answer already known to be `false`.
 */
class SourceEditViewModel(
    private val sourceId: String?,
    private val getIncomeSource: GetIncomeSource,
    private val hasIncomeSourceMovements: HasIncomeSourceMovements,
    private val createIncomeSource: CreateIncomeSource,
    private val editIncomeSource: EditIncomeSource,
    private val newId: () -> String = { defaultSourceId() },
) : ViewModel() {

    private val _state = MutableStateFlow(
        SourceEditUiState(
            mode = if (sourceId == null) SourceEditMode.Create else SourceEditMode.Edit,
            sourceId = sourceId,
        ),
    )
    val state: StateFlow<SourceEditUiState> = _state.asStateFlow()

    /**
     * Drawn once, not once per attempt. A refused creation persisted nothing,
     * so a fresh id per retry would be harmless, but it would also make the
     * id of the row the user finally creates depend on how many times they
     * were refused first.
     */
    private val idForCreation: String? = if (sourceId == null) newId() else null

    /**
     * The save currently running, if any. A second tap while it runs is
     * ignored rather than queued: in create mode it would persist the same
     * source twice, and in edit mode it would only repeat the same write.
     */
    private var saveInFlight: Job? = null

    init {
        val id = sourceId
        if (id != null) {
            viewModelScope.launch {
                val existing = getIncomeSource(id)
                val hasMovements = hasIncomeSourceMovements(id)
                _state.value = _state.value.copy(hasMovements = hasMovements).let { withMovements ->
                    if (existing != null) {
                        withMovements.copy(
                            name = existing.name,
                            iconKey = existing.icon ?: withMovements.iconKey,
                            colorKey = existing.color ?: withMovements.colorKey,
                            isSeparateContext = existing.isSeparateContext,
                            sourceWasSeparate = existing.isSeparateContext,
                        )
                    } else {
                        withMovements
                    }
                }
            }
        }
    }

    fun onNameChange(name: String) {
        _state.value = _state.value.copy(name = name, refusalMessage = null)
    }

    fun onIconSelect(icon: EntityIcon) {
        _state.value = _state.value.copy(iconKey = icon.key)
    }

    fun onColorSelect(swatch: EntitySwatch) {
        _state.value = _state.value.copy(colorKey = swatch.key)
    }

    /**
     * Changes IMMEDIATELY, with no confirmation of any kind — the owner's
     * explicit decision against training the user to accept a dialog without
     * reading it. [SourceEditUiState.warnsAboutRemerge] is what tells the
     * story instead, through the description text under the toggle.
     */
    fun onSeparateContextChange(isSeparateContext: Boolean) {
        _state.value = _state.value.copy(isSeparateContext = isSeparateContext)
    }

    fun onSave() {
        val snapshot = _state.value
        if (!snapshot.canSave) return
        if (saveInFlight?.isActive == true) return
        val trimmedName = snapshot.name.trim()

        saveInFlight = viewModelScope.launch {
            if (snapshot.mode == SourceEditMode.Create) {
                val result = createIncomeSource(
                    checkNotNull(idForCreation),
                    trimmedName,
                    snapshot.isSeparateContext,
                    0,
                    snapshot.iconKey,
                    snapshot.colorKey,
                )
                _state.value = if (result is CreateIncomeSourceUseCase.Result.Created) {
                    // The refusal is cleared as well as the save recorded: a
                    // retry that succeeds while the previous complaint is still
                    // on screen tells the user their save failed again.
                    _state.value.copy(refusalMessage = null, saved = true)
                } else {
                    _state.value.copy(refusalMessage = SourceEditLabels.refusalMessage(result))
                }
            } else {
                val result = editIncomeSource(
                    checkNotNull(snapshot.sourceId),
                    trimmedName,
                    snapshot.isSeparateContext,
                    snapshot.iconKey,
                    snapshot.colorKey,
                )
                _state.value = if (result == EditIncomeSourceUseCase.Result.Updated) {
                    _state.value.copy(refusalMessage = null, saved = true)
                } else {
                    _state.value.copy(refusalMessage = SourceEditLabels.refusalMessage(result))
                }
            }
        }
    }
}

/**
 * A source-scoped identifier. Called once per ViewModel by `idForCreation`,
 * never per attempt, for the reason that property documents.
 */
private fun defaultSourceId(): String =
    "usrc-" + Clock.System.now().toEpochMilliseconds().toString(36) +
        "-" + Random.nextInt(from = 0x10000, until = 0xFFFFF).toString(16)
