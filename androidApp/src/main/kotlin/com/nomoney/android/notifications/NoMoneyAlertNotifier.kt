package com.nomoney.android.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.nomoney.android.MainActivity
import com.nomoney.android.R
import com.nomoney.android.glyph.ActiveGlyphAlert
import com.nomoney.android.glyph.ActiveGlyphAlertTracker

/**
 * Posts NoMoney financial alerts (budget threshold, goal reached, installment/recurring due)
 * and keeps [ActiveGlyphAlertTracker] synchronized so the Nothing Phone (3) Glyph Matrix
 * animates persistently until the notification is opened or dismissed.
 */
object NoMoneyAlertNotifier {

    private const val CHANNEL_ID = "nomoney_financial_alerts"
    private const val CHANNEL_NAME = "Alertas financieras"
    private const val CHANNEL_DESC = "Avisos de presupuestos, metas alcanzadas y cuotas por vencer."
    private const val SIGNAL_RED_ARGB = 0xFFD71921.toInt()
    const val EXTRA_ALERT_TYPE = "nomoney_glyph_alert_type"

    fun notifyBudgetAlert(context: Context, budgetName: String, percentUsed: Int) {
        val title = if (percentUsed >= 100) "Presupuesto excedido" else "Presupuesto al $percentUsed%"
        val body = "$budgetName alcanzó el $percentUsed% de su límite mensual."
        postAlert(
            context = context,
            alert = ActiveGlyphAlert.BUDGET_ALERT,
            tag = ActiveGlyphAlertTracker.TAG_BUDGET,
            id = 4101,
            title = title,
            body = body,
            percentUsed = percentUsed,
        )
    }

    fun notifyGoalReached(context: Context, goalName: String) {
        postAlert(
            context = context,
            alert = ActiveGlyphAlert.GOAL_REACHED,
            tag = ActiveGlyphAlertTracker.TAG_GOAL,
            id = 4102,
            title = "Meta completada",
            body = "$goalName llegó al 100% de su objetivo.",
        )
    }

    fun notifyInstallmentDue(context: Context, titleLabel: String, detail: String) {
        postAlert(
            context = context,
            alert = ActiveGlyphAlert.DUE_PAYMENT,
            tag = ActiveGlyphAlertTracker.TAG_DUE,
            id = 4103,
            title = "Cuota pendiente · $titleLabel",
            body = detail,
        )
    }

    private fun postAlert(
        context: Context,
        alert: ActiveGlyphAlert,
        tag: String,
        id: Int,
        title: String,
        body: String,
        percentUsed: Int? = null,
    ) {
        if (!BankDraftNotifier.canPostNotifications(context)) return
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ALERT_TYPE, alert.name)
        }
        val openPi = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val deleteIntent = Intent(context, AlertDismissReceiver::class.java).apply {
            putExtra(EXTRA_ALERT_TYPE, alert.name)
        }
        val deletePi = PendingIntent.getBroadcast(
            context,
            id + 50,
            deleteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_nomoney)
            .setColor(SIGNAL_RED_ARGB)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .setDeleteIntent(deletePi)
            .addExtras(Bundle().apply {
                percentUsed?.let { putInt(ActiveGlyphAlertTracker.EXTRA_BUDGET_PERCENT, it) }
            })
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(tag, id, notification)
            ActiveGlyphAlertTracker.markActive(context, alert, percentUsed)
        }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = CHANNEL_DESC
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }
}

/**
 * Reconciles the live Glyph state when a notification is swiped away. HOLD remains active
 * until the actual pending draft is saved or explicitly discarded.
 */
class AlertDismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val raw = intent.getStringExtra(NoMoneyAlertNotifier.EXTRA_ALERT_TYPE) ?: return
        val alert = runCatching { ActiveGlyphAlert.valueOf(raw) }.getOrNull() ?: return
        ActiveGlyphAlertTracker.clear(context.applicationContext, alert)
    }
}
