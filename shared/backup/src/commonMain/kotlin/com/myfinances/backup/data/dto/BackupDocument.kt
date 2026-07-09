package com.myfinances.backup.data.dto

import kotlinx.serialization.Serializable

/**
 * The single, self-describing, atomic backup bundle — one manifest plus one payload
 * section per in-scope module. There is deliberately no way to produce or consume a
 * per-module file separately from this document.
 */
@Serializable
data class BackupDocument(
    val manifest: BackupManifest,
    val ledger: LedgerPayload,
    val categorization: CategorizationPayload,
    val sources: SourcesPayload,
    val recurring: RecurringPayload,
    val budgets: BudgetsPayload,
    val goals: GoalsPayload,
)
