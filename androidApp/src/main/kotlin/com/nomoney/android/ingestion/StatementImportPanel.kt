package com.nomoney.android.ingestion

import com.nomoney.ui.loading.MatrixLoading
import com.nomoney.ui.loading.MatrixScanner
import com.nomoney.ui.chip.PixelSelectionRow
import com.nomoney.ui.chip.PixelSelectionList
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomoney.android.notifications.BankNotificationDraftStore
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.ui.button.TextButton
import com.nomoney.ui.button.PrimaryCtaButton
import com.nomoney.ui.feedback.LocalPrivacyHidden
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

private enum class ImportWork { Csv, Document, Drafts }

@Composable
fun StatementImportPanel(profileId: String?, store: BankNotificationDraftStore) {
    val context = LocalContext.current
    val accountRepository: AccountRepository = koinInject()
    val ledger: LedgerEntryRepository = koinInject()
    val profileConfig: ActiveProfileConfig = koinInject()
    val accounts by accountRepository.getActive().collectAsStateWithLifecycle(initialValue = emptyList())
    val scoped = accounts.filter { profileId != null && it.profileId == profileId }
    val scope = rememberCoroutineScope()
    val reader = remember { DocumentStatementReader(Dispatchers.IO) }
    var documentAccount by remember(profileId) { mutableStateOf<Account?>(null) }
    var accountId by remember(profileId) { mutableStateOf<String?>(null) }
    var loaded by remember(profileId) { mutableStateOf<LoadedStatement?>(null) }
    var result by remember(profileId) { mutableStateOf<String?>(null) }
    var work by remember(profileId) { mutableStateOf<ImportWork?>(null) }
    val busy = work != null
    val hidden = LocalPrivacyHidden.current
    val spacing = NoMoneyTheme.spacing
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val motion = NoMoneyTheme.motion
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        work = ImportWork.Csv
        loaded = null
        accountId = null
        result = null
        scope.launch {
            try {
                loaded = withContext(Dispatchers.IO) { StatementImport.read(context, uri) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                result = error.message ?: "No se pudo leer el estado de cuenta"
            } finally {
                work = null
            }
        }
    }
    val pickDocument = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val selected = documentAccount
        documentAccount = null
        if (uri == null || selected == null || selected.profileId != profileConfig.activeProfileId) {
            return@rememberLauncherForActivityResult
        }
        work = ImportWork.Document
        loaded = null
        result = null
        scope.launch {
            try {
                val statement = reader.read(context.applicationContext, uri, selected)
                require(profileConfig.activeProfileId == selected.profileId) { "Cambió el perfil activo" }
                loaded = statement
                accountId = selected.id
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: IllegalArgumentException) {
                result = error.message ?: "No se pudo leer el documento"
            } catch (_: Exception) {
                result = "No se pudo reconocer el estado de cuenta. Prueba una captura nítida o CSV."
            } finally { work = null }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        BasicText("IMPORTAR ESTADO DE CUENTA", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        BasicText("CSV, PDF o captura · Reconocimiento local · Revisa cada movimiento antes de guardar.", style = typography.body)
        when (work) {
            ImportWork.Document -> MatrixScanner("LEYENDO DOCUMENTO")
            ImportWork.Csv -> MatrixLoading(label = "LEYENDO CSV", modifier = androidx.compose.ui.Modifier.fillMaxWidth())
            ImportWork.Drafts -> MatrixLoading(label = "PREPARANDO BORRADORES", modifier = androidx.compose.ui.Modifier.fillMaxWidth())
            null -> Unit
        }

        if (profileId == null) {
            BasicText("Selecciona un perfil para importar.", style = typography.body)
        } else {
            TextButton("Elegir CSV", onClick = { pick.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/csv")) }, enabled = !busy)
            BasicText("Formato: date,description,amount,currency,reference (opcional). Fecha AAAA-MM-DD; gastos negativos, ingresos positivos.", style = typography.caption)
            if (loaded == null) {
                BasicText("PDF / captura: confirma la cuenta y la moneda del documento. Fechas DD/MM/AAAA o AAAA-MM-DD.", style = typography.caption)
                if (scoped.isNotEmpty()) PixelSelectionList {
                    scoped.forEach { account ->
                        PixelSelectionRow(title = account.name, trailingMeta = account.currency.value,
                            selected = accountId == account.id, onClick = { accountId = account.id }, enabled = !busy)
                    }
                }
                val documentSource = scoped.firstOrNull { it.id == accountId }
                TextButton("Elegir PDF o captura", onClick = {
                    documentAccount = documentSource
                    pickDocument.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "image/webp"))
                }, enabled = !busy && documentSource != null)
            }
        }
        AnimatedVisibility(loaded != null, enter = fadeIn(tween(motion.standard)), exit = fadeOut(tween(motion.quick))) {
            loaded?.let { statement ->
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    BasicText("${statement.preview.rows.size} movimientos · ${statement.preview.errors.size} errores", style = typography.title)
                    statement.preview.errors.take(5).forEach { error ->
                        BasicText("Fila ${error.rowNumber}: ${error.message}", style = typography.body)
                    }
                    statement.preview.rows.take(5).forEach { row ->
                        BasicText(if (hidden) "${row.date} · •••" else "${row.date} · ${row.description} · ${if (row.kind.name == "EXPENSE") "−" else "+"}${row.amount} ${row.currency}", style = typography.body)
                    }
                    if (statement.documentAccountId != null) {
                        BasicText("Reconocimiento visual. Los errores de lectura pueden alterar fechas e importes: compara todos los borradores con el documento. Si hay filas ambiguas, usa un recorte más claro o CSV.", style = typography.caption)
                    }
                    BasicText("Cuenta del estado", style = typography.label)
                    val eligibleAccounts = scoped.filter { account ->
                        (statement.documentAccountId == null || statement.documentAccountId == account.id) &&
                            statement.preview.rows.all { it.currency == account.currency.value }
                    }
                    if (eligibleAccounts.isNotEmpty()) PixelSelectionList {
                        eligibleAccounts.forEach { account ->
                            PixelSelectionRow(title = account.name, trailingMeta = account.currency.value,
                                selected = accountId == account.id, onClick = { accountId = account.id }, enabled = !busy)
                        }
                    }
                    val chosen = scoped.firstOrNull { it.id == accountId &&
                        (statement.documentAccountId == null || statement.documentAccountId == it.id) }
                    PrimaryCtaButton(
                        label = "Añadir borradores",
                        enabled = !busy && chosen != null && statement.preview.errors.isEmpty() && statement.preview.rows.isNotEmpty() &&
                            statement.preview.rows.all { it.currency == chosen.currency.value },
                        onClick = {
                            val account = chosen ?: return@PrimaryCtaButton
                            work = ImportWork.Drafts
                            scope.launch {
                                try {
                                    val candidates = withContext(Dispatchers.IO) {
                                        StatementImport.drafts(statement, account).filter { ledger.getById("ingestion-${it.id}") == null }
                                    }
                                    withContext(Dispatchers.IO) {
                                        require(profileConfig.activeProfileId == profileId) { "Cambió el perfil activo" }
                                        require(store.addStatementDrafts(candidates)) {
                                            "No se pudieron proteger o guardar los borradores. Revisa el espacio y los pendientes."
                                        }
                                    }
                                    result = "Borradores preparados. No se guardó ningún movimiento."
                                    loaded = null
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (error: Exception) {
                                    result = error.message ?: "No se pudo preparar el archivo"
                                } finally { work = null }
                            }
                        },
                    )
                    TextButton("Cancelar importación", onClick = { loaded = null; result = null }, enabled = !busy)
                }
            }
        }
        result?.let { BasicText(it, style = typography.body) }
    }
}
