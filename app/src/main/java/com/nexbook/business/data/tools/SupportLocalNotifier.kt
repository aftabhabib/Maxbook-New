package com.nexbook.business.data.tools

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
import com.example.MainActivity
import com.example.R
import com.nexbook.business.domain.model.SupportNotification

object SupportLocalNotifier {
    const val CHANNEL_ID = "maxbook_support_updates"
    const val EXTRA_TICKET_ID = "extra_support_ticket_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Support & Live Chat Updates",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Alerts for support ticket replies, assignments, and status changes."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun showNotification(context: Context, notification: SupportNotification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannel(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TICKET_ID, notification.ticketId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notification.ticketId.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.maxbook_icon_mark)
            .setContentTitle("${notification.ticketNumber} • ${notification.eventType.label}")
            .setContentText(notification.messagePreview.ifBlank { notification.subject })
            .setStyle(NotificationCompat.BigTextStyle().bigText("${notification.subject}\n${notification.messagePreview}"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        runCatching {
            NotificationManagerCompat.from(context).notify(notification.id.hashCode(), builder.build())
        }
    }
}
