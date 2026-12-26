package com.nomoney.android.glyph

import com.nomoney.ingestion.domain.AccountOption
import com.nomoney.ingestion.domain.DraftContext
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class VoiceExpenseParserTest {
    private val profile = DraftContext("sample", listOf(AccountOption("cash", "Caja", "USD")), emptyList())

    @Test fun `basic voice capture accepts explicit Spanish amounts without a model`() = runBlocking {
        for (value in listOf("cinco", "5")) {
            val draft = assertNotNull(VoiceExpenseParser.parseToDraft("Gasté $value dólares en café", profile))
            assertEquals("5", draft.amount)
            assertEquals("USD", draft.currency)
            assertEquals("EXPENSE", draft.mode)
            assertEquals("sample", draft.profileId)
            assertEquals("VOICE", draft.source)
        }
    }

    @Test fun `spoken corrections and incomplete amounts never produce partial amounts`() = runBlocking {
        for (value in listOf("cinco o 6", "ciento cinco", "cinco con cincuenta", "cinco dólares y 2")) {
            assertNull(VoiceExpenseParser.parseToDraft("Gasté $value dólares en café", profile), value)
        }
    }
}
