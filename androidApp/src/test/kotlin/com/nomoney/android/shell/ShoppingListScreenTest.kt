package com.nomoney.android.shell

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.nomoney.designsystem.NoMoneyTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w412dp-h915dp")
class ShoppingListScreenTest {
    @get:Rule val compose = createComposeRule()

    @Before
    fun clearPrefs() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        context.getSharedPreferences("nomoney_shopping_lists", 0).edit().clear().commit()
    }

    @Test
    fun `shopping list shows missing price count and updates subtotal when price is set in market`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val store = ShoppingListStore(context)
        val list = store.createList("Mercado semanal", "USD")
        store.addItem(list.id, "Arroz", "2", "")
        store.addItem(list.id, "Café", "1", "3.50")

        compose.setContent {
            NoMoneyTheme {
                ShoppingListScreen(store = store, onBack = {})
            }
        }

        compose.onNodeWithText("Mercado semanal").performScrollTo().performClick()
        compose.onAllNodesWithText("$ 3.50").onFirst().assertIsDisplayed()
        compose.onNodeWithText("FALTA 1 PRECIO", substring = true).assertIsDisplayed()

        compose.onNodeWithContentDescription("Precio de Arroz").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Campo precio en mercado").assertIsDisplayed()
        compose.onNode(
            hasSetTextAction() and hasAnyAncestor(hasContentDescription("Campo precio en mercado")),
            useUnmergedTree = true,
        ).assertIsDisplayed().performTextReplacement("2,25")
        compose.onNodeWithText("Guardar precio").performClick()

        compose.onNodeWithText("$ 8.00").assertIsDisplayed()
        compose.onNodeWithText("FALTA 1 PRECIO", substring = true).assertDoesNotExist()
    }
}
