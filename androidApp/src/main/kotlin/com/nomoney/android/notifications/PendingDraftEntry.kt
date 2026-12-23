package com.nomoney.android.notifications

import android.content.Intent
import com.nomoney.android.MainActivity
import com.nomoney.android.shell.QuickEntryNavRoute

/** Maps the same launch intent used by notification actions without consuming its draft. */
fun quickEntryRouteFromIntent(intent: Intent): QuickEntryNavRoute = QuickEntryNavRoute(
    mode = intent.getStringExtra(MainActivity.EXTRA_QE_MODE) ?: "EXPENSE",
    amount = intent.getStringExtra(MainActivity.EXTRA_QE_AMOUNT) ?: "",
    currency = intent.getStringExtra(MainActivity.EXTRA_QE_CURRENCY) ?: "USD",
    categoryName = intent.getStringExtra(MainActivity.EXTRA_QE_CATEGORY),
    accountName = intent.getStringExtra(MainActivity.EXTRA_QE_ACCOUNT),
    note = intent.getStringExtra(MainActivity.EXTRA_QE_NOTE),
    draftId = intent.getStringExtra(MainActivity.EXTRA_BANK_DRAFT_ID),
)

/** Wrap only the successful-save callback; cancellation and failed saves never call it. */
fun savedDraftCallback(
    route: QuickEntryNavRoute,
    store: BankNotificationDraftStore,
    cancelNotification: (String) -> Unit,
    onSaved: () -> Unit,
): () -> Unit = {
    route.draftId?.let { id ->
        store.removeDraft(id)
        cancelNotification(id)
    }
    onSaved()
}
