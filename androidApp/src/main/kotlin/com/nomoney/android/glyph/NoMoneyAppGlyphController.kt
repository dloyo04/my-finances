package com.nomoney.android.glyph

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.util.Log
import com.nothing.ketchum.Common
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphMatrixManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Drives app-level animated Glyph Matrix feedback via `setAppMatrixFrame` whenever
 * one or more NoMoney notifications remain active (or for brief preview/confirmation pulses).
 *
 * Gracefully no-ops on non-Nothing devices and shuts down cleanly (`closeAppMatrix`)
 * the moment all active NoMoney notifications are opened or dismissed.
 */
object NoMoneyAppGlyphController {

    private const val FRAME_INTERVAL_MS = 50L // 20 fps

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var manager: GlyphMatrixManager? = null
    private var connected = false
    private var renderJob: Job? = null
    private var activeAlertsSnapshot: List<ActiveGlyphAlert> = emptyList()
    private var previewOverride: Pair<GlyphVisualState, Long>? = null
    private var generation = 0L

    fun isPhone3GlyphMatrixDevice(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            runCatching { Common.is23112() }.getOrDefault(false)

    @Synchronized
    fun syncWithActiveAlerts(context: Context, alerts: Set<ActiveGlyphAlert>) {
        activeAlertsSnapshot = alerts.sortedByDescending { it.priority }
        if (activeAlertsSnapshot.isEmpty() && previewOverride == null) {
            stopAndClose()
        } else {
            ensureStarted(context.applicationContext)
        }
    }

    /**
     * Plays a short animated preview (e.g. from Settings or after voice confirmation)
     * for [durationMs], then returns to active alerts or closes the matrix.
     */
    @Synchronized
    fun playTemporaryAnimation(context: Context, state: GlyphVisualState, durationMs: Long = 2200L) {
        val until = SystemClock.elapsedRealtime() + durationMs
        previewOverride = state to until
        ensureStarted(context.applicationContext)
    }

    @Synchronized
    private fun ensureStarted(appContext: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (manager == null) {
            val gm = runCatching { GlyphMatrixManager.getInstance(appContext) }.getOrNull() ?: return
            manager = gm
            val session = ++generation
            Log.d("GlyphSession", "start session=$session alertTypes=${activeAlertsSnapshot.size}")
            runCatching {
                gm.init(object : GlyphMatrixManager.Callback {
                    override fun onServiceConnected(name: ComponentName?) {
                        synchronized(this@NoMoneyAppGlyphController) {
                            if (generation != session || manager !== gm) return
                            runCatching {
                                gm.register(Glyph.DEVICE_23112)
                                connected = true
                                startRenderLoop(appContext)
                            }
                        }
                    }

                    override fun onServiceDisconnected(name: ComponentName?) {
                        synchronized(this@NoMoneyAppGlyphController) {
                            if (generation == session && manager === gm) connected = false
                        }
                    }
                })
            }.onFailure { Log.w("GlyphSession", "init failed type=${it.javaClass.simpleName}") }
        } else if (connected && renderJob?.isActive != true) {
            startRenderLoop(appContext)
        }
    }

    private fun startRenderLoop(appContext: Context) {
        renderJob?.cancel()
        val session = generation
        val startedMs = SystemClock.elapsedRealtime()
        renderJob = scope.launch {
            var tickCount = 0
            while (isActive) {
                val reconcile = synchronized(this@NoMoneyAppGlyphController) {
                    if (generation != session || !isActive) return@launch
                    val now = SystemClock.elapsedRealtime()
                    val override = previewOverride
                    val stateToRender = when {
                        override != null && now < override.second -> override.first
                        override != null -> {
                            previewOverride = null
                            activeAlertsSnapshot.firstOrNull()?.visualState
                        }
                        activeAlertsSnapshot.isNotEmpty() -> {
                            val idx = ((now - startedMs) / 5000L).toInt() % activeAlertsSnapshot.size
                            activeAlertsSnapshot[idx].visualState
                        }
                        else -> null
                    }
                    if (stateToRender == null) {
                        stopAndClose()
                        return@launch
                    }
                    val tSec = (now - startedMs) / 1000f
                    val elapsed = if (override != null) (2.2f - ((override.second - now) / 1000f)).coerceAtLeast(0f) else tSec
                    val frame = GlyphMatrixShaderRenderer.renderFrame(state = stateToRender, timeSec = tSec, stateElapsedSec = elapsed)
                    runCatching { manager?.setAppMatrixFrame(frame) }
                    tickCount++ % 30 == 0 && previewOverride == null
                }
                // The tracker calls back into this controller, so never acquire its lock here.
                if (reconcile) ActiveGlyphAlertTracker.reconcileWithSystemShade(appContext)
                delay(FRAME_INTERVAL_MS)
            }
        }
    }

    @Synchronized
    fun stopAndClose() {
        generation++
        renderJob?.cancel()
        renderJob = null
        previewOverride = null
        val gm = manager
        if (gm != null) {
            Log.d("GlyphSession", "stop session=$generation")
            runCatching { gm.closeAppMatrix() }
                .onSuccess { Log.d("GlyphSession", "closeAppMatrix succeeded") }
                .onFailure { Log.w("GlyphSession", "closeAppMatrix failed type=${it.javaClass.simpleName}") }
            runCatching { gm.unInit() }
                .onSuccess { Log.d("GlyphSession", "unInit succeeded") }
                .onFailure { Log.w("GlyphSession", "unInit failed type=${it.javaClass.simpleName}") }
        }
        manager = null
        connected = false
    }
}
