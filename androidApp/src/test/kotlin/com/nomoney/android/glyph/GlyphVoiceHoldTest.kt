package com.nomoney.android.glyph

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    private class ConnectionFixture(private val registerSucceeds: Boolean = true) {
        val posted = ArrayDeque<Runnable>()
        val events = mutableListOf<String>()
        var registerCalls = 0
        val coordinator = GlyphConnectionCoordinator(
            postToMain = { posted.addLast(it) },
            onRegister = {
                registerCalls++
                events += "register"
                registerSucceeds
            },
            onReady = { events += "ready" },
            onDisconnected = { events += "disconnected" },
            onCancelVoice = { events += "cancelVoice" },
        )

        fun drainMain() {
            while (posted.isNotEmpty()) {
                posted.removeFirst().run()
            }
        }
    }

    @Test fun `rapid disconnect and reconnect cancels pending hold instead of reviving it`() = with(ConnectionFixture()) {
        val token = Any()
        var now = 0L
        val scheduled = linkedMapOf<Runnable, Long>()
        val voiceEvents = mutableListOf<String>()
        val hold = GlyphVoiceHold(
            schedule = { task, delay -> scheduled[task] = now + delay },
            unschedule = { task -> scheduled.remove(task) },
            onStart = {
                if (coordinator.isConnected) voiceEvents += "start"
            },
            onFinish = { voiceEvents += "finish" },
            onCycle = { voiceEvents += "cycle" },
            onCancel = { voiceEvents += "cancel" },
        )
        coordinator.attach(token)
        coordinator.handleServiceConnected(token)
        drainMain()
        assertTrue(coordinator.isConnected)

        hold.down()
        coordinator.handleServiceDisconnected(token)
        coordinator.handleServiceConnected(token)
        // Before main drains, connection is still false so an early due timer cannot open the mic.
        assertFalse(coordinator.isConnected)
        now = 3000L
        scheduled.filterValues { it <= now }.keys.toList().forEach { task ->
            scheduled.remove(task)
            task.run()
        }
        assertEquals(emptyList<String>(), voiceEvents)

        // Draining main cancels the pre-disconnect hold and then completes reconnect.
        drainMain()
        assertTrue(coordinator.isConnected)
        assertEquals(listOf("register", "ready", "cancelVoice", "register", "ready"), events)
        assertEquals(emptyList<String>(), voiceEvents)
    }

    @Test fun `rapid connect then disconnect never registers stale connection`() = with(ConnectionFixture()) {
        val token = Any()
        coordinator.attach(token)
        coordinator.handleServiceConnected(token)
        coordinator.handleServiceDisconnected(token)
        drainMain()
        assertFalse(coordinator.isConnected)
        assertEquals(0, registerCalls)
        assertEquals(listOf("cancelVoice", "disconnected"), events)
    }

    @Test fun `callbacks after detach or for replaced token are ignored`() = with(ConnectionFixture()) {
        val oldToken = Any()
        val newToken = Any()
        coordinator.attach(oldToken)
        coordinator.handleServiceConnected(oldToken)
        coordinator.detach()
        drainMain()
        assertFalse(coordinator.isConnected)
        assertEquals(emptyList<String>(), events)

        coordinator.attach(newToken)
        coordinator.handleServiceDisconnected(oldToken)
        coordinator.handleServiceConnected(oldToken)
        drainMain()
        assertFalse(coordinator.isConnected)
        assertEquals(emptyList<String>(), events)
    }

    @Test fun `callbacks for a replaced connection cannot invalidate the new registration`() = with(ConnectionFixture()) {
        val old = Any()
        val current = Any()
        coordinator.attach(old)
        coordinator.attach(current)
        coordinator.handleServiceConnected(current)
        coordinator.handleServiceDisconnected(old)
        drainMain()
        assertTrue(coordinator.isConnected)
        assertEquals(listOf("register", "ready"), events)
        coordinator.handleServiceDisconnected(old)
        assertTrue(coordinator.isConnected)
    }

    @Test fun `session guard allows commit only when bound connected session and profile all match`() {
        assertTrue(
            GlyphVoiceSessionGuard.canCommitDraft(
                isBound = true,
                isConnected = true,
                expectedSession = 7L,
                currentSession = 7L,
                expectedProfileId = "profile-a",
                currentProfileId = "profile-a",
                draftProfileId = "profile-a",
            ),
        )
        assertFalse(
            GlyphVoiceSessionGuard.canCommitDraft(
                isBound = true,
                isConnected = true,
                expectedSession = 7L,
                currentSession = 8L,
                expectedProfileId = "profile-a",
                currentProfileId = "profile-a",
                draftProfileId = "profile-a",
            ),
        )
        assertFalse(
            GlyphVoiceSessionGuard.canCommitDraft(
                isBound = true,
                isConnected = true,
                expectedSession = 7L,
                currentSession = 7L,
                expectedProfileId = "profile-a",
                currentProfileId = "profile-b",
                draftProfileId = "profile-a",
            ),
        )
        assertFalse(
            GlyphVoiceSessionGuard.canCommitDraft(
                isBound = true,
                isConnected = true,
                expectedSession = 7L,
                currentSession = 7L,
                expectedProfileId = "profile-a",
                currentProfileId = "profile-a",
                draftProfileId = "profile-b",
            ),
        )
        assertFalse(
            GlyphVoiceSessionGuard.canCommitDraft(
                isBound = false,
                isConnected = true,
                expectedSession = 7L,
                currentSession = 7L,
                expectedProfileId = "profile-a",
                currentProfileId = "profile-a",
                draftProfileId = "profile-a",
            ),
        )
        assertFalse(
            GlyphVoiceSessionGuard.canCommitDraft(
                isBound = true,
                isConnected = false,
                expectedSession = 7L,
                currentSession = 7L,
                expectedProfileId = "profile-a",
                currentProfileId = "profile-a",
                draftProfileId = "profile-a",
            ),
        )
    }

    @Test fun `session guard rejects null expected or current profile`() {
        assertFalse(
            GlyphVoiceSessionGuard.canProceed(
                isBound = true,
                isConnected = true,
                expectedSession = 3L,
                currentSession = 3L,
                expectedProfileId = null,
                currentProfileId = null,
            ),
        )
        assertFalse(
            GlyphVoiceSessionGuard.canProceed(
                isBound = true,
                isConnected = true,
                expectedSession = 3L,
                currentSession = 3L,
                expectedProfileId = "profile-a",
                currentProfileId = null,
            ),
        )
    }
}
