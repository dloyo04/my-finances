package com.nomoney.android.shell

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.feature.ledger.debtposition.DebtAccountOption
import com.nomoney.feature.ledger.debtposition.DebtMovementDraft
import com.nomoney.feature.ledger.debtposition.DebtMovementFormScreen
import com.nomoney.feature.ledger.debtposition.DebtPositionDetailScreen
import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtMovementKind
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w412dp-h915dp")
class DebtCommitmentScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `commitment detail exposes edit and archive controls with compact actions`() {
        val usd = CurrencyCode("USD")
        val commitment = DebtCommitment("d1", DebtDirection.OWE, "Gabriela", Money(BigDecimal.parseString("120"), usd))
        var editClicks = 0
        var archiveConfirmed = 0

        compose.setContent {
            NoMoneyTheme {
                DebtPositionDetailScreen(
                    commitment = commitment,
                    position = commitment.position(emptyList()),
                    movements = emptyList(),
                    onBack = {},
                    onDelivery = {},
                    onRepayment = {},
                    onEditMovement = {},
                    onEditCommitment = { editClicks++ },
                    onArchiveCommitment = { archiveConfirmed++ },
                )
            }
        }

        compose.onNodeWithContentDescription("Editar compromiso").assertIsDisplayed().performClick()
        assertEquals(1, editClicks)

        val breakdownBounds = compose.onNodeWithText("ACORDADO").fetchSemanticsNode().boundsInRoot
        val actionBounds = compose.onNodeWithText("REGISTRAR PAGO").performScrollTo().fetchSemanticsNode().boundsInRoot
        val movementsHeaderBounds = compose.onNodeWithText("MOVIMIENTOS VINCULADOS").performScrollTo().fetchSemanticsNode().boundsInRoot
        assertTrue(actionBounds.top - breakdownBounds.bottom >= 20f, "Commitment sections need generous vertical separation")
        assertTrue(movementsHeaderBounds.top - actionBounds.bottom >= 20f, "Movements section needs generous vertical separation")

        compose.onNodeWithText("Archivar compromiso").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("Archivar").assertIsDisplayed().performClick()
        assertEquals(1, archiveConfirmed)
    }

    @Test
    fun `selecting cross currency account prefills daily rate while hiding it on same currency`() {
        val usd = CurrencyCode("USD")
        val ves = CurrencyCode("VES")
        val commitment = DebtCommitment("d1", DebtDirection.OWE, "Gabriela", Money(BigDecimal.parseString("100"), usd))
        val accounts = listOf(
            DebtAccountOption("acc-ves", "Banco VES", ves),
            DebtAccountOption("acc-usd", "Efectivo USD", usd),
        )
        var draft by mutableStateOf(
            DebtMovementDraft(
                id = "m1",
                ledgerEntryId = "e1",
                accountId = null,
                date = LocalDate(2026, 12, 23),
                actualAmount = "1000",
                commitmentAmount = "",
                rate = "",
            ),
        )

        compose.setContent {
            NoMoneyTheme {
                DebtMovementFormScreen(
                    commitment = commitment,
                    kind = DebtMovementKind.DELIVERY,
                    draft = draft,
                    accounts = accounts,
                    today = LocalDate(2026, 12, 23),
                    showErrors = false,
                    onDraftChange = { draft = it },
                    onBack = {},
                    onInvalid = {},
                    onSubmit = {},
                    dailyRate = { from, to ->
                        if (from == ves && to == usd) "0.025" else null
                    },
                )
            }
        }

        compose.onNodeWithText("Banco VES (VES)").performClick()
        compose.onNodeWithText("0.025").performScrollTo().assertIsDisplayed()
        assertEquals("0.025", draft.rate)

        compose.onNodeWithText("Efectivo USD (USD)").performScrollTo().performClick()
        compose.onNodeWithText("0.025").assertDoesNotExist()
        assertEquals("", draft.rate)
    }
}
