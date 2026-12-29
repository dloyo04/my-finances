package com.nomoney.android.intelligence

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import com.nomoney.ingestion.domain.AccountOption
import com.nomoney.ingestion.domain.CategoryOption
import com.nomoney.ingestion.domain.DraftCandidate
import com.nomoney.ingestion.domain.DraftContext
import com.nomoney.ingestion.domain.DraftValidator
import com.nomoney.ingestion.domain.InputSource
import com.nomoney.ingestion.domain.ExtractionInput
import com.nomoney.ingestion.domain.JsonFinancialModel
import com.nomoney.ingestion.domain.LocalFinancialModel
import com.nomoney.ingestion.domain.LocalModelId
import com.nomoney.ingestion.domain.MovementKind
import java.io.File
import java.io.InputStream
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

internal data class LocalIntelligenceState(
    val active: ModelArtifact? = null,
    val installed: Set<ModelArtifact> = emptySet(),
    val supported: Set<ModelArtifact> = emptySet(),
    val installable: Set<ModelArtifact> = emptySet(),
    val busy: Boolean = false,
    val installing: ModelArtifact? = null,
    val progress: Int = 0,
    val problem: String? = null,
)

/** Android adapter owns opt-in installation, selection and dispatch to a local-only model.
 * All model and file operations are serialized so an active file cannot be replaced during inference.
 */
