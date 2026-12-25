package com.nomoney.android.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Passive offline listener for bank and crypto notifications from:
 * - Banco de Venezuela (BDV)
 * - Mercantil
 * - Banco del Tesoro
 * - Bancamiga
 * - Banco Venezolano de Crédito (BVC)
 * - Binance
 * - OKX Exchange
 *
 * Also inspects SMS/Messages notifications ONLY when the sender/text explicitly
 * identifies one of those six institutions. Never auto-commits transactions —
 * creates a suggested [PendingBankDraft] for 1-tap confirmation in NoMoney.
 */
class BankNotificationListenerService : NotificationListenerService() {

    private val draftScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    override fun onDestroy() {
        draftScope.cancel()
        super.onDestroy()
    }

    private val draftStore: BankNotificationDraftStore by lazy {
        BankNotificationDraftStore(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName.orEmpty().lowercase()
        if (pkg == applicationContext.packageName.lowercase()) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val combined = listOf(title, bigText.ifBlank { body })
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .trim()
        if (combined.isBlank()) return

        val matchedBank = resolveSupportedBank(pkg, combined) ?: return
        val parsed = BankNotificationParser.parse(combined, matchedBank) ?: return

        val draft = PendingBankDraft(
            id = UUID.randomUUID().toString(),
            bankName = if (matchedBank == "OKX") matchedBank else parsed.bankHint ?: matchedBank,
            mode = parsed.mode,
            amount = parsed.amount,
            currency = parsed.currency,
            note = parsed.note ?: matchedBank,
            receivedAtEpochMs = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis(),
        )
        draftScope.launch {
            if (draftStore.addDraft(draft)) BankDraftNotifier.notifyDraft(applicationContext, draft)
        }
    }

    companion object {
    internal fun resolveSupportedBank(packageName: String, text: String): String? {
        val lower = text.lowercase()
        return when {
            packageName == "com.okinc.okex.gp" -> "OKX"
            packageName.contains("bdv") || packageName.contains("bcodev") || packageName.contains("bancodevenezuela") ->
                "Banco de Venezuela"
            packageName.contains("mercantil") ->
                "Mercantil"
            packageName.contains("tesoro") ->
                "Tesoro"
            packageName.contains("bancamiga") ->
                "Bancamiga"
            packageName.contains("bvc") || packageName.contains("venezolano") ->
                "BVC"
            packageName.contains("binance") ->
                "Binance"
            // SMS / messaging apps: only accept if the text explicitly mentions one of the 6 banks
            packageName.contains("messaging") || packageName.contains("mms") || packageName.contains("sms") -> when {
                lower.contains("bdv") || lower.contains("banco de venezuela") -> "Banco de Venezuela"
                lower.contains("mercantil") -> "Mercantil"
                lower.contains("tesoro") -> "Tesoro"
                lower.contains("bancamiga") -> "Bancamiga"
                lower.contains("bvc") || lower.contains("venezolano de cr") -> "BVC"
                lower.contains("binance") -> "Binance"
                else -> null
            }
            else -> null
        }
    }

        fun isNotificationAccessGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ).orEmpty()
            val expected = ComponentName(context, BankNotificationListenerService::class.java).flattenToString()
            return enabled.split(':').any { it.equals(expected, ignoreCase = true) || it.contains(context.packageName) }
        }
    }
}
