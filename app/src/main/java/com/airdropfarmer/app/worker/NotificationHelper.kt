package com.airdropfarmer.app.worker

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

object NotificationHelper {
    const val CHANNEL_CHECK_IN = "airdrop_checkin_reminders"
    const val CHANNEL_DEADLINE = "airdrop_deadline_alerts"
    const val CHANNEL_SCANNER = "airdrop_scanner_alerts"
    const val CHANNEL_RISK_ALERTS = "airdrop_risk_alerts"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val checkInChannel = NotificationChannel(
            CHANNEL_CHECK_IN,
            context.getString(R.string.notif_channel_checkin_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_checkin_desc)
        }

        val deadlineChannel = NotificationChannel(
            CHANNEL_DEADLINE,
            context.getString(R.string.notif_channel_deadline_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_deadline_desc)
        }

        val scannerChannel = NotificationChannel(
            CHANNEL_SCANNER,
            context.getString(R.string.notif_channel_scanner_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_scanner_desc)
        }

        val riskChannel = NotificationChannel(
            CHANNEL_RISK_ALERTS,
            context.getString(R.string.notif_channel_risk_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_risk_desc)
        }

        manager.createNotificationChannel(checkInChannel)
        manager.createNotificationChannel(deadlineChannel)
        manager.createNotificationChannel(scannerChannel)
        manager.createNotificationChannel(riskChannel)
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String
    ): Boolean {
        if (!canPostNotifications(context)) return false
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(
                if (channelId == CHANNEL_DEADLINE || channelId == CHANNEL_RISK_ALERTS) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }
}
