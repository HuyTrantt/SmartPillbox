
package com.smartpillbox.app.ui.screens.pillbox

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartpillbox.app.ui.describeState
import com.smartpillbox.app.ui.formatDateTime
import com.smartpillbox.app.ui.formatRelative
import com.smartpillbox.app.ui.screens.PillboxVisualization
import com.smartpillbox.app.ui.screens.PillboxVisualizationData
import com.smartpillbox.app.viewmodel.PillboxUiState
import kotlinx.coroutines.delay
import com.smartpillbox.app.model.ConfigValidator
import com.smartpillbox.app.model.PillboxEvent
import java.util.Calendar

private data class DoseClock(
    val targetAtMs: Long?,
    val isPending: Boolean,
    val isMissed: Boolean,
    val reminderAtMs: Long? = null
)

/**
 * Tìm liều chưa được xác nhận đã lấy.
 * Chỉ kết thúc liều khi có sự kiện MEDICATION_TAKEN
 * xảy ra sau sự kiện MEDICINE_REMINDER.
 */
private fun resolveDoseClock(ui: PillboxUiState): DoseClock {
    val nowMs = ui.nowMs
    val timeoutMs =
        (ui.config?.missedTimeoutMin ?: 30) * 60_000L

    var pendingReminder: PillboxEvent? = null

    ui.events
        .filter { it.createdAt > 0L }
        .sortedBy { it.createdAt }
        .forEach { event ->
            when (event.type) {
                "MEDICINE_REMINDER" -> {
                    // Không ghi đè liều vẫn chưa được xác nhận.
                    if (pendingReminder == null) {
                        pendingReminder = event
                    }
                }

                "MEDICATION_TAKEN" -> {
                    val reminder = pendingReminder

                    if (reminder != null &&
                        event.createdAt >= reminder.createdAt
                    ) {
                        pendingReminder = null
                    }
                }
            }
        }

    // Dùng telemetry làm dự phòng nếu sự kiện lấy thuốc
    // đã được ghi nhận nhưng danh sách sự kiện chưa cập nhật.
    val lastTakenAt = ui.telemetry?.lastTakenAt ?: 0L

    if (pendingReminder != null &&
        lastTakenAt > (pendingReminder?.createdAt ?: 0L)
    ) {
        pendingReminder = null
    }

    // Còn liều chưa lấy: giữ nguyên liều này.
    if (pendingReminder != null) {
        val reminderAt = pendingReminder!!.createdAt
        val timeoutAt = reminderAt + timeoutMs

        return DoseClock(
            targetAtMs = timeoutAt,
            isPending = true,
            isMissed = nowMs >= timeoutAt ||
                    ui.telemetry?.state == "MISSED",
            reminderAtMs = reminderAt
        )
    }

    // Không còn liều chờ: tính lần uống tiếp theo.
    val config = ui.config ?: return DoseClock(
        targetAtMs = null,
        isPending = false,
        isMissed = false
    )

    val nextDose = calculateNextDoseAtMs(
        schedule1 = config.schedule1,
        schedule2 = config.schedule2,
        nowMs = nowMs
    )

    return DoseClock(
        targetAtMs = nextDose,
        isPending = false,
        isMissed = false
    )
}

