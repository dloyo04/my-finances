package com.nomoney.android.shell

import android.content.Context
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Serializable
data class ShoppingItem(
    val id: String,
    val name: String,
    val quantity: String = "1",
    val unitPrice: String = "",
    val checked: Boolean = false,
) {
    fun parsedUnitPriceOrNull(): BigDecimal? {
        val clean = unitPrice.trim().replace(',', '.')
        if (clean.isEmpty()) return null
        return runCatching { BigDecimal.parseString(clean) }.getOrNull()
            ?.takeIf { it >= BigDecimal.ZERO }
    }

    val hasPrice: Boolean get() = parsedUnitPriceOrNull() != null

    fun lineTotal(): BigDecimal {
        val price = parsedUnitPriceOrNull() ?: return BigDecimal.ZERO
        val qty = runCatching { BigDecimal.parseString(quantity.replace(',', '.')) }.getOrNull()
            ?.takeIf { it > BigDecimal.ZERO } ?: BigDecimal.ONE
        return qty * price
    }
}

@Serializable
data class ShoppingList(
    val id: String,
    val name: String,
    val currencyCode: String = "USD",
    val items: List<ShoppingItem> = emptyList(),
    val completedDateIso: String? = null,
) {
    val isCompleted: Boolean get() = completedDateIso != null

    fun totalAmount(): BigDecimal = items.fold(BigDecimal.ZERO) { acc, item -> acc + item.lineTotal() }

    fun missingPriceCount(): Int = items.count { !it.hasPrice }

    fun checkedCount(): Int = items.count { it.checked }

    fun completedDateOrNull(): LocalDate? = completedDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
}

@OptIn(ExperimentalUuidApi::class)
class ShoppingListStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _lists = MutableStateFlow(load())
    val lists: StateFlow<List<ShoppingList>> = _lists.asStateFlow()

    fun createList(name: String, currencyCode: String = "USD"): ShoppingList {
        val trimmed = name.trim().ifEmpty { "Lista de compras" }
        val created = ShoppingList(
            id = Uuid.random().toString(),
            name = trimmed,
            currencyCode = currencyCode,
        )
        save(listOf(created) + _lists.value)
        return created
    }

    fun addItem(listId: String, name: String, quantity: String, unitPrice: String = "") {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val normalizedQty = quantity.trim().replace(',', '.').ifEmpty { "1" }
        val normalizedPrice = normalizeOptionalPrice(unitPrice)
        val newItem = ShoppingItem(
            id = Uuid.random().toString(),
            name = trimmed,
            quantity = normalizedQty,
            unitPrice = normalizedPrice,
        )
        updateList(listId) { list -> list.copy(items = list.items + newItem) }
    }

    fun updateItemPrice(listId: String, itemId: String, unitPrice: String) {
        val normalizedPrice = normalizeOptionalPrice(unitPrice)
        updateList(listId) { list ->
            list.copy(
                items = list.items.map { item ->
                    if (item.id == itemId) item.copy(unitPrice = normalizedPrice) else item
                },
            )
        }
    }

    fun toggleItem(listId: String, itemId: String) {
        updateList(listId) { list ->
            list.copy(items = list.items.map { if (it.id == itemId) it.copy(checked = !it.checked) else it })
        }
    }

    fun removeItem(listId: String, itemId: String) {
        updateList(listId) { list ->
            list.copy(items = list.items.filterNot { it.id == itemId })
        }
    }

    fun toggleCompleteList(listId: String) {
        val todayIso = Clock.System.todayIn(TimeZone.currentSystemDefault()).toString()
        updateList(listId) { list ->
            list.copy(completedDateIso = if (list.isCompleted) null else todayIso)
        }
    }

    fun deleteList(listId: String) {
        save(_lists.value.filterNot { it.id == listId })
    }

    private fun normalizeOptionalPrice(raw: String): String = raw.trim().replace(',', '.')

    private fun updateList(listId: String, transform: (ShoppingList) -> ShoppingList) {
        save(_lists.value.map { if (it.id == listId) transform(it) else it })
    }

    private fun load(): List<ShoppingList> {
        val raw = prefs.getString(KEY_LISTS, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<ShoppingList>>(raw) }.getOrDefault(emptyList())
    }

    private fun save(updated: List<ShoppingList>) {
        _lists.value = updated
        prefs.edit().putString(KEY_LISTS, json.encodeToString(updated)).apply()
    }

    companion object {
        private const val PREFS_NAME = "nomoney_shopping_lists"
        private const val KEY_LISTS = "lists_json"
    }
}
