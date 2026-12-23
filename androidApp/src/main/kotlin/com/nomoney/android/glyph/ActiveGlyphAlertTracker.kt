package com.nomoney.android.glyph

import android.app.NotificationManager
import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Categories of active NoMoney notifications that drive persistent Glyph Matrix
 * animations until the user opens or dismisses them.
 */
enum class ActiveGlyphAlert(val visualState: GlyphVisualState, val priority: Int) {
    BUDGET_ALERT(GlyphVisualState.NOTIF_BUDGET, 4),
    GOAL_REACHED(GlyphVisualState.NOTIF_GOAL, 3),
    DUE_PAYMENT(GlyphVisualState.NOTIF_DUE, 2),
    BANK_OR_VOICE_DRAFT(GlyphVisualState.NOTIF_BANK, 1),
}

/**
 * Tracks which NoMoney notifications are currently active (not yet opened or dismissed)
 * so both [NoMoneyGlyphToyService] and [NoMoneyAppGlyphController] render the exact
 * matching animated Glyph shader and turn off automatically the instant they are cleared.
 */
object ActiveGlyphAlertTracker {

    const val TAG_BUDGET = "nomoney_alert_budget"
    const val TAG_GOAL = "nomoney_alert_goal"
    const val TAG_DUE = "nomoney_alert_due"
    const val TAG_DRAFT = "nomoney_alert_draft"

    private var lastLoggedCounts: Map<ActiveGlyphAlert, Int> = emptyMap()
    private val _activeAlerts = MutableStateFlow<Set<ActiveGlyphAlert>>(emptySet())
    val activeAlerts: StateFlow<Set<ActiveGlyphAlert>> = _activeAlerts.asStateFlow()

    @Synchronized
    fun markActive(context: Context, alert: ActiveGlyphAlert) {
        val next = _activeAlerts.value + alert
        Log.d("GlyphAlerts", "mark type=${alert.name} categories=${next.size}")
        _activeAlerts.value = next
        NoMoneyAppGlyphController.syncWithActiveAlerts(context.applicationContext, next)
    }

    fun clear(context: Context, alert: ActiveGlyphAlert) {
        Log.d("GlyphAlerts", "clear requested type=${alert.name}")
        reconcileWithSystemShade(context)
    }

    /**
     * Reconciles tracked alerts against Android's live [NotificationManager.getActiveNotifications]
     * so swiping away any NoMoney notification from the shade clears its Glyph animation immediately.
     */
    @Synchronized
    fun reconcileWithSystemShade(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val live = try {
            nm.activeNotifications.toList()
        } catch (e: Exception) {
            Log.w("GlyphAlerts", "shade query failed type=${e.javaClass.simpleName}")
            return
        }
        val detected = buildSet {
            for (sbn in live) {
                when (sbn.tag) {
                    TAG_BUDGET -> add(ActiveGlyphAlert.BUDGET_ALERT)
                    TAG_GOAL -> add(ActiveGlyphAlert.GOAL_REACHED)
                    TAG_DUE -> add(ActiveGlyphAlert.DUE_PAYMENT)
                    TAG_DRAFT -> add(ActiveGlyphAlert.BANK_OR_VOICE_DRAFT)
                }
            }
        }
        val counts = live.mapNotNull { sbn ->
            when (sbn.tag) {
                TAG_BUDGET -> ActiveGlyphAlert.BUDGET_ALERT
                TAG_GOAL -> ActiveGlyphAlert.GOAL_REACHED
                TAG_DUE -> ActiveGlyphAlert.DUE_PAYMENT
                TAG_DRAFT -> ActiveGlyphAlert.BANK_OR_VOICE_DRAFT
                else -> null
            }
        }.groupingBy { it }.eachCount()
        if (counts != lastLoggedCounts) {
            Log.d("GlyphAlerts", "shade counts=$counts")
            lastLoggedCounts = counts
        }
        if (detected != _activeAlerts.value) {
            _activeAlerts.value = detected
            NoMoneyAppGlyphController.syncWithActiveAlerts(context.applicationContext, detected)
        }
    }

    fun highestPriorityOrNull(): ActiveGlyphAlert? =
        _activeAlerts.value.maxByOrNull { it.priority }
}
