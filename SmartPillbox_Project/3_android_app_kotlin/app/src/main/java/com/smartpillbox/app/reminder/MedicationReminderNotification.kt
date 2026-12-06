
package com.smartpillbox.app.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object MedicationReminderNotification {

    private const val CHANNEL_ID = "medication_reminders"
    private const val NOTIFICATION_BASE = 8200

    fun show(
        context: Context,
        slot: Int,
        time: String
    ) {
        createChannel(context)

        val launchIntent =
            context.packageManager.getLaunchIntentForPackage(
                context.packageName
            )

        val contentIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                NOTIFICATION_BASE + slot,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )
        }

        val notification = NotificationCompat.Builder(
            context,
            CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Đến giờ uống thuốc")
            .setContentText(
                "Đã đến giờ uống thuốc $slot ($time). " +
                        "Hãy kiểm tra hộp SmartPillbox."
            )
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Đã đến giờ uống thuốc $slot ($time). " +
                            "Hãy mở hộp SmartPillbox và thực hiện theo hướng dẫn."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .apply {
                if (contentIntent != null) {
                    setContentIntent(contentIntent)
                }
            }
            .build()

        try {
            NotificationManagerCompat.from(context).notify(
                NOTIFICATION_BASE + slot,
                notification
            )
        } catch (_: SecurityException) {
            // Người dùng chưa cấp quyền thông báo
        }
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Nhắc uống thuốc",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description =
                    "Thông báo nhắc người dùng đến giờ uống thuốc"
            }

            val manager = context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }
}
