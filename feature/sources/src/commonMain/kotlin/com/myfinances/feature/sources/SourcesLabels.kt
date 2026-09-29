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

    const val EMPTY_NONE_TITLE = "Todavía no tienes fuentes de ingreso"
    const val EMPTY_NONE_BODY =
        "Al crear tu cuenta armamos una fuente por defecto para que empieces a " +
            "registrar tus ingresos."

    const val EMPTY_ARCHIVED_TITLE = "No hay fuentes archivadas"
    const val EMPTY_ARCHIVED_BODY = "Las fuentes que archives van a aparecer acá."

    /** The pill shown on a row whose source keeps its own separate reporting lens. */
    const val SEPARATE_CONTEXT_CHIP = "Contexto separado"

    const val ARCHIVE_ACTION_DESCRIPTION = "Archivar"
    const val UNARCHIVE_ACTION_DESCRIPTION = "Restaurar"

    const val CANCEL = "Cancelar"

    fun archiveDialogTitle(name: String) = "¿Archivar \"$name\"?"

    /**
     * Says what survives before it says what stops, same reasoning
     * `CategoriesLabels.ARCHIVE_DIALOG_BODY` documents.
     */
    const val ARCHIVE_DIALOG_BODY =
        "Se moverá a Archivadas. Las transacciones existentes conservan esta " +
            "fuente, pero no vas a poder elegirla para ingresos nuevos."
    const val ARCHIVE_DIALOG_CONFIRM = "Archivar"
}
