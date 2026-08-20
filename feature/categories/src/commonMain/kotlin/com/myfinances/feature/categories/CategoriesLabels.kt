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

    const val EMPTY_NONE_TITLE = "Todavía no tienes categorías"
    const val EMPTY_NONE_BODY =
        "Al crear tu cuenta armamos un árbol de categorías por defecto para que " +
            "empieces a clasificar tus movimientos."

    const val EMPTY_ARCHIVED_TITLE = "No hay categorías archivadas"
    const val EMPTY_ARCHIVED_BODY = "Las categorías que archives van a aparecer acá."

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

    const val ARCHIVE_ACTION_DESCRIPTION = "Archivar"
    const val UNARCHIVE_ACTION_DESCRIPTION = "Restaurar"
    const val SYSTEM_LOCKED_DESCRIPTION = "Categoría del sistema"

    const val EXPAND_DESCRIPTION = "Mostrar subcategorías"
    const val COLLAPSE_DESCRIPTION = "Ocultar subcategorías"
}
