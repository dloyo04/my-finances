package com.nomoney.android.glyph

import java.util.concurrent.atomic.AtomicLong

/** Serializes button events and delayed activation on the service's main looper. */
internal class GlyphVoiceHold(
    private val schedule: (Runnable, Long) -> Unit,
    private val unschedule: (Runnable) -> Unit,
    private val onStart: () -> Unit,
    private val onFinish: () -> Unit,
    private val onCycle: () -> Unit,
    private val onCancel: () -> Unit,
) {
    private var pending: Runnable? = null
    private var activated = false
    private var changePending = false

    fun down() {
        if (pending != null || activated) return
        val activation = object : Runnable {
            override fun run() {
                // A cancelled callback must never open the mic during a newer press.
                if (pending !== this) return
                pending = null
                activated = true
                changePending = false
                onStart()
            }
        }
        pending = activation
        schedule(activation, HOLD_MS)
    }

    fun up() {
        val finish = activated
        val cycle = !finish && changePending
        reset()
        if (finish) onFinish() else if (cycle) onCycle()
    }

    fun change() {
        when {
            activated -> Unit
            pending != null -> changePending = true
            else -> onCycle()
        }
    }

    fun cancel() {
        val abort = activated
        reset()
        if (abort) onCancel()
    }

    private fun reset() {
        pending?.let(unschedule)
        pending = null
        activated = false
        changePending = false
    }

    private companion object {
        const val HOLD_MS = 3000L
    }
}

/** Coordinates service connect/disconnect callbacks so rapid reconnects cannot revive a cancelled hold. */
internal class GlyphConnectionCoordinator(
    private val postToMain: (Runnable) -> Unit,
    private val onRegister: () -> Boolean,
    private val onReady: () -> Unit,
    private val onDisconnected: () -> Unit,
    private val onCancelVoice: () -> Unit,
) {
    private val epoch = AtomicLong(0L)

    @Volatile
    private var activeToken: Any? = null

    @Volatile
    var isConnected: Boolean = false
        private set

    @Synchronized
    fun attach(token: Any) {
        activeToken = token
        isConnected = false
        epoch.incrementAndGet()
    }

    @Synchronized
    fun detach() {
        activeToken = null
        isConnected = false
        epoch.incrementAndGet()
    }

    @Synchronized
    fun handleServiceConnected(token: Any) {
        if (activeToken !== token) return
        val currentEpoch = epoch.incrementAndGet()
        postToMain(
            Runnable {
                if (activeToken !== token || epoch.get() != currentEpoch) return@Runnable
                val registered = onRegister()
                if (!registered) return@Runnable
                synchronized(this) {
                    if (activeToken !== token || epoch.get() != currentEpoch) return@Runnable
                    isConnected = true
                }
                onReady()
            },
        )
    }

    @Synchronized
    fun handleServiceDisconnected(token: Any) {
        if (activeToken !== token) return
        val currentEpoch = epoch.incrementAndGet()
        isConnected = false
        postToMain(
            Runnable {
                if (activeToken !== token) return@Runnable
                onCancelVoice()
                if (epoch.get() == currentEpoch) {
                    isConnected = false
                    onDisconnected()
                }
            },
        )
    }
}

/** Guards voice draft commitment against stale sessions, disconnects, teardown, and profile switches. */
internal object GlyphVoiceSessionGuard {
    fun canProceed(
        isBound: Boolean,
        isConnected: Boolean,
        expectedSession: Long,
        currentSession: Long,
        expectedProfileId: String?,
        currentProfileId: String?,
    ): Boolean =
        isBound &&
            isConnected &&
            expectedSession == currentSession &&
            expectedProfileId != null &&
            expectedProfileId == currentProfileId

    fun canCommitDraft(
        isBound: Boolean,
        isConnected: Boolean,
        expectedSession: Long,
        currentSession: Long,
        expectedProfileId: String?,
        currentProfileId: String?,
        draftProfileId: String?,
    ): Boolean =
        canProceed(
            isBound = isBound,
            isConnected = isConnected,
            expectedSession = expectedSession,
            currentSession = currentSession,
            expectedProfileId = expectedProfileId,
            currentProfileId = currentProfileId,
        ) && draftProfileId == expectedProfileId
}