private fun calculateNextDoseAtMs(
    schedule1: String,
    schedule2: String,
    nowMs: Long
): Long? {
    val schedules = listOf(schedule1, schedule2)
        .filter {
            it != "--:--" &&
                    ConfigValidator.isValidSchedule(it)
        }

    if (schedules.isEmpty()) return null

    return schedules.map { schedule ->
        val parts = schedule.split(":")
        val hour = parts[0].toInt()
        val minute = parts[1].toInt()

        Calendar.getInstance().apply {
            timeInMillis = nowMs

            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            if (timeInMillis <= nowMs) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis
    }.minOrNull()
}

@Composable
fun OverviewScreen(
    ui: PillboxUiState,
    deviceId: String,
) {
    val doseClock = resolveDoseClock(ui)

    HeaderCard(
        ui = ui,
        deviceId = deviceId,
        doseClock = doseClock
    )

    StatusCard(ui)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White
    ) {
        PillboxVisualization(
            data = PillboxVisualizationData(
                state = when (ui.telemetry?.state) {
                    "WAITING" -> "WAITING_MEDICATION"
                    "TAKEN" -> "MEDICATION_TAKEN"
                    "MISSED" -> "MISSED_MEDICATION"
                    "REFILL" -> "REFILL_MODE"
                    else -> ui.telemetry?.state ?: "NORMAL"
                },
                lidOpen = ui.telemetry?.lidOpen == true,
                touch = ui.telemetry?.touchActive == true,
                refill = ui.telemetry?.refillMode == true,
                led = ui.telemetry?.ledActive == true,
                buzzer = ui.telemetry?.buzzerActive == true,
                theme = "light"
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
        )
    }

    LastTakenCard(ui)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeaderCard(
    ui: PillboxUiState,
    deviceId: String,
    doseClock: DoseClock
) {
    val t = ui.telemetry

    SectionCard {
        // Thông tin thiết bị và đồng hồ nằm cùng một hàng.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Smart Pillbox",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = if (t != null && t.lastSeenAt > 0) {
                        "Cập nhật ${formatRelative(ui.nowMs, t.lastSeenAt)}"
                    } else {
                        "Mã: $deviceId"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when {
                        t == null -> Chip("Chưa có dữ liệu", ToneNone)
                        ui.deviceOnline -> Chip("Online", ToneOk)
                        else -> Chip("Offline", ToneBad)
                    }

                    t?.batteryPercent?.let { p ->
                        Chip(
                            text = "Pin $p%",
                            dot = when {
                                p < 20 -> ToneBad
                                p < 40 -> ToneWarn
                                else -> ToneOk
                            }
                        )
                    }

                    if (t != null && !t.timeSynced) {
                        Chip("Chưa đồng bộ giờ", ToneWarn)
                    }
                }
            }

            // Đồng hồ đếm ngược bên phải thẻ thiết bị.
            NextDoseCountdown(
                doseClock = doseClock,
                modifier = Modifier.width(116.dp)
            )
        }
    }
}

@Composable
private fun NextDoseCountdown(
    doseClock: DoseClock,
    modifier: Modifier = Modifier
) {
    val targetMs = doseClock.targetAtMs

    val remainingMs by produceState(
        initialValue = targetMs
            ?.let {
                (it - System.currentTimeMillis()).coerceAtLeast(0L)
            } ?: 0L,
        key1 = targetMs
    ) {
        if (targetMs == null) {
            value = 0L
            return@produceState
        }

        while (true) {
            val remaining = (
                    targetMs - System.currentTimeMillis()
                    ).coerceAtLeast(0L)

            value = remaining

            if (remaining == 0L) break

            delay(1_000L)
        }
    }

    val totalSeconds = remainingMs / 1_000L +
            if (remainingMs % 1_000L > 0L) 1L else 0L

    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L

    val countdown = "%02d:%02d:%02d".format(
        hours,
        minutes,
        seconds
    )

    val isRed = doseClock.isPending

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (isRed) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        contentColor = if (isRed) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        }
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 8.dp,
                vertical = 12.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = if (isRed) {
                    "CHỜ LẤY THUỐC"
                } else {
                    "LẦN UỐNG TIẾP"
                },
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = when {
                    targetMs == null -> "--:--:--"
                    doseClock.isMissed -> "00:00:00"
                    else -> countdown
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            Text(
                text = when {
                    targetMs == null -> "Chưa có lịch"
                    doseClock.isMissed -> "Chưa lấy thuốc"
                    isRed -> "Đang chờ xác nhận"
                    else -> formatDateTime(targetMs)
                },
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StatusCard(ui: PillboxUiState) {
    val t = ui.telemetry
    val info = describeState(t?.state ?: "NORMAL")

    val tone = when (t?.state) {
        null -> ToneNone
        "WAITING" -> ToneWarn
        "MISSED" -> ToneBad
        "REFILL" -> MaterialTheme.colorScheme.primary
        else -> ToneOk
    }

    SectionCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(tone)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (t == null) "Chưa kết nối" else info.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                val sub = when {
                    t == null -> "Đang chờ dữ liệu từ hộp thuốc"
                    t.state == "TAKEN" && t.lastTakenAt != null ->
                        "Lúc ${formatDateTime(t.lastTakenAt)}"
                    else -> info.sub
                }

                if (sub.isNotEmpty()) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}