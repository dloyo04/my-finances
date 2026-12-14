package com.myfinances.feature.categories

/**
 * Every human-facing string this screen renders, in one object — the same shape
 * `SettingsLabels` and `DashboardLabels` already use.
 */
object CategoriesLabels {
    const val TITLE = "Categorías"

    const val TAB_ACTIVE = "Activas"
    const val TAB_ARCHIVED = "Archivadas"

    const val ADD_DESCRIPTION = "Nueva categoría"

    const val EMPTY_NONE_TITLE = "Sin categorías"
    const val EMPTY_NONE_BODY =
        "Al configurar tu primera cuenta se crean categorías iniciales para clasificar tus movimientos."

    const val EMPTY_ARCHIVED_TITLE = "Sin categorías archivadas"
    const val EMPTY_ARCHIVED_BODY = "Las categorías archivadas aparecerán aquí."

    /**
     * Read out beneath a system category's name. It states the restriction
     * rather than the reason, because the reason only matters once the user
     * tries — and the archive dialog explains it there in full.
     */
    const val SYSTEM_ROW_NOTE = "Sistema · no se puede archivar"

    /** What a root-level category is called when the archived list names its place. */
    const val BREADCRUMB_ROOT = "Categoría raíz"

    /** Joins a parent's name to the fact that the row under it is nested. */
    const val BREADCRUMB_CHILD_SUFFIX = " › subcategoría"

    /** Separates one ancestor from the next when a row hangs more than one level deep. */
    const val BREADCRUMB_SEPARATOR = " › "

    /**
     * Names an archived row's place by its WHOLE ancestry, outermost first.
     *
     * One parent name is not enough once three levels are legal: a grandchild
     * labelled with only its parent reads as though it hung directly off that
     * parent's parent, and two grandchildren under different roots can share a
     * parent name.
     */
    fun breadcrumb(ancestorNames: List<String>): String =
        if (ancestorNames.isEmpty()) {
            BREADCRUMB_ROOT
        } else {
            ancestorNames.joinToString(BREADCRUMB_SEPARATOR) + BREADCRUMB_CHILD_SUFFIX
        }

    const val ARCHIVE_ACTION_DESCRIPTION = "Archivar"
    const val UNARCHIVE_ACTION_DESCRIPTION = "Restaurar"
    const val SYSTEM_LOCKED_DESCRIPTION = "Categoría del sistema"

    const val EXPAND_DESCRIPTION = "Mostrar subcategorías"
    const val COLLAPSE_DESCRIPTION = "Ocultar subcategorías"

    const val CANCEL = "Cancelar"

    fun archiveDialogTitle(name: String) = "¿Archivar \"$name\"?"

    /**
     * Says what survives before it says what stops. A user archiving a category
     * is usually worried about the history filed under it, and answering that
     * first is what makes the rest read as a limit rather than a loss.
     */
    const val ARCHIVE_DIALOG_BODY =
        "Se moverá a Archivadas. Los movimientos existentes conservan esta " +
            "categoría, pero no estará disponible para nuevos registros."
    const val ARCHIVE_DIALOG_CONFIRM = "Archivar"

    fun blockedDialogTitle(name: String) = "\"$name\" es una categoría del sistema"

    const val BLOCKED_DIALOG_BODY =
        "Las categorías del sistema no se pueden archivar ni eliminar. " +
            "Puedes cambiar su ícono y color, o dejar de utilizarla."
    const val BLOCKED_DIALOG_CONFIRM = "Entendido"

    const val ADD_SHEET_TITLE = "Nueva categoría"
    const val ADD_ROOT_TITLE = "Categoría raíz"
    const val ADD_ROOT_BODY = "Nivel principal, junto a Alimentación o Transporte."
    const val ADD_CHILD_TITLE = "Subcategoría"
    const val ADD_CHILD_BODY = "Anidada dentro de una categoría existente."

    const val ADD_KIND_STEP_TITLE = "Tipo de categoría"
    const val ADD_KIND_INCOME_TITLE = "Ingreso"
    const val ADD_KIND_INCOME_BODY = "Entradas de dinero, como salario o pagos."
    const val ADD_KIND_EXPENSE_TITLE = "Gasto"
    const val ADD_KIND_EXPENSE_BODY = "Salidas de dinero, como compras o servicios."
    const val BACK = "Volver"
}
