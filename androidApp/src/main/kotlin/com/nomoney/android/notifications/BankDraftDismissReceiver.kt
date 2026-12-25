package com.nomoney.android.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nomoney.android.MainActivity

/**
 * Dismisses a suggested bank transaction draft directly from its notification action
 * without opening the app.
 */
class BankDraftDismissReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val draftId = intent.getStringExtra(MainActivity.EXTRA_BANK_DRAFT_ID) ?: return
        if (BankNotificationDraftStore(context.applicationContext).removeDraft(draftId)) {
            BankDraftNotifier.cancel(context.applicationContext, draftId)
        }
    }
}
