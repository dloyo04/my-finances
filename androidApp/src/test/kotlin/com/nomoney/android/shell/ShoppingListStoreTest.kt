package com.nomoney.android.shell

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ShoppingListStoreTest {
    @Test fun `blank price remains missing while explicit zero remains priced after reload`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val store = ShoppingListStore(context)
        val list = store.createList("Mercado")
        store.addItem(list.id, "Arroz", "2", "")
        store.addItem(list.id, "Café", "1", "0")
        val items = ShoppingListStore(context).lists.value.first { it.id == list.id }.items
        assertEquals("", items[0].unitPrice)
        assertEquals("0", items[1].unitPrice)
    }

    @Test fun `editing a purchase price persists without changing other items`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val store = ShoppingListStore(context)
        val list = store.createList("Mercado")
        store.addItem(list.id, "Arroz", "2", "3")
        store.addItem(list.id, "Café", "1", "0")
        val before = store.lists.value.first { it.id == list.id }.items
        val edit = ShoppingListStore::class.java.methods.firstOrNull { it.name == "updateItemPrice" }
        kotlin.test.assertNotNull(edit, "A purchase price must be editable")
        edit.invoke(store, list.id, before[0].id, "4,50")
        val after = ShoppingListStore(context).lists.value.first { it.id == list.id }.items
        assertEquals("4.50", after[0].unitPrice)
        assertEquals(before[1], after[1])
        edit.invoke(store, list.id, before[0].id, "")
        assertEquals("", ShoppingListStore(context).lists.value.first { it.id == list.id }.items[0].unitPrice)
    }

    @Test fun `missing price count excludes explicit zero and changes when a price is edited`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val store = ShoppingListStore(context)
        val list = store.createList("Mercado")
        store.addItem(list.id, "Arroz", "2", "")
        store.addItem(list.id, "Café", "1", "0")
        fun current() = store.lists.value.first { it.id == list.id }
        val count = ShoppingList::class.java.methods.firstOrNull { it.name == "missingPriceCount" }
        kotlin.test.assertNotNull(count, "The total must expose the missing price count")
        assertEquals(1, count.invoke(current()))
        val edit = ShoppingListStore::class.java.methods.firstOrNull { it.name == "updateItemPrice" }
        kotlin.test.assertNotNull(edit, "A purchase price must be editable")
        edit.invoke(store, list.id, current().items[0].id, "5")
        assertEquals(0, count.invoke(current()))
    }

    @Test fun `legacy stored prices and checked state survive reload`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        context.getSharedPreferences("nomoney_shopping_lists", 0).edit().putString("lists_json", """[{"id":"old","name":"Old","items":[{"id":"a","name":"A","quantity":"2","unitPrice":"4.25","checked":true},{"id":"b","name":"B","quantity":"1","unitPrice":"0","checked":false}]}]""").commit()
        val store = ShoppingListStore(context)
        val before = store.lists.value.single()
        store.toggleItem("old", "b")
        val after = ShoppingListStore(context).lists.value.single()
        assertEquals(before.items[0], after.items[0])
        assertEquals("0", after.items[1].unitPrice)
        assertEquals(true, after.items[1].checked)
    }
}
