package com.smartpillbox.app.ui.screens.pillbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartpillbox.app.model.ConfigValidator
import com.smartpillbox.app.model.PillboxConfig
import com.smartpillbox.app.model.PillboxEvent
import com.smartpillbox.app.ui.formatDateTime
import com.smartpillbox.app.viewmodel.PillboxUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class DoseStatus {
    TAKEN,
    MISSED,
    UPCOMING,
    WAITING,
    UNRECORDED
}

private data class TodayDose(
    val index: Int,
    val time: String,
    val scheduledAt: Long,
    val status: DoseStatus,
    val event: PillboxEvent? = null
)

@Composable
fun ProgressScreen(
    ui: PillboxUiState,
    onOpenHistory: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    val config = ui.config ?: PillboxConfig()
    val doses = buildTodayDoses(
        config = config,
        events = ui.events,
        nowMs = ui.nowMs
    )
    val completed = doses.count { it.status == DoseStatus.TAKEN }
    val total = doses.size
    val progress = if (total == 0) 0f else completed.toFloat() / total
    val nextDose = doses.firstOrNull {
        it.status == DoseStatus.UPCOMING || it.status == DoseStatus.WAITING
    } ?: doses.firstOrNull { it.status == DoseStatus.UNRECORDED }

    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Tiến độ hôm nay",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onOpenCalendar) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = "Mở lịch uống thuốc",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Text(
            text = SimpleDateFormat(
                "EEEE, dd/MM/yyyy",
                Locale("vi", "VN")
            ).format(Date(ui.nowMs)).replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale("vi", "VN")) else it.toString()
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.size(88.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "hoàn thành",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (total == 0) {
                        "Chưa có lịch uống"
                    } else {
                        "$completed/$total liều đã xác nhận"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        total == 0 -> "Hãy thiết lập giờ uống trong mục Lịch thuốc."
                        completed == total -> "Bạn đã hoàn thành các liều được lên lịch hôm nay."
                        else -> "Còn ${total - completed} liều chưa được xác nhận."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.tertiary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }

    if (nextDose != null) {
        SectionCard("Liều tiếp theo") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Giờ uống ${nextDose.index}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = doseStatusLabel(nextDose.status),
                        style = MaterialTheme.typography.bodySmall,
                        color = doseStatusColor(nextDose.status)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.large
                ) {
                    Text(
                        text = nextDose.time,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Text(
                text = when (nextDose.status) {
                    DoseStatus.WAITING -> "Đã đến giờ. Đang chờ thiết bị ghi nhận việc lấy thuốc."
                    DoseStatus.UNRECORDED -> "Đã qua giờ uống nhưng chưa có sự kiện xác nhận trên Firebase."
                    else -> "Thời gian uống thuốc được lấy từ cấu hình lịch hiện tại."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    SectionCard("Lịch uống hôm nay") {
        if (doses.isEmpty()) {
            Text(
                text = "Bạn chưa thiết lập giờ uống thuốc. Hãy vào mục Lịch thuốc để thêm lịch.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            doses.forEachIndexed { index, dose ->
                if (index > 0) HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = dose.time,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Giờ uống ${dose.index}",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = dose.event?.let { "Ghi nhận: ${formatDateTime(it.createdAt)}" }
                                ?: doseStatusDescription(dose.status),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = doseStatusLabel(dose.status),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = doseStatusColor(dose.status)
                    )
                }
            }
        }
    }

    SectionCard("Lịch sử sự kiện") {
        Text(
            text = "Xem chi tiết các lần lấy thuốc, cảnh báo và trạng thái thiết bị đã được ghi nhận.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(
            onClick = onOpenHistory,
            modifier = Modifier.fillMaxWidth()
        ) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Default.History,
                contentDescription = null
            )
            Text(
                text = "Mở lịch sử sự kiện",
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

private fun buildTodayDoses(
    config: PillboxConfig,
    events: List<PillboxEvent>,
    nowMs: Long
): List<TodayDose> {
    val schedules = listOf(config.schedule1, config.schedule2)
        .mapIndexedNotNull { index, value ->
            if (value == ConfigValidator.SCHEDULE_OFF ||
                !ConfigValidator.isValidSchedule(value)
            ) {
                null
            } else {
                val parts = value.split(":")
                val hour = parts[0].toInt()
                val minute = parts[1].toInt()
                val calendar = Calendar.getInstance().apply {
                    timeInMillis = nowMs
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                Triple(index + 1, value, calendar.timeInMillis)
            }
        }
        .sortedBy { it.third }

    if (schedules.isEmpty()) return emptyList()

    val todayEvents = events.filter { event ->
        event.createdAt > 0L &&
                isSameLocalDay(event.createdAt, nowMs) &&
                (event.type == "MEDICATION_TAKEN" || event.type == "MISSED_MEDICATION")
    }.sortedByDescending { it.createdAt }

    // Events hiện chưa có scheduleId. Ghép mỗi event với giờ uống gần nhất
    // trong ngày, tối đa 6 giờ chênh lệch và mỗi khung giờ chỉ nhận một event.
    val matchedEvents = mutableMapOf<Int, PillboxEvent>()
    todayEvents.forEach { event ->
        val eventMinute = Calendar.getInstance().apply {
            timeInMillis = event.createdAt
        }.let {
            it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE)
        }

        val nearest = schedules.minByOrNull { slot ->
            val slotCalendar = Calendar.getInstance().apply {
                timeInMillis = slot.third
            }
            val slotMinute =
                slotCalendar.get(Calendar.HOUR_OF_DAY) * 60 +
                        slotCalendar.get(Calendar.MINUTE)
            abs(eventMinute - slotMinute)
        } ?: return@forEach

        val nearestCalendar = Calendar.getInstance().apply {
            timeInMillis = nearest.third
        }
        val nearestMinute =
            nearestCalendar.get(Calendar.HOUR_OF_DAY) * 60 +
                    nearestCalendar.get(Calendar.MINUTE)
        val distance = abs(eventMinute - nearestMinute)

        if (distance <= 6 * 60 && nearest.first !in matchedEvents) {
            matchedEvents[nearest.first] = event
        }
    }

    return schedules.map { (index, time, scheduledAt) ->
        val event = matchedEvents[index]
        val status = when {
            event?.type == "MEDICATION_TAKEN" -> DoseStatus.TAKEN
            event?.type == "MISSED_MEDICATION" -> DoseStatus.MISSED
            nowMs < scheduledAt -> DoseStatus.UPCOMING
            nowMs <= scheduledAt + config.missedTimeoutMin * 60_000L ->
                DoseStatus.WAITING
            else -> DoseStatus.UNRECORDED
        }
        TodayDose(index, time, scheduledAt, status, event)
    }
}

private fun isSameLocalDay(firstMs: Long, secondMs: Long): Boolean {
    val first = Calendar.getInstance().apply { timeInMillis = firstMs }
    val second = Calendar.getInstance().apply { timeInMillis = secondMs }
    return first.get(Calendar.YEAR) == second.get(Calendar.YEAR) &&
            first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR)
}

@Composable
private fun doseStatusLabel(status: DoseStatus): String = when (status) {
    DoseStatus.TAKEN -> "Đã uống"
    DoseStatus.MISSED -> "Bỏ lỡ"
    DoseStatus.UPCOMING -> "Chưa đến giờ"
    DoseStatus.WAITING -> "Đang chờ"
    DoseStatus.UNRECORDED -> "Chưa ghi nhận"
}

@Composable
private fun doseStatusColor(status: DoseStatus): Color = when (status) {
    DoseStatus.TAKEN -> Color(0xFF167447)
    DoseStatus.MISSED -> MaterialTheme.colorScheme.error
    DoseStatus.UPCOMING -> MaterialTheme.colorScheme.onSurfaceVariant
    DoseStatus.WAITING -> Color(0xFF9A6700)
    DoseStatus.UNRECORDED -> Color(0xFF9A6700)
}

private fun doseStatusDescription(status: DoseStatus): String = when (status) {
    DoseStatus.TAKEN -> "Đã có sự kiện xác nhận lấy thuốc"
    DoseStatus.MISSED -> "Firebase ghi nhận sự kiện bỏ lỡ thuốc"
    DoseStatus.UPCOMING -> "Chưa đến giờ uống"
    DoseStatus.WAITING -> "Đã đến giờ, đang chờ xác nhận"
    DoseStatus.UNRECORDED -> "Chưa có sự kiện xác nhận"
}
