package com.nomoney.android.shell

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.nomoney.android.notifications.BankDraftNotifier
import com.nomoney.android.notifications.BankNotificationDraftStore
import com.nomoney.android.notifications.PendingBankDraft
import com.nomoney.android.notifications.quickEntryRouteFromIntent
import com.nomoney.designsystem.NoMoneyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = com.nomoney.android.notifications.DraftTestApplication::class)
class PendingDraftsNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun notificationQuickEntryCloseReturnsWithoutRemovingEitherDraft() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = BankNotificationDraftStore(app)
        store.clearAll()
        val bank = PendingBankDraft("bank", "Banco demo", "EXPENSE", "12", "USD", "Compra", 1)
        val voice = PendingBankDraft("voice", "Voz", "INCOME", "8", "USD", "Pago", 2)
        assertTrue(store.addDraft(bank))
        assertTrue(store.addDraft(voice))
        val route = quickEntryRouteFromIntent(BankDraftNotifier.launchIntent(app, bank))
        try {
            compose.setContent {
                NoMoneyTheme {
                    NoMoneyShell(
                        initialLaunchAction = route,
                        dashboard = { _, _, _, _, _, _, _, _ -> BasicText("Inicio de prueba") },
                        movements = { _, _ -> }, settings = {}, categories = { _, _ -> }, sources = { _, _ -> },
                        categoryForm = { _, _, _, _ -> }, sourceForm = { _, _, _ -> },
                        transactionDetail = { _, _, _ -> }, editTransaction = { _, _, _ -> },
                        quickEntry = { received, close, _ ->
                            BasicText("Cerrar ${received.draftId}", Modifier.clickable(onClick = close))
                        },
                    )
                }
            }
            compose.onNodeWithText("Cerrar bank").assertIsDisplayed().performClick()
            compose.onNodeWithText("Inicio de prueba").assertIsDisplayed()
            assertEquals(listOf("voice", "bank"), BankNotificationDraftStore(app).drafts.value.map { it.id })
        } finally {
            store.clearAll()
        }
    }
}
