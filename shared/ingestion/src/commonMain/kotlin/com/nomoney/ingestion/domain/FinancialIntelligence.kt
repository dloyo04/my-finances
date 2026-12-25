package com.nomoney.ingestion.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate

enum class MovementKind { EXPENSE, INCOME, TRANSFER }
enum class DraftIssue { AMOUNT, CURRENCY, DATE, ACCOUNT, CATEGORY, TRANSFER }
enum class InputSource { VOICE, STATEMENT, RECEIPT, MANUAL }
enum class ModelTier { BASIC, LIGHT, ADVANCED }
enum class LocalModelId { QWEN_3_5_0_8B, GEMMA_4_E2B }

/** Models receive only the current task and profile-scoped candidate IDs, never a write port. */
data class AccountOption(val id: String, val label: String, val currency: String)
data class CategoryOption(val id: String, val label: String, val kinds: Set<MovementKind>)
data class DraftContext(
    val profileId: String,
    val accounts: List<AccountOption>,
    val categories: List<CategoryOption>,
) {
    init { require(profileId.isNotBlank()) }
}

/** An untrusted proposal. No field implies authorization to write to the ledger. */
data class DraftCandidate(
    val kind: MovementKind,
    val amount: String?,
    val currency: String?,
    val date: LocalDate?,
    val description: String,
    val accountId: String? = null,
    val categoryId: String? = null,
)

data class ValidatedDraft(
    val kind: MovementKind,
    val money: Money?,
    val date: LocalDate?,
    val description: String,
    val accountId: String?,
    val categoryId: String?,
    val issues: Set<DraftIssue>,
)

/** Runtime adapters are optional; they can be disabled or unloaded without losing normal entry. */
interface LocalFinancialModel {
    val id: LocalModelId
    suspend fun extract(input: ExtractionInput, context: DraftContext): DraftCandidate?
    suspend fun suggestCategories(description: String, kind: MovementKind, context: DraftContext): List<String> = emptyList()
    suspend fun release()
}

data class ExtractionInput(
    val source: InputSource,
    val text: String,
    val capturedOn: LocalDate,
)

/** A conservative model-selection hint, not a compatibility guarantee. */
object ModelPolicy {
    fun recommended(totalRamMb: Long, freeDiskMb: Long, arm64: Boolean): ModelTier = when {
        !arm64 -> ModelTier.BASIC
        totalRamMb >= 7500 && freeDiskMb >= 3500 -> ModelTier.ADVANCED
        totalRamMb >= 5500 && freeDiskMb >= 1200 -> ModelTier.LIGHT
        else -> ModelTier.BASIC
    }
}

object DraftValidator {
    private val decimal = Regex("""[0-9]{1,18}(?:\.[0-9]{1,8})?""")
    private val currency = Regex("""[A-Z]{3,5}""")

    fun positiveAmount(raw: String?): BigDecimal? = raw?.takeIf { decimal.matches(it) }
        ?.let { runCatching { BigDecimal.parseString(it) }.getOrNull() }
        ?.takeIf { it > BigDecimal.ZERO }

    fun validate(candidate: DraftCandidate, context: DraftContext): ValidatedDraft {
        val issues = mutableSetOf<DraftIssue>()
        val amount = positiveAmount(candidate.amount)
        if (amount == null) issues += DraftIssue.AMOUNT
        val code = candidate.currency?.takeIf { candidateCode ->
            currency.matches(candidateCode) && context.accounts.any { it.currency == candidateCode }
        }
        if (code == null) issues += DraftIssue.CURRENCY
        val accountId = context.accounts.singleOrNull { it.id == candidate.accountId && it.currency == code }?.id
        if (accountId == null) issues += DraftIssue.ACCOUNT
        val categoryId = context.categories.singleOrNull { it.id == candidate.categoryId && candidate.kind in it.kinds }?.id
        if (candidate.kind == MovementKind.TRANSFER) issues += DraftIssue.TRANSFER
        else if (categoryId == null) issues += DraftIssue.CATEGORY
        if (candidate.date == null) issues += DraftIssue.DATE
        return ValidatedDraft(
            kind = candidate.kind,
            money = if (amount != null && code != null) Money(amount, CurrencyCode(code)) else null,
            date = candidate.date,
            description = candidate.description.trim().take(500),
            accountId = accountId,
            categoryId = if (candidate.kind == MovementKind.TRANSFER) null else categoryId,
            issues = issues,
        )
    }
}

/** Routes a text capture through an optional local model or the offline baseline.
 * Model output remains a review proposal; validation is intentionally independent of the runtime.
 */
