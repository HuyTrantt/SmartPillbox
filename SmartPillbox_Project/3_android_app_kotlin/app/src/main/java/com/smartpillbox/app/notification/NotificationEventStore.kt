
package com.smartpillbox.app.notification

import android.content.Context
import org.json.JSONArray

class NotificationEventStore(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences(
            "notification_event_store",
            Context.MODE_PRIVATE
        )

    companion object {
        private const val MAX_EVENTS = 300
        private const val KEY_PREFIX = "notified_events_"
    }

    @Synchronized
    fun hasBeenNotified(deviceId: String, eventId: String): Boolean {
        if (deviceId.isBlank() || eventId.isBlank()) return false

        val events = readEvents(deviceId)
        return events.contains(eventId)
    }

    @Synchronized
    fun markNotified(deviceId: String, eventId: String) {
        if (deviceId.isBlank() || eventId.isBlank()) return

        val events = readEvents(deviceId)

        // Không thêm lại ID đã tồn tại.
        if (events.contains(eventId)) return

        events.add(eventId)

        // Chỉ giữ lại 300 sự kiện gần nhất.
        while (events.size > MAX_EVENTS) {
            events.removeAt(0)
        }

        val jsonArray = JSONArray()
        events.forEach { jsonArray.put(it) }

        preferences.edit()
            .putString(KEY_PREFIX + deviceId, jsonArray.toString())
            .apply()
    }

    private fun readEvents(deviceId: String): MutableList<String> {
        val json = preferences.getString(
            KEY_PREFIX + deviceId,
            null
        ) ?: return mutableListOf()

        return try {
            val array = JSONArray(json)
            MutableList(array.length()) { index ->
                array.getString(index)
            }
        } catch (_: Exception) {
            mutableListOf()
        }
    }
}
