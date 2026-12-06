package com.smartpillbox.app.ui

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StateTone(val color: Color) {
    NORMAL(Color(0xFF3B6FD6)),
    WAITING(Color(0xFFE0A100)),
    OPEN(Color(0xFF0891B2)),
    TAKEN(Color(0xFF16A34A)),
    MISSED(Color(0xFFEA580C)),
    WRONG(Color(0xFFDC2626)),
    REFILL(Color(0xFF9333EA))
}

data class StateUi(val tone: StateTone, val title: String, val sub: String)

/** Ánh xạ state của hộp sang chữ tiếng Việt, theo widget Blynk. */
fun describeState(state: String): StateUi = when (state) {
    "NORMAL" -> StateUi(StateTone.NORMAL, "Sẵn sàng", "Hộp đang đóng, chờ đến giờ uống thuốc")
    "WAITING" -> StateUi(StateTone.WAITING, "Đến giờ uống thuốc", "Hãy mở hộp và lấy thuốc")
    "LID_OPEN" -> StateUi(StateTone.OPEN, "Đang mở hộp", "Đang chờ xác nhận lấy thuốc")
    "TAKEN" -> StateUi(StateTone.TAKEN, "Đã lấy thuốc", "")
    "MISSED" -> StateUi(StateTone.MISSED, "Chưa lấy thuốc", "Đã quá giờ uống thuốc")
    "WRONG_TIME" -> StateUi(StateTone.WRONG, "Mở sai giờ", "Chưa đến giờ uống thuốc, hãy đóng nắp lại")
    "REFILL" -> StateUi(StateTone.REFILL, "Đang nạp thuốc", "Báo động tạm tắt trong lúc nạp thuốc")
    else -> StateUi(StateTone.NORMAL, state, "")
}

fun eventTypeLabel(type: String): String = when (type) {
    "MEDICINE_REMINDER" -> "Nhắc uống thuốc"
    "WRONG_TIME" -> "Mở sai giờ"
    "MISSED_MEDICATION" -> "Quên uống thuốc"
    "MEDICATION_TAKEN" -> "Đã lấy thuốc"
    "LOW_BATTERY" -> "Pin yếu"
    "DEVICE_OFFLINE" -> "Mất kết nối"
    else -> type
}

val confirmModeDescriptions = listOf(
    "Cảm biến chạm ở đáy hộp phát hiện thuốc được lấy",
    "Chỉ cần mở rồi đóng nắp trong lúc chờ là tính đã lấy"
)

/** Hiển thị theo múi giờ của điện thoại (dữ liệu trên Firebase là UTC epoch ms). */
fun formatDateTime(epochMs: Long): String =
    SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(epochMs))

fun formatRelative(nowMs: Long, epochMs: Long): String {
    val seconds = ((nowMs - epochMs) / 1000).coerceAtLeast(0)
    return when {
        seconds < 60 -> "vừa xong"
        seconds < 3600 -> "${seconds / 60} phút trước"
        seconds < 86_400 -> "${seconds / 3600} giờ trước"
        else -> formatDateTime(epochMs)
    }
}
