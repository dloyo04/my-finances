package com.nomoney.android.widget

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import kotlin.test.assertFailsWith
import org.junit.Test

class WidgetSaveAttemptTest {
    @Test
    fun `recreated attempt reconciles a committed write before retry`() = runTest {
        val ledger = FakeLedger()
        val first = WidgetSaveAttempt("attempt", ledger::contains)
        assertFailsWith<IllegalStateException> {
            first.submit { ledger.save("attempt"); error("interrupted after commit") }
        }
        val recreated = WidgetSaveAttempt("attempt", ledger::contains)
        assertEquals(WidgetSaveResult.ALREADY_SAVED, recreated.submit { ledger.save("attempt"); true })
        assertEquals(1, ledger.writes)
    }

    @Test
    fun `failed write can retry with same identity`() = runTest {
        val ledger = FakeLedger()
        val attempt = WidgetSaveAttempt("attempt", ledger::contains)
        assertFailsWith<IllegalStateException> { attempt.submit { error("write failed") } }
        assertEquals(0, ledger.writes)
        assertEquals(WidgetSaveResult.SAVED, attempt.submit { ledger.save("attempt"); true })
        assertEquals(1, ledger.writes)
    }

    @Test
    fun `concurrent recreated attempts serialize lookup and save`() = runTest {
        val ledger = FakeLedger()
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val first = async { WidgetSaveAttempt("attempt", ledger::contains).submit {
            entered.complete(Unit)
            release.await()
            ledger.save("attempt")
            true
        } }
        entered.await()
        val second = async { WidgetSaveAttempt("attempt", ledger::contains).submit { ledger.save("attempt"); true } }
        runCurrent()
        assertEquals(0, ledger.writes)
        release.complete(Unit)
        assertEquals(WidgetSaveResult.SAVED, first.await())
        assertEquals(WidgetSaveResult.ALREADY_SAVED, second.await())
        assertEquals(1, ledger.writes)
    }

    @Test
    fun `distinct attempts each save and rejected write can retry`() = runTest {
        val ledger = FakeLedger()
        val first = WidgetSaveAttempt("first", ledger::contains)
        assertEquals(WidgetSaveResult.REJECTED, first.submit { false })
        assertEquals(WidgetSaveResult.SAVED, first.submit { ledger.save("first"); true })
        assertEquals(WidgetSaveResult.SAVED, WidgetSaveAttempt("second", ledger::contains).submit { ledger.save("second"); true })
        assertEquals(2, ledger.writes)
    }

    private class FakeLedger {
        private val ids = mutableSetOf<String>()
        var writes = 0
            private set
        suspend fun contains(id: String) = id in ids
        fun save(id: String) { writes++; ids.add(id) }
    }
}
