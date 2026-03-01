package org.ichoose.app.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.ichoose.app.R
import org.ichoose.app.app.MainActivity

class SystemAlertNotifier(
    private val context: Context,
) {
    fun show(payload: AlertPushPayload) {
        ensureChannel()
        val contentIntent = PendingIntent.getActivity(
            context,
            payload.notificationId?.hashCode() ?: payload.deepLink.hashCode(),
            Intent(Intent.ACTION_VIEW, Uri.parse(payload.deepLink), context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                payload.notificationId?.let { putExtra(AlertNotificationContract.EXTRA_NOTIFICATION_ID, it) }
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, AlertNotificationContract.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(payload.title)
            .setContentText(payload.body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context)
            .notify(payload.notificationId?.hashCode() ?: payload.deepLink.hashCode(), notification)
    }

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(AlertNotificationContract.CHANNEL_ID)
        if (existing != null) return

        manager.createNotificationChannel(
            NotificationChannel(
                AlertNotificationContract.CHANNEL_ID,
                AlertNotificationContract.CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = AlertNotificationContract.CHANNEL_DESCRIPTION
                enableVibration(true)
            },
        )
    }
}
