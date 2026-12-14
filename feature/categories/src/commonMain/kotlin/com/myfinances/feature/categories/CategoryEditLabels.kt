package com.myfinances.feature.categories

import com.myfinances.categorization.usecase.CreateCategoryUseCase
import com.myfinances.categorization.usecase.EditCategoryUseCase

/**
 * Every human-facing string the category edit screen renders, in one object —
 * the same shape [CategoriesLabels] already uses.
 */
object CategoryEditLabels {
    const val TITLE_CREATE = "Nueva categoría"
    const val TITLE_EDIT = "Editar categoría"

    const val NAME_SECTION = "Nombre"
    const val NAME_PLACEHOLDER = "Ej. Mascotas"
    const val PREVIEW_PLACEHOLDER = "Nombre de la categoría"
    const val PREVIEW_SUBTITLE = "Vista previa en listas"

    const val ICON_SECTION = "Ícono"
    const val COLOR_SECTION = "Color"

    const val PARENT_SECTION = "Categoría padre"
    const val PARENT_DEFAULT_LABEL = "Ninguna — categoría raíz"
    const val PARENT_LOCKED_HELPER = "No se puede cambiar la jerarquía de una categoría del sistema."
    const val PARENT_PICKER_TITLE = "Seleccionar categoría padre"

    const val SYSTEM_BANNER_BODY =
        "Categoría del sistema — el nombre y la categoría padre no se pueden modificar. " +
            "Puedes cambiar su ícono y color."

    const val CLOSE_DESCRIPTION = "Cerrar"
    const val SAVE_DESCRIPTION = "Guardar categoría"
    const val SAVE_LABEL = "Guardar"

    const val NAME_LOCKED_DESCRIPTION = "Nombre bloqueado"
    const val PARENT_LOCKED_DESCRIPTION = "Categoría padre bloqueada"
    const val PARENT_EDITABLE_DESCRIPTION = "Seleccionar categoría padre"

    /**
     * What a refused save tells the user, keyed to the outcome that refused it.
     * Lives here rather than in the ViewModel — the mapping is UI copy, not a
     * decision the state holder has any business making twice.
     */
    fun refusalMessage(result: EditCategoryUseCase.Result): String? = when (result) {
        EditCategoryUseCase.Result.Updated -> null
        EditCategoryUseCase.Result.CategoryNotFound -> "La categoría ya no existe."
        EditCategoryUseCase.Result.DuplicateSiblingName ->
            "Ya existe una categoría con ese nombre en este nivel."
        EditCategoryUseCase.Result.MaxDepthExceeded ->
            "No se pueden anidar más niveles de categorías."
        EditCategoryUseCase.Result.ParentNotFound -> "La categoría padre seleccionada ya no existe."
        EditCategoryUseCase.Result.CyclicParent ->
            "No se puede mover una categoría dentro de sí misma."
        EditCategoryUseCase.Result.BlankName -> "El nombre no puede estar vacío."
        EditCategoryUseCase.Result.ArchivedParent ->
            "No se puede asignar una categoría padre archivada."
        EditCategoryUseCase.Result.CannotRenameSystemCategory ->
            "Las categorías del sistema no se pueden renombrar."
        EditCategoryUseCase.Result.CannotReparentSystemCategory -> PARENT_LOCKED_HELPER
    }

    fun refusalMessage(result: CreateCategoryUseCase.Result): String? = when (result) {
        is CreateCategoryUseCase.Result.Created -> null
        CreateCategoryUseCase.Result.DuplicateSiblingName ->
            "Ya existe una categoría con ese nombre en este nivel."
        CreateCategoryUseCase.Result.MaxDepthExceeded ->
            "No se pueden anidar más niveles de categorías."
        CreateCategoryUseCase.Result.ParentNotFound -> "La categoría padre seleccionada ya no existe."
        CreateCategoryUseCase.Result.BlankName -> "El nombre no puede estar vacío."
        CreateCategoryUseCase.Result.ArchivedParent ->
            "No se puede asignar una categoría padre archivada."
        CreateCategoryUseCase.Result.ReservedIdPrefix -> "No se pudo crear la categoría."
    }

    /**
     * What the pickers call each option out loud.
     *
     * The keys the catalogs are addressed by are persistence identifiers, and
     * announcing "paw-print" or "teal" hands the user an internal string. Both
     * pickers take the name from their CALLER precisely so that this decision
     * is made where the language is known, and the language is known here.
     *
     * A missing entry throws rather than falling back to the key, because a
     * fallback would put the internal string back on screen in the one case
     * nobody is looking — the picker grid growing a glyph that this map has
     * not caught up with.
     */
    fun iconName(key: String): String = requireNotNull(ICON_NAMES[key]) {
        "CategoryEditLabels: the icon picker offers \"$key\" and nothing here names it"
    }

    fun colorName(key: String): String = requireNotNull(COLOR_NAMES[key]) {
        "CategoryEditLabels: the colour picker offers \"$key\" and nothing here names it"
    }

    private val ICON_NAMES = mapOf(
        "fork-knife" to "Comida",
        "shopping-cart" to "Supermercado",
        "moped" to "Delivery",
        "car" to "Auto",
        "gas-pump" to "Combustible",
        "bus" to "Transporte",
        "house" to "Hogar",
        "receipt" to "Cuentas",
        "lightning" to "Servicios",
        "first-aid-kit" to "Salud",
        "confetti" to "Salidas",
        "television-simple" to "Entretenimiento",
        "money" to "Dinero",
        "briefcase" to "Trabajo",
        "paw-print" to "Mascotas",
        "shopping-bag" to "Compras",
        "airplane-tilt" to "Viajes",
        "graduation-cap" to "Educación",
    )

    private val COLOR_NAMES = mapOf(
        "green" to "Verde",
        "red" to "Rojo",
        "amber" to "Ámbar",
        "blue" to "Azul",
        "purple" to "Violeta",
        "teal" to "Turquesa",
        "pink" to "Rosa",
        "orange" to "Naranja",
    )
}
