package com.nomoney.android.shell

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.nomoney.android.notifications.PendingBankDraft
import com.nomoney.designsystem.NoMoneyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PendingDraftsScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun `pending drafts budgets and debts have distinct menu icons`() {
        val destinations = listOf(
            ShellDestinationKey.PENDING_DRAFTS,
            ShellDestinationKey.BUDGETS,
            ShellDestinationKey.DEBTS,
        )
        assertEquals(3, destinations.map { ShellIcons.forDestination(it).name }.distinct().size)
    }

    @Test fun `opening and discarding a draft preserves the other draft`() {
        val drafts = mutableStateListOf(
            PendingBankDraft("bank", "Banco demo", "EXPENSE", "12", "USD", "Compra", 1),
            PendingBankDraft("voice", "Nota de voz", "INCOME", "8", "VES", "Pago", 2),
        )
        var opened: String? = null
        compose.setContent {
            NoMoneyTheme {
                PendingDraftsScreen(drafts, {}, { opened = it.id }, { id -> drafts.removeAll { it.id == id } })
            }
        }
        compose.onNodeWithText("BANCO DEMO").assertIsDisplayed()
        compose.onNodeWithText("NOTA DE VOZ").assertIsDisplayed()
        compose.onAllNodesWithText("ANOTAR").onFirst().assertIsDisplayed().performClick()
        assertEquals("bank", opened)
        assertEquals(listOf("bank", "voice"), drafts.map { it.id })
        compose.onAllNodesWithText("Descartar").onFirst().performClick()
        assertEquals(listOf("voice"), drafts.map { it.id })
        compose.onNodeWithText("01 PENDIENTES").assertIsDisplayed()
    }
}
