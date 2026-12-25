package com.nomoney.android.glyph

import org.junit.Assert.assertEquals
import org.junit.Test

class GlyphVoiceHoldTest {
    private class Fixture {
        var now = 0L
        val events = mutableListOf<String>()
        val scheduled = linkedMapOf<Runnable, Long>()
        val hold = GlyphVoiceHold(
            schedule = { task, delay -> scheduled[task] = now + delay },
            unschedule = { task -> scheduled.remove(task) },
            onStart = { events += "start" },
            onFinish = { events += "finish" },
            onCycle = { events += "cycle" },
            onCancel = { events += "cancel" },
        )

        fun advanceTo(time: Long) {
            now = time
            scheduled.filterValues { it <= now }.keys.toList().forEach { task ->
                scheduled.remove(task)
                task.run()
            }
        }
    }

    @Test fun `quick tap never opens microphone or finishes a recording`() = with(Fixture()) {
        hold.down()
        advanceTo(200)
        hold.up()
        advanceTo(5000)
        assertEquals(emptyList<String>(), events)
    }

    @Test fun `voice starts only at three seconds and release finishes once`() = with(Fixture()) {
        hold.down()
        advanceTo(2999)
        assertEquals(emptyList<String>(), events)
        advanceTo(3000)
        assertEquals(listOf("start"), events)
        hold.up()
        hold.up()
        assertEquals(listOf("start", "finish"), events)
    }

    @Test fun `normal change cycles only after release without recording`() = with(Fixture()) {
        hold.down()
        advanceTo(700)
        hold.change()
        hold.change()
        assertEquals(emptyList<String>(), events)
        hold.up()
        advanceTo(5000)
        assertEquals(listOf("cycle"), events)
    }

    @Test fun `voice hold takes precedence over normal change`() = with(Fixture()) {
        hold.down()
        advanceTo(700)
        hold.change()
        advanceTo(3000)
        hold.change()
        hold.up()
        assertEquals(listOf("start", "finish"), events)
    }

    @Test fun `standalone change still cycles notification`() = with(Fixture()) {
        hold.change()
        assertEquals(listOf("cycle"), events)
    }

    @Test fun `duplicate down does not extend the hold or start twice`() = with(Fixture()) {
        hold.down()
        advanceTo(1500)
        hold.down()
        advanceTo(3000)
        hold.down()
        advanceTo(6000)
        hold.up()
        assertEquals(listOf("start", "finish"), events)
    }

    @Test fun `cancelled timer cannot start recording on subsequent hold`() = with(Fixture()) {
        hold.down()
        val stale = scheduled.keys.single()
        advanceTo(250)
        hold.cancel()
        hold.down()
        stale.run()
        advanceTo(3000)
        assertEquals(emptyList<String>(), events)
        advanceTo(3250)
        assertEquals(listOf("start"), events)
    }

    @Test fun `leaving toy cancels active recording instead of submitting it`() = with(Fixture()) {
        hold.down()
        advanceTo(3000)
        hold.cancel()
        hold.up()
        assertEquals(listOf("start", "cancel"), events)
    }

    @Test fun `leaving toy before threshold never activates microphone`() = with(Fixture()) {
        hold.down()
        advanceTo(1000)
        hold.change()
        hold.cancel()
        hold.up()
        advanceTo(5000)
        assertEquals(emptyList<String>(), events)
    }
}
