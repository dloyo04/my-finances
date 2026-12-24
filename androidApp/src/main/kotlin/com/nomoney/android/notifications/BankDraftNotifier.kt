package com.nomoney.android.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.nomoney.android.MainActivity
import com.nomoney.android.R
import com.nomoney.android.glyph.ActiveGlyphAlert
import com.nomoney.android.glyph.ActiveGlyphAlertTracker
import com.nomoney.android.glyph.GlyphVisualState
import com.nomoney.android.glyph.NoMoneyAppGlyphController

/**
 * Posts local suggestion notifications when [BankNotificationListenerService] detects
 * a transaction from a supported bank. Tapping the notification (or "Anotar") opens
 * NoMoney's Quick Entry prefilled; tapping "Descartar" removes the draft without opening the app.
 */
object BankDraftNotifier {

    private const val CHANNEL_ID = "nomoney_bank_drafts"
    private const val CHANNEL_NAME = "Movimientos detectados"
    private const val CHANNEL_DESC = "Sugerencias para registrar movimientos detectados en avisos bancarios."
    private const val SIGNAL_RED_ARGB = 0xFFD71921.toInt()

    fun notifyDraft(context: Context, draft: PendingBankDraft, showBankDetection: Boolean = true) {
        // HOLD must reflect the persisted draft even if the shade permission is disabled.
        ActiveGlyphAlertTracker.reconcileWithSystemShade(context)
        if (showBankDetection && NoMoneyAppGlyphController.isPhone3GlyphMatrixDevice()) {
            NoMoneyAppGlyphController.playTemporaryAnimation(context, GlyphVisualState.NOTIF_BANK, 3200L)
        }
        if (!canPostNotifications(context)) return
        ensureChannel(context)

        val notificationId = notificationIdFor(draft.id)
        val openIntent = launchIntent(context, draft)
        val openPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dismissIntent = Intent(context, BankDraftDismissReceiver::class.java).apply {
            putExtra(MainActivity.EXTRA_BANK_DRAFT_ID, draft.id)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId xor 0x5A5A,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val deleteIntent = Intent(context, AlertDismissReceiver::class.java).apply {
            putExtra(NoMoneyAlertNotifier.EXTRA_ALERT_TYPE, ActiveGlyphAlert.BANK_OR_VOICE_DRAFT.name)
        }
        val deletePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId xor 0x3C3C,
            deleteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val modeLabel = when {
            draft.mode.equals("INCOME", ignoreCase = true) -> "Ingreso"
            draft.mode.equals("TRANSFER", ignoreCase = true) -> "Transferencia"
            else -> "Gasto"
        }
        val title = if (draft.bankName.equals("Voz", ignoreCase = true)) {
            "Dictado por voz · Confirmar"
        } else {
            "Movimiento detectado · ${draft.bankName}"
        }
        val notePart = draft.note?.takeIf { it.isNotBlank() && !it.equals(draft.bankName, ignoreCase = true) }
            ?.let { " · $it" }.orEmpty()
        val body = "$modeLabel · ${draft.currency} ${draft.amount}$notePart — Toca para anotar"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_nomoney)
            .setColor(SIGNAL_RED_ARGB)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .setDeleteIntent(deletePendingIntent)
            .addAction(0, "Anotar", openPendingIntent)
            .addAction(0, "Descartar", dismissPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                ActiveGlyphAlertTracker.TAG_DRAFT,
                notificationId,
                notification,
            )
            ActiveGlyphAlertTracker.reconcileWithSystemShade(context)
        }
    }

    fun launchIntent(context: Context, draft: PendingBankDraft): Intent =
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_LAUNCH_TARGET, MainActivity.TARGET_QUICK_ENTRY)
            putExtra(MainActivity.EXTRA_QE_MODE, draft.mode)
            putExtra(MainActivity.EXTRA_QE_AMOUNT, draft.amount)
            putExtra(MainActivity.EXTRA_QE_CURRENCY, draft.currency)
            putExtra(MainActivity.EXTRA_QE_ACCOUNT, draft.bankName)
            putExtra(MainActivity.EXTRA_QE_NOTE, draft.note)
            putExtra(MainActivity.EXTRA_BANK_DRAFT_ID, draft.id)
        }

    fun cancel(context: Context, draftId: String) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(
                ActiveGlyphAlertTracker.TAG_DRAFT,
                notificationIdFor(draftId),
            )
        }
        ActiveGlyphAlertTracker.reconcileWithSystemShade(context)
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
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

    private fun notificationIdFor(draftId: String): Int =
        (draftId.hashCode() and 0x7FFFFFFF).coerceAtLeast(1000)
}
