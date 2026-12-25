package com.nomoney.android.ingestion

import android.content.Context
import android.net.Uri
import com.nomoney.android.notifications.PendingBankDraft
import com.nomoney.ingestion.domain.StatementCsv
import com.nomoney.ingestion.domain.StatementPreview
import com.nomoney.ledger.domain.Account
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import kotlin.time.Clock

data class LoadedStatement(
    val preview: StatementPreview,
    val fingerprint: String,
    val documentAccountId: String? = null,
    val documentProfileId: String? = null,
)

object StatementImport {
    private const val MAX_BYTES = 1_000_000

    fun read(context: Context, uri: Uri): LoadedStatement {
        val bytes = requireNotNull(context.contentResolver.openInputStream(uri)) { "No se pudo abrir el archivo" }.use { input ->
            val output = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            while (true) {
                val count = input.read(buf)
                if (count < 0) break
                require(output.size() + count <= MAX_BYTES) { "El archivo supera 1 MB" }
                output.write(buf, 0, count)
            }
            output.toByteArray()
        }
        val text = bytes.decodeToString(throwOnInvalidSequence = true)
        return LoadedStatement(StatementCsv.parse(text), hash(bytes))
    }

    fun drafts(statement: LoadedStatement, account: Account): List<PendingBankDraft> {
        require(account.archivedAt == null)
        require(statement.documentAccountId == null ||
            (statement.documentAccountId == account.id && statement.documentProfileId == account.profileId)) {
            "El documento pertenece a la cuenta y perfil seleccionados al leerlo"
        }
        require(statement.preview.errors.isEmpty()) { "Corrige primero las filas inválidas" }
        require(statement.preview.rows.all { it.currency == account.currency.value }) { "La moneda del archivo debe coincidir con la cuenta" }
        val references = statement.preview.rows.mapNotNull { it.reference }
        require(references.distinct().size == references.size) { "Hay referencias repetidas; revisa el estado de cuenta" }
        val now = Clock.System.now().toEpochMilliseconds()
        return statement.preview.rows.map { row ->
            // A reference is scoped to its account. Without one, only an exact-file reimport is idempotent.
            val identity = if (row.reference != null) "ref:${row.reference}" else "file:${statement.fingerprint}:${row.rowNumber}"
            val id = hash(listOf("statement", account.profileId, account.id, identity).joinToString("\u0000").encodeToByteArray())
            PendingBankDraft(
                id = id, bankName = account.name, mode = row.kind.name, amount = row.amount,
                currency = row.currency, note = row.description, receivedAtEpochMs = now,
                profileId = account.profileId, reviewDate = row.date.toString(), reviewAccountId = account.id,
                source = "STATEMENT",
            )
        }
    }

    internal fun hash(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
}
