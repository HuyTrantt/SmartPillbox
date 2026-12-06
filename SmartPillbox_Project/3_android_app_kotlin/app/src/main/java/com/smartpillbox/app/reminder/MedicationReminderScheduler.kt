
package com.smartpillbox.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object MedicationReminderScheduler {

    private const val PREFS = "pillbox_reminder_prefs"

    private const val KEY_DEVICE = "device_id"
    private const val KEY_SCHEDULE_1 = "schedule_1"
    private const val KEY_SCHEDULE_2 = "schedule_2"
    private const val KEY_ENABLED = "enabled"

    const val EXTRA_SLOT = "reminder_slot"

    private const val REQUEST_BASE = 7100

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // Được gọi khi lịch Firebase thay đổi
    fun sync(
        context: Context,
        deviceId: String,
        schedule1: String,
        schedule2: String
    ) {
        val appContext = context.applicationContext
        val pref = prefs(appContext)

        val oldDevice = pref.getString(KEY_DEVICE, null)

        // Hủy lịch của thiết bị cũ nếu đổi thiết bị
        if (oldDevice != null && oldDevice != deviceId) {
            cancelSlot(appContext, 1)
            cancelSlot(appContext, 2)
        }

        pref.edit()
            .putString(KEY_DEVICE, deviceId)
            .putString(KEY_SCHEDULE_1, schedule1)
            .putString(KEY_SCHEDULE_2, schedule2)
            .apply()

        rescheduleSaved(appContext)
    }

    // Bật/tắt tính năng nhắc thuốc trên điện thoại
    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()

        if (enabled) {
            rescheduleSaved(context)
        } else {
            cancelSlot(context, 1)
            cancelSlot(context, 2)
        }
    }

    fun isEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_ENABLED, true)
    }

    // Khôi phục hai lịch đã lưu
    fun rescheduleSaved(context: Context) {
        val pref = prefs(context)

        if (!isEnabled(context)) {
            cancelSlot(context, 1)
            cancelSlot(context, 2)
            return
        }

        if (pref.getString(KEY_DEVICE, null).isNullOrBlank()) {
            return
        }

        scheduleSlot(
            context,
            1,
            pref.getString(KEY_SCHEDULE_1, null)
        )

        scheduleSlot(
            context,
            2,
            pref.getString(KEY_SCHEDULE_2, null)
        )
    }

    // Được gọi sau khi một báo thức vừa phát
    fun scheduleNext(context: Context, slot: Int) {
        if (slot !in 1..2 || !isEnabled(context)) return

        val key = if (slot == 1) {
            KEY_SCHEDULE_1
        } else {
            KEY_SCHEDULE_2
        }

        scheduleSlot(
            context,
            slot,
            prefs(context).getString(key, null)
        )
    }

    fun savedSchedule(context: Context, slot: Int): String? {
        val key = when (slot) {
            1 -> KEY_SCHEDULE_1
            2 -> KEY_SCHEDULE_2
            else -> return null
        }

        return prefs(context).getString(key, null)
    }

    // Xóa toàn bộ lịch khi đăng xuất hoặc bỏ thiết bị
    fun cancelAll(context: Context) {
        cancelSlot(context, 1)
        cancelSlot(context, 2)

        prefs(context).edit()
            .clear()
            .apply()
    }

    private fun scheduleSlot(
        context: Context,
        slot: Int,
        time: String?
    ) {
        cancelSlot(context, slot)

        if (time.isNullOrBlank()) return

        val parsed = parseTime(time) ?: return

        val triggerAt = nextTriggerTime(
            parsed.first,
            parsed.second
        )

        val alarmManager =
            context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val pendingIntent = createPendingIntent(context, slot)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

                val exactAllowed =
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                            alarmManager.canScheduleExactAlarms()

                if (exactAllowed) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAt,
                        pendingIntent
                    )
                } else {
                    // Không có quyền chính xác: dùng lịch gần đúng
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAt,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            // Quyền exact alarm có thể bị thu hồi
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        }
    }

    private fun createPendingIntent(
        context: Context,
        slot: Int
    ): PendingIntent {

        val intent = Intent(
            context,
            MedicationReminderReceiver::class.java
        ).apply {
            action = "${context.packageName}.MEDICATION_REMINDER_$slot"
            putExtra(EXTRA_SLOT, slot)
        }

        return PendingIntent.getBroadcast(
            context,
            REQUEST_BASE + slot,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun cancelSlot(context: Context, slot: Int) {
        val alarmManager =
            context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val pendingIntent = createPendingIntent(context, slot)

        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun parseTime(value: String): Pair<Int, Int>? {
        val parts = value.trim().split(":")

        if (parts.size != 2) return null

        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null

        if (hour !in 0..23 || minute !in 0..59) {
            return null
        }

        return Pair(hour, minute)
    }

    private fun nextTriggerTime(
        hour: Int,
        minute: Int
    ): Long {

        val calendar = Calendar.getInstance()

        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        // Nếu giờ hôm nay đã qua thì chọn ngày mai
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        return calendar.timeInMillis
    }
}
