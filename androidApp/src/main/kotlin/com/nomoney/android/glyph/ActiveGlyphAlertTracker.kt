package com.nomoney.android.glyph

import android.app.NotificationManager
import android.content.Context
import android.util.Log
import com.nomoney.android.notifications.BankNotificationDraftStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Categories of active NoMoney notifications that drive persistent Glyph Matrix
 * animations. Bank/voice drafts persist until explicitly saved or discarded.
 */
enum class ActiveGlyphAlert(val visualState: GlyphVisualState, val priority: Int) {
    BUDGET_ALERT(GlyphVisualState.NOTIF_BUDGET, 4),
    GOAL_REACHED(GlyphVisualState.NOTIF_GOAL, 3),
    DUE_PAYMENT(GlyphVisualState.NOTIF_DUE, 2),
    BANK_OR_VOICE_DRAFT(GlyphVisualState.PAYMENT_PENDING, 1),
}

/**
 * Tracks which NoMoney notifications are currently active (not yet opened or dismissed)
 * so both [NoMoneyGlyphToyService] and [NoMoneyAppGlyphController] render the corresponding
 * animation. HOLD follows persisted drafts, not the notification shade.
 */
object ActiveGlyphAlertTracker {

    const val TAG_BUDGET = "nomoney_alert_budget"
    const val TAG_GOAL = "nomoney_alert_goal"
    const val TAG_DUE = "nomoney_alert_due"
    const val TAG_DRAFT = "nomoney_alert_draft"
    const val EXTRA_BUDGET_PERCENT = "nomoney_glyph_budget_percent"

    @Volatile
    var budgetPercent: Int? = null
        private set

    private var lastLoggedCounts: Map<ActiveGlyphAlert, Int> = emptyMap()
    private val _activeAlerts = MutableStateFlow<Set<ActiveGlyphAlert>>(emptySet())
    val activeAlerts: StateFlow<Set<ActiveGlyphAlert>> = _activeAlerts.asStateFlow()

    @Synchronized
    fun markActive(context: Context, alert: ActiveGlyphAlert, percentUsed: Int? = null) {
        if (alert == ActiveGlyphAlert.BUDGET_ALERT) budgetPercent = percentUsed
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
     * so swiping away ordinary alerts clears their animation. HOLD stays until the draft is removed.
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
                    // Draft notifications are presentation, not the source of truth for HOLD.
                }
            }
            if (BankNotificationDraftStore.hasPendingDrafts(context)) add(ActiveGlyphAlert.BANK_OR_VOICE_DRAFT)
        }
        budgetPercent = live.filter { it.tag == TAG_BUDGET }
            .maxByOrNull { it.postTime }?.notification?.extras
            ?.takeIf { it.containsKey(EXTRA_BUDGET_PERCENT) }?.getInt(EXTRA_BUDGET_PERCENT)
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
