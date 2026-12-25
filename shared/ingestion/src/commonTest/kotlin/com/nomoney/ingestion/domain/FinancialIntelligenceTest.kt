package com.nomoney.ingestion.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class FinancialIntelligenceTest {
    private val scope = DraftContext(
        profileId = "personal",
        accounts = listOf(AccountOption("cash", "Efectivo", "USD"), AccountOption("bank", "Mercantil", "VES")),
        categories = listOf(CategoryOption("food", "Comida", setOf(MovementKind.EXPENSE)), CategoryOption("salary", "Salario", setOf(MovementKind.INCOME))),
    )
    private val today = LocalDate(2026, 12, 24)

    @Test fun `a clear spoken expense requires review`() {
        val draft = OfflineSpeechInterpreter.interpret("Gasté 12,50 dólares en café", today, scope)
        assertEquals("12.50", draft?.amount)
        assertEquals("USD", draft?.currency)
        assertEquals(MovementKind.EXPENSE, draft?.kind)
        assertNull(draft?.accountId)
    }

    @Test fun `negation corrections and multiple numbers abstain`() {
        listOf("No gasté 12 dólares", "Gasté 12 no 15 dólares", "Gasté 12 dólares el día 5", "Gasté 12 USD y 7 USD").forEach {
            assertNull(OfflineSpeechInterpreter.interpret(it, today, scope), it)
        }
    }

    @Test fun `missing currency and amount are not invented`() {
        assertNull(OfflineSpeechInterpreter.interpret("Gasté 12 en comida", today, scope))
        assertNull(OfflineSpeechInterpreter.interpret("Gasté quince dólares", today, scope))
    }

    @Test fun `unknown ids and mismatching currency are rejected`() {
        val raw = DraftCandidate(MovementKind.EXPENSE, "10", "USD", today, "café", "bank", "salary")
        val validated = DraftValidator.validate(raw, scope)
        assertEquals(setOf(DraftIssue.ACCOUNT, DraftIssue.CATEGORY), validated.issues)
        assertNull(validated.accountId)
        assertNull(validated.categoryId)
    }

    @Test fun `a transfer is never disguised as an expense`() {
        val draft = OfflineSpeechInterpreter.interpret("Transferí 20 dólares entre mis cuentas", today, scope)
        assertNull(draft)
    }

    @Test fun `known merchant history is scoped to profile and kind`() {
        val history = listOf(
            ConfirmedCategory("personal", MovementKind.EXPENSE, "Café Ávila", "food"),
            ConfirmedCategory("other", MovementKind.EXPENSE, "Café Ávila", "salary"),
        )
        assertEquals(listOf("food"), HistoryCategorySuggester.suggest("Café Avila", MovementKind.EXPENSE, scope, history))
        assertTrue(HistoryCategorySuggester.suggest("Café Avila", MovementKind.INCOME, scope, history).isEmpty())
    }

    @Test fun `an ambiguous merchant presents choices but an unknown merchant abstains`() {
        val scoped = scope.copy(categories = scope.categories + CategoryOption("other", "Otros", setOf(MovementKind.EXPENSE)))
        val history = listOf(ConfirmedCategory("personal", MovementKind.EXPENSE, "Market", "food"), ConfirmedCategory("personal", MovementKind.EXPENSE, "Market", "other"))
        assertEquals(setOf("food", "other"), HistoryCategorySuggester.suggest("market", MovementKind.EXPENSE, scoped, history).toSet())
        assertTrue(HistoryCategorySuggester.suggest("merca", MovementKind.EXPENSE, scoped, history).isEmpty())
    }

    @Test
    fun `history index separates profiles and does not scan again on each query`() {
        val expense = MovementKind.EXPENSE
        val context = DraftContext("p", emptyList(), listOf(CategoryOption("food", "Food", setOf(expense))))
        val history = mutableListOf(ConfirmedCategory("p", expense, "Café", "food"))
        val index = HistoryCategorySuggester.index(context, history)
        history.clear()
        assertEquals(listOf("food"), index.suggest("cafe", expense))
        assertTrue(index.suggest("caf", expense).isEmpty())
        assertTrue(index.suggest("cafe", MovementKind.INCOME).isEmpty())
        assertTrue(HistoryCategorySuggester.index(context.copy(profileId = "other"),
            listOf(ConfirmedCategory("p", expense, "Café", "food"))).suggest("cafe", expense).isEmpty())
    }
}
