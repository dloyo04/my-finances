package com.nomoney.android.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

internal fun ensureAlertChannel(context: Context, id: String, name: String, description: String) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    if (manager.getNotificationChannel(id) != null) return
    val channel = NotificationChannel(
        id,
        name,
        NotificationManager.IMPORTANCE_HIGH,
    ).apply {
        this.description = description
        enableVibration(true)
    }
    manager.createNotificationChannel(channel)
}
