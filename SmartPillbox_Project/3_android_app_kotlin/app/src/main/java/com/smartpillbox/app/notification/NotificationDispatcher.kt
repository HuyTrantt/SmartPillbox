
package com.smartpillbox.app.notification

import android.content.Context
import com.smartpillbox.app.model.PillboxEvent
import com.smartpillbox.app.ui.eventTypeLabel

class NotificationDispatcher(context: Context) {

    private val appContext = context.applicationContext

    private val eventStore = NotificationEventStore(appContext)

    private val settingsStore = NotificationSettingsStore(appContext)

    companion object {
        private val DEVICE_ALERT_EVENT_TYPES = setOf(
            "WRONG_TIME",
            "MISSED_MEDICATION",
            "LOW_BATTERY",
            "DEVICE_OFFLINE"
        )
    }

    fun dispatch(deviceId: String, event: PillboxEvent) {

        // Chỉ xử lý các sự kiện cảnh báo được hỗ trợ.
        if (event.type !in DEVICE_ALERT_EVENT_TYPES) return

        // Nếu người dùng tắt loại thông báo này thì bỏ qua.
        // Không đánh dấu sự kiện đã thông báo.
        if (!settingsStore.isEnabled(event.type)) return

        // Không phát lại sự kiện đã được xử lý.
        if (eventStore.hasBeenNotified(deviceId, event.id)) return

        val title = eventTypeLabel(event.type)
        val body = event.message.ifBlank { title }

        NotificationHelper.show(
            context = appContext,
            title = title,
            body = body,
            notificationId = event.id.hashCode()
        )

        eventStore.markNotified(deviceId, event.id)
    }
}
