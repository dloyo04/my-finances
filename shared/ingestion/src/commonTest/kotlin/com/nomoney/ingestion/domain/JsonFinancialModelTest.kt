package com.nomoney.ingestion.domain

import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JsonFinancialModelTest {
    private val ctx = DraftContext("profile", listOf(AccountOption("acc", "Efectivo", "USD")),
        listOf(CategoryOption("food", "Comida", setOf(MovementKind.EXPENSE))))
    private val input = ExtractionInput(InputSource.VOICE, "Gasté 15 dólares en café", LocalDate(2026, 12, 24))

    private class Runtime(private val output: String) : StructuredTextRuntime {
        var received: String = ""
        override suspend fun generateJson(prompt: String, schema: String): String {
            received = prompt
            return output
        }
        override suspend fun close() {}
    }

    @Test fun `both model families use the same typed contract`() = runTest {
        for (model in LocalModelId.entries) {
            val engine = JsonFinancialModel(model, Runtime("""{"kind":"EXPENSE","amount":"15","currency":"USD","date":"2026-12-24","description":"café","accountId":null,"categoryId":"food"}"""))
            val result = FinancialInterpreter(engine).interpret(input, ctx)
            assertEquals("15", result?.money?.amount?.toStringExpanded())
            assertEquals("food", result?.categoryId)
            assertNull(result?.accountId)
        }
    }

    @Test fun `a hallucinated identifier cannot escape the candidate list`() = runTest {
        val engine = JsonFinancialModel(LocalModelId.GEMMA_4_E2B, Runtime("""{"kind":"EXPENSE","amount":"15","currency":"USD","date":"2026-12-24","description":"café","accountId":"other-profile","categoryId":"fake"}"""))
        val result = FinancialInterpreter(engine).interpret(input, ctx)
        assertNull(result?.accountId)
        assertNull(result?.categoryId)
    }

    @Test fun `malformed output falls back to the conservative interpreter`() = runTest {
        val engine = JsonFinancialModel(LocalModelId.QWEN_3_5_0_8B, Runtime("not-json"))
        assertEquals(MovementKind.EXPENSE, FinancialInterpreter(engine).interpret(input, ctx)?.kind)
    }

    @Test fun `a model cannot change clear spoken amount currency or kind`() = runTest {
        val engine = JsonFinancialModel(LocalModelId.QWEN_3_5_0_8B, Runtime("""{"kind":"INCOME","amount":"150","currency":"USD","date":"2026-12-24","description":"café","accountId":null,"categoryId":null}"""))
        val result = FinancialInterpreter(engine).interpret(input, ctx)
        assertEquals(MovementKind.EXPENSE, result?.kind)
        assertEquals("15", result?.money?.amount?.toStringExpanded())
    }

    @Test fun `clear voice capture preserves the date when model omits it`() = runTest {
        val engine = JsonFinancialModel(LocalModelId.GEMMA_4_E2B, Runtime("""{"kind":"EXPENSE","amount":"15","currency":"USD","date":null,"description":"café","accountId":null,"categoryId":"food"}"""))
        val result = FinancialInterpreter(engine).interpret(input, ctx)
        assertEquals(input.capturedOn, result?.date)
        assertEquals("food", result?.categoryId)
    }

    @Test fun `unknown currencies cannot manufacture monetary drafts`() {
        val result = DraftValidator.validate(DraftCandidate(MovementKind.EXPENSE, "15", "XYZ", input.capturedOn, "café"), ctx)
        assertNull(result.money)
        assertTrue(DraftIssue.CURRENCY in result.issues)
    }

    @Test fun `category model suggestions are restricted to valid IDs`() = runTest {
        val engine = JsonFinancialModel(LocalModelId.QWEN_3_5_0_8B, Runtime("""{"categoryIds":["foreign","food","food"]}"""))
        assertEquals(listOf("food"), engine.suggestCategories("café", MovementKind.EXPENSE, ctx))
        assertTrue(engine.suggestCategories("café", MovementKind.TRANSFER, ctx).isEmpty())
    }
}
