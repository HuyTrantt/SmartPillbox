
package com.smartpillbox.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class MedicationReminderReceiver : BroadcastReceiver() {

    override fun onReceive(
        context: Context,
        intent: Intent
    ) {
        val slot = intent.getIntExtra(
            MedicationReminderScheduler.EXTRA_SLOT,
            0
        )

        if (slot !in 1..2) return

        val schedule =
            MedicationReminderScheduler.savedSchedule(context, slot)
                ?: return

        // Phát thông báo trên điện thoại
        MedicationReminderNotification.show(
            context,
            slot,
            schedule
        )

        // Đặt lịch cho ngày hôm sau
        MedicationReminderScheduler.scheduleNext(
            context,
            slot
        )
    }
}
