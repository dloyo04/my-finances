package com.nomoney.android.ingestion

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.ui.button.TextButton
import com.nomoney.ui.button.FilledButton
import com.nomoney.ui.feedback.LocalPrivacyHidden
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

@Composable
fun StatementImportPanel(profileId: String?, store: BankNotificationDraftStore) {
    val context = LocalContext.current
    val accountRepository: AccountRepository = koinInject()
    val ledger: LedgerEntryRepository = koinInject()
    val profileConfig: ActiveProfileConfig = koinInject()
    val accounts by accountRepository.getActive().collectAsStateWithLifecycle(initialValue = emptyList())
    val scoped = accounts.filter { profileId != null && it.profileId == profileId }
    val scope = rememberCoroutineScope()
    var accountId by remember(profileId) { mutableStateOf<String?>(null) }
    var loaded by remember(profileId) { mutableStateOf<LoadedStatement?>(null) }
    var result by remember(profileId) { mutableStateOf<String?>(null) }
    var busy by remember(profileId) { mutableStateOf(false) }
    val hidden = LocalPrivacyHidden.current
    val spacing = NoMoneyTheme.spacing
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val motion = NoMoneyTheme.motion
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        loaded = null
        result = null
        scope.launch {
            try {
                loaded = withContext(Dispatchers.IO) { StatementImport.read(context, uri) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                result = error.message ?: "No se pudo leer el estado de cuenta"
            } finally {
                busy = false
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        BasicText("IMPORTAR ESTADO DE CUENTA", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        BasicText("CSV · Sin conexión · Revisa cada movimiento antes de guardar.", style = typography.body)
        if (profileId == null) {
            BasicText("Selecciona un perfil para importar.", style = typography.body)
        } else {
            TextButton("Elegir CSV", onClick = { pick.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/csv")) }, enabled = !busy)
            BasicText("Formato: date,description,amount,currency,reference (opcional). Fecha AAAA-MM-DD; gastos negativos, ingresos positivos.", style = typography.caption)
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
                    BasicText("Cuenta del estado", style = typography.label)
                    scoped.filter { account -> statement.preview.rows.all { it.currency == account.currency.value } }.forEach { account ->
                        TextButton(label = (if (accountId == account.id) "✓ " else "") + account.name + " · " + account.currency.value,
                            onClick = { accountId = account.id }, enabled = !busy)
                    }
                    val chosen = scoped.firstOrNull { it.id == accountId }
                    FilledButton(
                        label = "Añadir borradores",
                        enabled = !busy && chosen != null && statement.preview.errors.isEmpty() && statement.preview.rows.isNotEmpty() &&
                            statement.preview.rows.all { it.currency == chosen.currency.value },
                        onClick = {
                            val account = chosen ?: return@FilledButton
                            busy = true
                            scope.launch {
                                try {
                                    val candidates = withContext(Dispatchers.IO) {
                                        StatementImport.drafts(statement, account).filter { ledger.getById("ingestion-${it.id}") == null }
                                    }
                                    require(profileConfig.activeProfileId == profileId) { "Cambió el perfil activo" }
                                    require(store.addStatementDrafts(candidates)) { "Ya hay demasiados borradores. Revisa los pendientes." }
                                    result = "Borradores preparados. No se guardó ningún movimiento."
                                    loaded = null
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (error: Exception) {
                                    result = error.message ?: "No se pudo preparar el archivo"
                                } finally { busy = false }
                            }
                        },
                    )
                    TextButton("Cancelar importación", onClick = { loaded = null; result = null }, enabled = !busy)
                }
            }
        }
        if (busy) BasicText("Procesando…", style = typography.body)
        result?.let { BasicText(it, style = typography.body) }
    }
}
