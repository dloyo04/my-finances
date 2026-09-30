package com.myfinances.feature.sources

import com.myfinances.sources.usecase.CreateIncomeSourceUseCase
import com.myfinances.sources.usecase.EditIncomeSourceUseCase

/**
 * Every human-facing string the income source edit screen renders, in one
 * object — the same shape `CategoryEditLabels` already uses.
 */
object SourceEditLabels {
    const val TITLE_CREATE = "Nueva fuente"
    const val TITLE_EDIT = "Editar fuente"

    const val NAME_SECTION = "Nombre"
    const val NAME_PLACEHOLDER = "Ej. Freelance"
    const val PREVIEW_PLACEHOLDER = "Nombre de la fuente"
    const val PREVIEW_SUBTITLE = "Así se va a ver al elegir un ingreso"

    const val ICON_SECTION = "Ícono"
    const val COLOR_SECTION = "Color"

    const val SEPARATE_CONTEXT_TITLE = "Contexto separado"
    const val SEPARATE_CONTEXT_DESCRIPTION =
        "Separa los movimientos de esta fuente en los reportes."

    /**
     * Shown instead of [SEPARATE_CONTEXT_DESCRIPTION] whenever the source
     * actually has movements and the toggle either is (or was, this session)
     * separate. Turning the toggle off merges those movements back into the
     * shared reports, and this copy is what says so, in place of a
     * confirmation dialog the owner decided against.
     */
    const val SEPARATE_CONTEXT_DESCRIPTION_WARNING =
        "Esta fuente ya tiene movimientos registrados. Si la desactivas, esos movimientos " +
            "se mezclan con el resto en los reportes."

    const val CLOSE_DESCRIPTION = "Cerrar"
    const val SAVE_DESCRIPTION = "Guardar fuente"
    const val SAVE_LABEL = "Guardar"

    /**
     * Which copy the toggle's own description renders — a pure function of
     * [SourceEditUiState], not a value stored on it: whether the warning
     * shows depends on either the LIVE toggle reading `hasMovements` while
     * still on, or [SourceEditUiState.warnsAboutRemerge] once it has been
     * turned off. Both follow the same rule: the copy changes only when the
     * source has movements, because only then is there anything to re-merge.
     */
    fun separateContextDescription(state: SourceEditUiState): String =
        if ((state.isSeparateContext && state.hasMovements) || state.warnsAboutRemerge) {
            SEPARATE_CONTEXT_DESCRIPTION_WARNING
        } else {
            SEPARATE_CONTEXT_DESCRIPTION
        }

    /**
     * What a refused save tells the user, keyed to the outcome that refused
     * it — same reasoning `CategoryEditLabels.refusalMessage`'s KDoc gives.
     */
    fun refusalMessage(result: CreateIncomeSourceUseCase.Result): String? = when (result) {
        is CreateIncomeSourceUseCase.Result.Created -> null
        CreateIncomeSourceUseCase.Result.BlankName -> "El nombre no puede estar vacío."
    }

    fun refusalMessage(result: EditIncomeSourceUseCase.Result): String? = when (result) {
        EditIncomeSourceUseCase.Result.Updated -> null
        EditIncomeSourceUseCase.Result.IncomeSourceNotFound -> "La fuente ya no existe."
        EditIncomeSourceUseCase.Result.BlankName -> "El nombre no puede estar vacío."
    }
}
