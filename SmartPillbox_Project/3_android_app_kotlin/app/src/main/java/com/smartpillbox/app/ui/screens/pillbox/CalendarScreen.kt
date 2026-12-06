package com.smartpillbox.app.ui.screens.pillbox

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartpillbox.app.model.PillboxEvent
import com.smartpillbox.app.viewmodel.PillboxUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class DayMark {
    TAKEN,
    MISSED
}

private data class CalendarEventRecord(
    val event: PillboxEvent,
    val isMissed: Boolean
)

@Composable
fun CalendarScreen(ui: PillboxUiState) {

    val todayStart = remember(ui.nowMs) {
        startOfDay(ui.nowMs)
    }

    var selectedDateMs by rememberSaveable {
        mutableStateOf(todayStart)
    }

    var visibleMonthMs by rememberSaveable {
        mutableStateOf(startOfMonth(ui.nowMs))
    }

    // Chỉ sử dụng dữ liệu sự kiện Firebase.
    // Không sử dụng giờ uống hiện tại để đánh giá lịch sử.
    val recordsByDay = remember(ui.events) {
        buildCalendarRecords(ui.events)
    }

    val selectedKey = dateKey(selectedDateMs)
    val selectedRecords = recordsByDay[selectedKey].orEmpty()

    // =========================
    // LỊCH THÁNG
    // =========================

    SectionCard {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            Text(
                text = "Lịch uống thuốc",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Chuyển tháng
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Tháng trước",
                    modifier = Modifier
                        .size(36.dp)
                        .clickable {
                            visibleMonthMs = shiftMonth(
                                visibleMonthMs,
                                -1
                            )

                            selectedDateMs = visibleMonthMs
                        }
                )

                Text(
                    text = SimpleDateFormat(
                        "MMMM yyyy",
                        Locale("vi", "VN")
                    )
                        .format(Date(visibleMonthMs))
                        .replaceFirstChar {
                            it.titlecase(Locale("vi", "VN"))
                        },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Tháng sau",
                    modifier = Modifier
                        .size(36.dp)
                        .clickable {
                            visibleMonthMs = shiftMonth(
                                visibleMonthMs,
                                1
                            )

                            selectedDateMs = visibleMonthMs
                        }
                )
            }

            // Thứ trong tuần
            val weekdays = listOf(
                "T2", "T3", "T4", "T5", "T6", "T7", "CN"
            )

            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                weekdays.forEach { day ->
                    Text(
                        text = day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Các ngày trong tháng
            monthCells(visibleMonthMs)
                .chunked(7)
                .forEach { week ->

                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        week.forEach { dayMs ->

                            if (dayMs == null) {

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .size(42.dp)
                                )

                            } else {

                                val key = dateKey(dayMs)

                                val dayRecords =
                                    recordsByDay[key].orEmpty()

                                // Xác định màu theo sự kiện của ngày đó
                                val mark = when {
                                    dayRecords.any {
                                        it.isMissed
                                    } -> DayMark.MISSED

                                    dayRecords.any {
                                        !it.isMissed
                                    } -> DayMark.TAKEN

                                    else -> null
                                }

                                val selected = key == selectedKey

                                val dayNumber =
                                    Calendar.getInstance().apply {
                                        timeInMillis = dayMs
                                    }.get(Calendar.DAY_OF_MONTH)

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 2.dp),
                                    horizontalAlignment =
                                        Alignment.CenterHorizontally,
                                    verticalArrangement =
                                        Arrangement.spacedBy(3.dp)
                                ) {

                                    Surface(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clickable {
                                                selectedDateMs =
                                                    startOfDay(dayMs)
                                            },
                                        shape = CircleShape,
                                        color = when {
                                            selected ->
                                                MaterialTheme.colorScheme.primary

                                            mark == DayMark.MISSED ->
                                                Color(0xFFFFE3E0)

                                            mark == DayMark.TAKEN ->
                                                Color(0xFFDDF4E7)

                                            else ->
                                                Color.Transparent
                                        }
                                    ) {

                                        Box(
                                            contentAlignment =
                                                Alignment.Center
                                        ) {

                                            Text(
                                                text = dayNumber.toString(),
                                                color = when {
                                                    selected ->
                                                        MaterialTheme.colorScheme.onPrimary

                                                    mark == DayMark.MISSED ->
                                                        Color(0xFFB3261E)

                                                    mark == DayMark.TAKEN ->
                                                        Color(0xFF167447)

                                                    else ->
                                                        MaterialTheme.colorScheme.onSurface
                                                },
                                                fontWeight =
                                                    if (selected) {
                                                        FontWeight.Bold
                                                    } else {
                                                        FontWeight.Normal
                                                    }
                                            )
                                        }
                                    }

                                    // Dấu chấm trạng thái
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .background(
                                                color = when (mark) {
                                                    DayMark.TAKEN ->
                                                        Color(0xFF167447)

                                                    DayMark.MISSED ->
                                                        Color(0xFFB3261E)

                                                    null ->
                                                        Color.Transparent
                                                },
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                }

            // Chú thích
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                LegendDot(
                    color = Color(0xFF167447),
                    label = "Đã ghi nhận uống"
                )

                LegendDot(
                    color = Color(0xFFB3261E),
                    label = "Bỏ lỡ"
                )
            }
        }
    }

    // =========================
    // CHI TIẾT NGÀY ĐƯỢC CHỌN
    // =========================

    SectionCard(
        "Ngày ${
            SimpleDateFormat(
                "dd/MM/yyyy",
                Locale("vi", "VN")
            ).format(Date(selectedDateMs))
        }"
    ) {

        if (selectedRecords.isEmpty()) {

            Text(
                text = "Chưa có sự kiện uống thuốc được ghi nhận trong ngày này.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )

        } else {

            selectedRecords
                .sortedBy { it.event.createdAt }
                .forEach { record ->

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement =
                                Arrangement.spacedBy(2.dp)
                        ) {

                            Text(
                                text = if (record.isMissed) {
                                    "Sự kiện bỏ lỡ thuốc"
                                } else {
                                    "Sự kiện lấy thuốc"
                                },
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                text = SimpleDateFormat(
                                    "HH:mm",
                                    Locale.getDefault()
                                ).format(
                                    Date(record.event.createdAt)
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )

                            if (record.event.message.isNotBlank()) {

                                Text(
                                    text = record.event.message,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Text(
                            text = if (record.isMissed) {
                                "Bỏ lỡ"
                            } else {
                                "Đã uống"
                            },
                            color = if (record.isMissed) {
                                Color(0xFFB3261E)
                            } else {
                                Color(0xFF167447)
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
        }
    }
}

// =========================
// CHÚ THÍCH MÀU
// =========================

@Composable
private fun LegendDot(
    color: Color,
    label: String
) {

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {

        Box(
            modifier = Modifier
                .size(9.dp)
                .background(
                    color = color,
                    shape = CircleShape
                )
        )

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

// =========================
// XỬ LÝ SỰ KIỆN LỊCH SỬ
// =========================

private fun buildCalendarRecords(
    events: List<PillboxEvent>
): Map<String, List<CalendarEventRecord>> {

    val result =
        mutableMapOf<String, MutableList<CalendarEventRecord>>()

    events.asSequence()

        // Chỉ lấy sự kiện có thời gian hợp lệ
        // và thuộc hai loại cần hiển thị.
        .filter {
            it.createdAt > 0L &&
                    (
                            it.type == "MEDICATION_TAKEN" ||
                                    it.type == "MISSED_MEDICATION"
                            )
        }

        .sortedBy { it.createdAt }

        .forEach { event ->

            val key = dateKey(event.createdAt)

            result.getOrPut(key) {
                mutableListOf()
            }.add(
                CalendarEventRecord(
                    event = event,
                    isMissed =
                        event.type == "MISSED_MEDICATION"
                )
            )
        }

    return result
}

// =========================
// TẠO CÁC NGÀY TRONG THÁNG
// =========================

private fun monthCells(
    monthMs: Long
): List<Long?> {

    val first = Calendar.getInstance().apply {
        timeInMillis = monthMs
        set(Calendar.DAY_OF_MONTH, 1)
    }

    val daysInMonth =
        first.getActualMaximum(Calendar.DAY_OF_MONTH)

    val mondayBasedOffset =
        (first.get(Calendar.DAY_OF_WEEK) + 5) % 7

    val cells = MutableList<Long?>(42) {
        null
    }

    for (day in 1..daysInMonth) {

        val date = (first.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, day)
        }

        cells[mondayBasedOffset + day - 1] =
            startOfDay(date.timeInMillis)
    }

    return cells
}

// =========================
// XỬ LÝ NGÀY VÀ THÁNG
// =========================

private fun startOfDay(
    timeMs: Long
): Long {

    return Calendar.getInstance().apply {
        timeInMillis = timeMs

        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)

    }.timeInMillis
}

private fun startOfMonth(
    timeMs: Long
): Long {

    return Calendar.getInstance().apply {
        timeInMillis = timeMs

        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)

    }.timeInMillis
}

private fun shiftMonth(
    timeMs: Long,
    amount: Int
): Long {

    return Calendar.getInstance().apply {
        timeInMillis = timeMs
        add(Calendar.MONTH, amount)
    }.timeInMillis
}

// =========================
// KHÓA NGÀY ĐỂ NHÓM SỰ KIỆN
// =========================

private fun dateKey(
    timeMs: Long
): String {

    return SimpleDateFormat(
        "yyyyMMdd",
        Locale.getDefault()
    ).format(Date(timeMs))
}
