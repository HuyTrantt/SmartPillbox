
package com.smartpillbox.app.notification

import android.content.Context

class NotificationSettingsStore(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences(
            "notification_settings",
            Context.MODE_PRIVATE
        )

    companion object {
        const val WRONG_TIME = "WRONG_TIME"
        const val MISSED_MEDICATION = "MISSED_MEDICATION"
        const val LOW_BATTERY = "LOW_BATTERY"
        const val DEVICE_OFFLINE = "DEVICE_OFFLINE"

        private val SUPPORTED_TYPES = setOf(
            WRONG_TIME,
            MISSED_MEDICATION,
            LOW_BATTERY,
            DEVICE_OFFLINE
        )
    }

    /**
     * Kiểm tra cài đặt của từng loại cảnh báo từ thiết bị.
     * Mặc định tất cả đều bật.
     */
    fun isEnabled(eventType: String): Boolean {
        if (eventType !in SUPPORTED_TYPES) return false

        return preferences.getBoolean(eventType, true)
    }

    /**
     * Bật hoặc tắt một loại cảnh báo.
     */
    fun setEnabled(eventType: String, enabled: Boolean) {
        if (eventType !in SUPPORTED_TYPES) return

        preferences.edit()
            .putBoolean(eventType, enabled)
            .apply()
    }
}