class FinancialInterpreter(private val model: LocalFinancialModel? = null) {
    suspend fun interpret(input: ExtractionInput, context: DraftContext): ValidatedDraft? {
        val baseline = if (input.source == InputSource.VOICE) OfflineSpeechInterpreter.interpret(input.text, input.capturedOn, context) else null
        val proposed = try { model?.extract(input, context) } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled } catch (_: Exception) { null }
        // The model may add context to an unambiguous amount, but cannot overwrite that evidence.
        val candidate = when {
            baseline == null -> proposed
            proposed == null -> baseline
            proposed.kind != baseline.kind || proposed.currency != baseline.currency ||
                DraftValidator.positiveAmount(proposed.amount)?.compareTo(requireNotNull(DraftValidator.positiveAmount(baseline.amount))) != 0 ||
                (proposed.date != null && proposed.date != baseline.date) -> baseline
            else -> proposed.copy(date = baseline.date, accountId = baseline.accountId ?: proposed.accountId)
        }
        return candidate?.let { DraftValidator.validate(it, context) }
    }
}

private val whitespace = Regex("""\s+""")
private fun normalized(text: String): String = text.lowercase().trim()
    .replace('á', 'a').replace('é', 'e').replace('í', 'i').replace('ó', 'o').replace('ú', 'u')
    .replace(whitespace, " ")

data class ConfirmedCategory(val profileId: String, val kind: MovementKind, val merchant: String, val categoryId: String)

class CategoryHistoryIndex internal constructor(
    private val ranked: Map<Pair<MovementKind, String>, List<String>>,
) {
    fun suggest(query: String, kind: MovementKind): List<String> =
        if (kind == MovementKind.TRANSFER || query.isBlank()) emptyList()
        else ranked[kind to normalized(query)].orEmpty()
}

object HistoryCategorySuggester {
    fun index(context: DraftContext, history: List<ConfirmedCategory>): CategoryHistoryIndex {
        val allowed = context.categories.associate { it.id to it.kinds }
        val counts = mutableMapOf<Pair<MovementKind, String>, MutableMap<String, Int>>()
        for (item in history) {
            if (item.profileId != context.profileId || item.kind !in allowed[item.categoryId].orEmpty()) continue
            val group = counts.getOrPut(item.kind to normalized(item.merchant)) { mutableMapOf() }
            group[item.categoryId] = (group[item.categoryId] ?: 0) + 1
        }
        return CategoryHistoryIndex(counts.mapValues { (_, group) ->
            group.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .take(3).map { it.key }
        })
    }

    fun suggest(query: String, kind: MovementKind, context: DraftContext, history: List<ConfirmedCategory>): List<String> =
        index(context, history).suggest(query, kind)
}

object OfflineSpeechInterpreter {
    private val expense = Regex("""\b(gaste|pague|compre|cost[o])\b""")
    private val income = Regex("""\b(recibi|cobre|me pagaron|ingrese)\b""")
    private val uncertain = Regex("""\b(no|quizas|tal vez|creo|devolucion|reembolso|transferi|transfiero|pase|mov[i]|ayer|anteayer|manana|lunes|martes|miercoles|jueves|viernes|sabado|domingo|enero|febrero|marzo|abril|mayo|junio|julio|agosto|septiembre|octubre|noviembre|diciembre)\b""")
    private val numbers = Regex("""(?<![\w.,-])\d+(?:[.,]\d+)?(?![\w.,])""")
    private val currencies = listOf(
        "USD" to Regex("""\b(usd|dolares|dolar)\b|\$"""),
        "VES" to Regex("""\b(ves|bs|bolivar|bolivares)\b"""),
        "EUR" to Regex("""\b(eur|euro|euros)\b|€"""),
        "USDT" to Regex("""\b(usdt|tether)\b"""),
    )

    fun interpret(text: String, capturedOn: LocalDate, context: DraftContext): DraftCandidate? {
        val clean = normalized(text)
        if (clean.length > 500 || uncertain.containsMatchIn(clean) || Regex("""[-−+]\s*\d""").containsMatchIn(clean)) return null
        val kind = when {
            expense.containsMatchIn(clean) && !income.containsMatchIn(clean) -> MovementKind.EXPENSE
            income.containsMatchIn(clean) && !expense.containsMatchIn(clean) -> MovementKind.INCOME
            else -> return null
        }
        val amount = numbers.findAll(clean).singleOrNull()?.value?.replace(',', '.') ?: return null
        if (amount.substringAfter('.', "").length > 2) return null
        if (DraftValidator.positiveAmount(amount) == null) return null
        val code = currencies.filter { it.second.containsMatchIn(clean) }.singleOrNull()?.first ?: return null
        val explicitAccount = context.accounts.filter {
            it.currency == code && Regex("""\b${Regex.escape(normalized(it.label))}\b""").containsMatchIn(clean)
        }.singleOrNull()?.id
        return DraftCandidate(kind, amount, code, capturedOn, text.trim(), explicitAccount)
    }
}
