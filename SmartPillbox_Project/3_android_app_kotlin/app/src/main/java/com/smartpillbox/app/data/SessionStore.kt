package com.smartpillbox.app.data

import android.content.Context

/** Lưu deviceId đang theo dõi (chỉ là lựa chọn của người dùng, không phải bí mật). */
class SessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("session", Context.MODE_PRIVATE)

    var deviceId: String?
        get() = prefs.getString(KEY_DEVICE_ID, null)?.takeIf { it.isNotBlank() }
        set(value) {
            prefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_DEVICE_ID) else putString(KEY_DEVICE_ID, value.trim())
            }.apply()
        }

    private companion object {
        const val KEY_DEVICE_ID = "deviceId"
    }
}
