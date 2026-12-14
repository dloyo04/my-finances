package com.myfinances.feature.sources

/**
 * Every human-facing string this screen renders, in one object — the same
 * shape `CategoriesLabels` already uses.
 */
object SourcesLabels {
    const val TITLE = "Fuentes de ingreso"

    const val TAB_ACTIVE = "Activas"
    const val TAB_ARCHIVED = "Archivadas"

    const val ADD_DESCRIPTION = "Nueva fuente"

    const val EMPTY_NONE_TITLE = "Sin fuentes de ingreso"
    const val EMPTY_NONE_BODY =
        "Al configurar tu primera cuenta se crea una fuente inicial para registrar ingresos."

    const val EMPTY_ARCHIVED_TITLE = "Sin fuentes archivadas"
    const val EMPTY_ARCHIVED_BODY = "Las fuentes archivadas aparecerán aquí."

    /** The pill shown on a row whose source keeps its own separate reporting lens. */
    const val SEPARATE_CONTEXT_CHIP = "Contexto separado"

    const val ARCHIVE_ACTION_DESCRIPTION = "Archivar"
    const val UNARCHIVE_ACTION_DESCRIPTION = "Restaurar"

    const val CANCEL = "Cancelar"

    fun archiveDialogTitle(name: String) = "¿Archivar \"$name\"?"

    const val ARCHIVE_DIALOG_BODY =
        "Se moverá a Archivadas. Los movimientos existentes conservan esta " +
            "fuente, pero no estará disponible para nuevos ingresos."
    const val ARCHIVE_DIALOG_CONFIRM = "Archivar"
}
