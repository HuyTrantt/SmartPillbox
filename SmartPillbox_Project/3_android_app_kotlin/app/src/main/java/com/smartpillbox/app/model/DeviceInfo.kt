package com.smartpillbox.app.model

data class DeviceInfo(
    val id: String,
    val name: String,
    val connectionType: String,
    val createdAt: Long = 0L
) {
    val isPhysicalDevice: Boolean
        get() = connectionType == "ESP32"

    val isAppOnly: Boolean
        get() = connectionType == "APP_ONLY"
}