package com.nomoney.android.glyph

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.nothing.ketchum.GlyphMatrixManager
import com.nomoney.android.notifications.BankNotificationDraftStore
import com.nomoney.android.notifications.PendingBankDraft
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadow.api.Shadow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = com.nomoney.android.notifications.DraftTestApplication::class, shadows = [NoMoneyAppGlyphControllerTest.FakeMatrixManager::class])
class NoMoneyAppGlyphControllerTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setup() {
        NoMoneyAppGlyphController.stopAndClose()
        BankNotificationDraftStore(context).clearAll()
        ActiveGlyphAlertTracker.reconcileWithSystemShade(context)
        FakeMatrixManager.callback = null
        FakeMatrixManager.registrations = 0
    }

    @After
    fun teardown() {
        BankNotificationDraftStore(context).clearAll()
        ActiveGlyphAlertTracker.reconcileWithSystemShade(context)
        NoMoneyAppGlyphController.stopAndClose()
    }

    @Test
    fun `hold remains active until the last draft is removed even after swiping its notification`() {
        val drafts = BankNotificationDraftStore(context)
        drafts.addDraft(PendingBankDraft("one", "BDV", "EXPENSE", "10", "VES", receivedAtEpochMs = 10))
        drafts.addDraft(PendingBankDraft("two", "BDV", "EXPENSE", "15", "VES", receivedAtEpochMs = 20))
        val notifications = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notifications.createNotificationChannel(NotificationChannel("test", "Test", NotificationManager.IMPORTANCE_DEFAULT))
        val notification = Notification.Builder(context, "test").setSmallIcon(android.R.drawable.ic_dialog_info).build()
        notifications.notify(ActiveGlyphAlertTracker.TAG_DRAFT, 1, notification)
        notifications.notify(ActiveGlyphAlertTracker.TAG_DRAFT, 2, notification)
        ActiveGlyphAlertTracker.reconcileWithSystemShade(context)
        val callback = requireNotNull(FakeMatrixManager.callback)

        notifications.cancel(ActiveGlyphAlertTracker.TAG_DRAFT, 1)
        ActiveGlyphAlertTracker.clear(context, ActiveGlyphAlert.BANK_OR_VOICE_DRAFT)
        assertEquals(setOf(ActiveGlyphAlert.BANK_OR_VOICE_DRAFT), ActiveGlyphAlertTracker.activeAlerts.value)

        notifications.cancel(ActiveGlyphAlertTracker.TAG_DRAFT, 2)
        ActiveGlyphAlertTracker.clear(context, ActiveGlyphAlert.BANK_OR_VOICE_DRAFT)
        assertEquals(setOf(ActiveGlyphAlert.BANK_OR_VOICE_DRAFT), ActiveGlyphAlertTracker.activeAlerts.value)

        drafts.removeDraft("one")
        ActiveGlyphAlertTracker.reconcileWithSystemShade(context)
        assertEquals(setOf(ActiveGlyphAlert.BANK_OR_VOICE_DRAFT), ActiveGlyphAlertTracker.activeAlerts.value)

        drafts.removeDraft("two")
        ActiveGlyphAlertTracker.reconcileWithSystemShade(context)
        assertEquals(emptySet<ActiveGlyphAlert>(), ActiveGlyphAlertTracker.activeAlerts.value)
        callback.onServiceConnected(null)
        assertEquals(0, FakeMatrixManager.registrations)
    }

    @Test
    fun `imported draft drives hold without a bank notification`() {
        val drafts = BankNotificationDraftStore(context)
        assertEquals(true, drafts.addStatementDrafts(listOf(
            PendingBankDraft("imported", "Statement", "EXPENSE", "12", "USD",
                receivedAtEpochMs = 10, profileId = "profile", reviewAccountId = "account",
                reviewDate = "2026-12-24", source = "STATEMENT")
        )))
        ActiveGlyphAlertTracker.reconcileWithSystemShade(context)
        assertEquals(setOf(ActiveGlyphAlert.BANK_OR_VOICE_DRAFT), ActiveGlyphAlertTracker.activeAlerts.value)

        drafts.removeDraft("imported")
        ActiveGlyphAlertTracker.reconcileWithSystemShade(context)
        assertEquals(emptySet<ActiveGlyphAlert>(), ActiveGlyphAlertTracker.activeAlerts.value)
    }

    @Test
    fun `late connection after last alert is cleared does not register`() {
        NoMoneyAppGlyphController.syncWithActiveAlerts(context, setOf(ActiveGlyphAlert.BUDGET_ALERT))
        val callback = requireNotNull(FakeMatrixManager.callback)
        NoMoneyAppGlyphController.syncWithActiveAlerts(context, emptySet())

        callback.onServiceConnected(null)

        assertEquals(0, FakeMatrixManager.registrations)
    }

    @Implements(GlyphMatrixManager::class)
    class FakeMatrixManager {
        @Implementation
        fun init(callback: GlyphMatrixManager.Callback) {
            Companion.callback = callback
        }

        @Implementation
        fun register(device: String) {
            registrations++
        }

        @Implementation fun closeAppMatrix() = Unit
        @Implementation fun unInit() = Unit

        companion object {
            var callback: GlyphMatrixManager.Callback? = null
            var registrations = 0

            @JvmStatic
            @Implementation
            fun getInstance(context: Context): GlyphMatrixManager = Shadow.newInstanceOf(GlyphMatrixManager::class.java)
        }
    }
}
