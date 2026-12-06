package com.smartpillbox.app.model

data class PillboxConfig(
    val schedule1: String = "08:00",
    val schedule2: String = "--:--",
    val missedTimeoutMin: Int = 30,
    val confirmMode: Int = 0,
    val buzzerEnabled: Boolean = true,
    val ledEnabled: Boolean = true,
    val refillMode: Boolean = false,
    val revision: Long = 0
)

data class PillboxTelemetry(
    val state: String = "NORMAL",
    val lidOpen: Boolean = false,
    val touchActive: Boolean = false,
    val refillMode: Boolean = false,
    val buzzerActive: Boolean = false,
    val ledActive: Boolean = false,
    val batteryPercent: Int? = null,
    val batteryVoltage: Double? = null,
    val wifiRssi: Int? = null,
    val lastTakenAt: Long? = null,
    val lastSeenAt: Long = 0,
    val timeSynced: Boolean = false
)

data class PillboxEvent(
    val id: String = "",
    val type: String = "UNKNOWN",
    val message: String = "",
    val createdAt: Long = 0,

    // Metadata định danh liều thuốc từ device simulator / ESP32
    val doseId: String? = null,
    val scheduledAt: Long? = null,
    val takenAt: Long? = null,
    val scheduleSlot: Int? = null
)

/** Lệnh từ app xuống hộp. `key` là tên khóa trong /devices/{id}/commands. */
enum class DeviceCommand(val key: String) {
    ACK_ALARM("ackAlarmAt"),
    TEST_BUZZER("testBuzzerAt"),
    TEST_LED("testLedAt")
}

/** Kiểm tra cấu hình trước khi ghi lên Firebase (khớp Database Rules). */
object ConfigValidator {
    const val MIN_TIMEOUT_MIN = 1
    const val MAX_TIMEOUT_MIN = 180
    const val SCHEDULE_OFF = "--:--"

    private val SCHEDULE_REGEX = Regex("^(([01][0-9]|2[0-3]):[0-5][0-9]|--:--)$")

    fun isValidSchedule(value: String): Boolean = SCHEDULE_REGEX.matches(value)

    /** Trả về thông báo lỗi tiếng Việt, hoặc null nếu hợp lệ. */
    fun validate(config: PillboxConfig): String? = when {
        !isValidSchedule(config.schedule1) -> "Giờ uống 1 không hợp lệ"
        !isValidSchedule(config.schedule2) -> "Giờ uống 2 không hợp lệ"
        config.missedTimeoutMin !in MIN_TIMEOUT_MIN..MAX_TIMEOUT_MIN ->
            "Thời gian chờ phải từ $MIN_TIMEOUT_MIN đến $MAX_TIMEOUT_MIN phút"
        config.confirmMode != 0 && config.confirmMode != 1 -> "Chế độ xác nhận không hợp lệ"
        else -> null
    }

    fun clampTimeout(minutes: Int): Int = minutes.coerceIn(MIN_TIMEOUT_MIN, MAX_TIMEOUT_MIN)
}