internal class LocalIntelligenceManager(
    context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : LocalFinancialModel {
    private val app = context.applicationContext
    private val directory = File(app.noBackupFilesDir, "local-intelligence")
    private val cache = File(app.cacheDir, "local-intelligence")
    private val preferences = app.getSharedPreferences("local-intelligence", Context.MODE_PRIVATE)
    private val lock = Mutex()
    private val mutableState = MutableStateFlow(LocalIntelligenceState())
    val state: StateFlow<LocalIntelligenceState> = mutableState.asStateFlow()

    override val id: LocalModelId get() = state.value.active?.id ?: LocalModelId.QWEN_3_5_0_8B

    init {
        // A process killed during a download might leave a partial file, never a selectable one.
        directory.mkdirs()
        directory.listFiles()?.filter { it.name.endsWith(".partial") }?.forEach { it.delete() }
        refreshState()
    }

    private fun memoryInfo() = ActivityManager.MemoryInfo().also {
        app.getSystemService(ActivityManager::class.java)?.getMemoryInfo(it)
    }

    private fun support() = if ("arm64-v8a" in Build.SUPPORTED_ABIS) {
        val mb = memoryInfo().totalMem / (1024 * 1024)
        ModelArtifact.entries.filter { mb >= it.minimumRamMb }.toSet()
    } else emptySet()

    private fun ready(artifact: ModelArtifact) = modelFile(artifact).let { it.isFile && it.length() == artifact.sizeBytes }

    private fun modelFile(artifact: ModelArtifact) = File(directory, artifact.fileName)

    private fun canInstall(artifact: ModelArtifact): Boolean =
        artifact in support() && directory.usableSpace >= artifact.sizeBytes + 512L * 1024 * 1024

    private fun refreshState(problem: String? = null) {
        val supported = support()
        val installed = ModelArtifact.entries.filter(::ready).toSet()
        val selected = ModelArtifact.entries.firstOrNull { it.name == preferences.getString("active", null) }
        mutableState.value = LocalIntelligenceState(
            active = selected?.takeIf { it in supported && it in installed },
            installed = installed,
            supported = supported,
            installable = supported.filter(::canInstall).toSet(),
            problem = problem,
        )
    }

    suspend fun refresh() = withContext(dispatcher) { lock.withLock { refreshState() } }

    suspend fun select(artifact: ModelArtifact?) = withContext(dispatcher) {
        lock.withLock {
            if (artifact != null && (artifact !in support() || !ready(artifact))) {
                refreshState("Instala un modelo compatible y verificado antes de activarlo.")
                return@withLock
            }
            val editor = preferences.edit()
            if (artifact == null) editor.remove("active") else editor.putString("active", artifact.name)
            if (editor.commit()) refreshState() else refreshState("No se pudo guardar la selección.")
        }
    }

    suspend fun remove(artifact: ModelArtifact) = withContext(dispatcher) {
        lock.withLock {
            if (preferences.getString("active", null) == artifact.name &&
                !preferences.edit().remove("active").commit()) {
                refreshState("No se pudo desactivar el modelo.")
                return@withLock
            }
            val file = modelFile(artifact)
            val deleted = !file.exists() || file.delete()
            File(cache, artifact.name).deleteRecursively()
            refreshState(if (deleted) null else "No se pudo eliminar el modelo.")
        }
    }

    suspend fun importFile(artifact: ModelArtifact, uri: Uri) = install(artifact) { transfer ->
        require(uri.scheme == "content")
        val input = app.contentResolver.openInputStream(uri) ?: error("No readable file")
        input.use { transfer(it) }
    }

    suspend fun download(artifact: ModelArtifact) = install(artifact) { transfer ->
        // No financial data, authentication token or model prompt is ever sent.
        val connection = URL(artifact.downloadUrl).openConnection() as HttpsURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = true
        try {
            check(connection.responseCode == 200)
            connection.inputStream.use { transfer(it) }
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun install(
        artifact: ModelArtifact,
        read: suspend (suspend (InputStream) -> Unit) -> Unit,
    ) = withContext(dispatcher) {
        lock.withLock {
            if (ready(artifact)) {
                refreshState()
                return@withLock
            }
            if (!canInstall(artifact)) {
                refreshState("Este equipo no tiene memoria o almacenamiento libre suficiente.")
                return@withLock
            }
            mutableState.value = state.value.copy(busy = true, installing = artifact, progress = 0, problem = null)
            var problem: String? = null
            try {
                read { source ->
                    VerifiedModelFile.copy(source, modelFile(artifact), artifact.sizeBytes, artifact.sha256) { bytes ->
                        val percent = (bytes * 100L / artifact.sizeBytes).toInt()
                        if (percent != state.value.progress) mutableState.value = state.value.copy(progress = percent)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: ModelVerificationException) {
                problem = "El archivo no coincide con la versión verificada. No se instaló."
            } catch (_: Exception) {
                problem = "No se pudo instalar el modelo. Comprueba el archivo, la conexión y el espacio libre."
            } finally {
                refreshState(problem)
            }
        }
    }

    private suspend fun <T> runModel(
        fallback: T,
        maxNumTokens: Int = 2048,
        timeoutMs: Long = 20_000L,
        block: suspend (JsonFinancialModel) -> T,
    ): T =
        withContext(dispatcher) {
            // Voice must not wait behind a multi-gigabyte install or a concurrent category request.
            if (!lock.tryLock()) return@withContext fallback
            try {
                val artifact = state.value.active ?: return@withContext fallback
                val mem = memoryInfo()
                val availMb = mem.availMem / (1024 * 1024)
                if (!ready(artifact) || artifact !in support() || mem.lowMemory || availMb < 1024L) {
                    return@withContext fallback
                }
                val runtime = LiteRtStructuredTextRuntime(
                    model = modelFile(artifact),
                    cache = File(cache, artifact.name),
                    maxNumTokens = maxNumTokens,
                    timeoutMs = timeoutMs,
                )
                val model = JsonFinancialModel(artifact.id, runtime)
                try {
                    // Keep native Engine initialize/close lifecycle atomic against coroutine cancellation.
                    withContext(NonCancellable) {
                        block(model)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: OutOfMemoryError) {
                    mutableState.value = state.value.copy(problem = "Memoria insuficiente para el modelo local; seguimos sin IA.")
                    fallback
                } catch (_: LinkageError) {
                    // Native libraries may be unsupported by a particular OS or device.
                    mutableState.value = state.value.copy(problem = "Motor local no compatible con este equipo.")
                    fallback
                } catch (_: Exception) {
                    mutableState.value = state.value.copy(problem = "El modelo no pudo responder; seguimos sin IA local.")
                    fallback
                }
            } finally {
                lock.unlock()
            }
        }

    /** Exercises the actual model, not the offline fallback, with synthetic data and no ledger port. */
    suspend fun probe(): String {
        val started = SystemClock.elapsedRealtime()
        val candidate = runModel<DraftCandidate?>(null) { model ->
            model.extract(
                ExtractionInput(InputSource.VOICE, "Gasté 12 dólares en café desde Efectivo", LocalDate(2026, 1, 1)),
                DraftContext(
                    profileId = "demo",
                    accounts = listOf(AccountOption("demo-cash", "Efectivo", "USD")),
                    categories = listOf(CategoryOption("demo-food", "Comida", setOf(MovementKind.EXPENSE))),
                ),
            )
        }
        val elapsed = SystemClock.elapsedRealtime() - started
        val ram = memoryInfo().totalMem / (1024 * 1024)
        val correct = candidate?.kind == MovementKind.EXPENSE &&
            candidate.currency == "USD" &&
            DraftValidator.positiveAmount(candidate.amount)?.compareTo(
                DraftValidator.positiveAmount("12")!!,
            ) == 0
        return buildString {
            append(if (correct) "Prueba correcta: gasto de 12 USD." else "Prueba no concluyente: el modelo no devolvió los datos esperados.")
            append(" Tiempo: ${elapsed} ms · RAM: ${ram} MiB · CPU.")
        }
    }

    override suspend fun extract(input: ExtractionInput, context: DraftContext): DraftCandidate? =
        runModel<DraftCandidate?>(null, maxNumTokens = 2048, timeoutMs = 25_000L) { it.extract(input, context) }

    override suspend fun suggestCategories(description: String, kind: MovementKind, context: DraftContext): List<String> =
        runModel(emptyList<String>(), maxNumTokens = 1024, timeoutMs = 12_000L) {
            it.suggestCategories(description, kind, context)
        }

    /** Generates a short grounded natural-language reply using the active local model, or null if unavailable. */
    suspend fun generateGroundedReply(systemPrompt: String, userPrompt: String): String? =
        withContext(dispatcher) {
            val active = state.value.active ?: return@withContext null
            val file = modelFile(active)
            if (!ready(active)) return@withContext null
            val memInfo = memoryInfo()
            if (memInfo.lowMemory || memInfo.availMem < 1024L * 1024L * 1024L) return@withContext null
            if (!lock.tryLock()) return@withContext null
            try {
                withContext(NonCancellable) {
                    val runtime = LiteRtStructuredTextRuntime(
                        model = file,
                        cache = cache,
                        maxNumTokens = 1536,
                        timeoutMs = 20_000L,
                    )
                    val schema = """{"type":"object","properties":{"reply":{"type":"string"}},"required":["reply"]}"""
                    val raw = runtime.generateJson("$systemPrompt\n\nPregunta del usuario: $userPrompt", schema)
                    org.json.JSONObject(raw).optString("reply", "").trim().ifBlank { null }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            } finally {
                lock.unlock()
            }
        }

    override suspend fun release() = Unit
}
