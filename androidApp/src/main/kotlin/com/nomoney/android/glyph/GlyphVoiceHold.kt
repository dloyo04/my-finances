package com.nomoney.android.glyph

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
