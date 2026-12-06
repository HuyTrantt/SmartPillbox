package com.smartpillbox.app.ui.screens.pillbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartpillbox.app.model.ConfigValidator
import com.smartpillbox.app.model.PillboxConfig
import com.smartpillbox.app.ui.confirmModeDescriptions
import com.smartpillbox.app.viewmodel.PillboxViewModel
import androidx.compose.foundation.layout.heightIn

private const val TIMEOUT_STEP_MIN = 1

private val HourOptions = listOf("--") + (0..23).map { "%02d".format(it) }
private val MinuteOptions = (0..59).map { "%02d".format(it) }

@Composable
fun ScheduleScreen(
    config: PillboxConfig,
    vm: PillboxViewModel
) {
    ScheduleCard(config, vm)
}

@Composable
private fun ScheduleCard(
    config: PillboxConfig,
    vm: PillboxViewModel
) {
    SectionCard("Lịch uống thuốc") {
        ScheduleRow(
            title = "Giờ uống 1",
            subtitle = "Chọn \"--\" để tắt nhắc",
            value = config.schedule1
        ) { value ->
            vm.updateConfig { it.copy(schedule1 = value) }
        }

        HorizontalDivider()

        ScheduleRow(
            title = "Giờ uống 2",
            subtitle = "Giờ thứ hai trong ngày",
            value = config.schedule2
        ) { value ->
            vm.updateConfig { it.copy(schedule2 = value) }
        }

        HorizontalDivider()

        Text(
            text = "Chờ trước khi báo chưa lấy",
            fontWeight = FontWeight.SemiBold
        )

        Text(
            text = "Tính từ giờ uống thuốc",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            OutlinedButton(
                onClick = {
                    vm.updateConfig {
                        it.copy(
                            missedTimeoutMin = ConfigValidator.clampTimeout(
                                it.missedTimeoutMin - TIMEOUT_STEP_MIN
                            )
                        )
                    }
                },
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Text("−")
            }

            Text(
                text = "${config.missedTimeoutMin} phút",
                modifier = Modifier.padding(horizontal = 16.dp),
                fontWeight = FontWeight.Bold
            )

            OutlinedButton(
                onClick = {
                    vm.updateConfig {
                        it.copy(
                            missedTimeoutMin = ConfigValidator.clampTimeout(
                                it.missedTimeoutMin + TIMEOUT_STEP_MIN
                            )
                        )
                    }
                },
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Text("+")
            }
        }

        HorizontalDivider()

        Text(
            text = "Cách xác nhận lấy thuốc",
            fontWeight = FontWeight.SemiBold
        )

        ModeButton(
            text = "Cảm biến chạm",
            selected = config.confirmMode == 0,
            modifier = Modifier.fillMaxWidth()
        ) {
            vm.updateConfig { it.copy(confirmMode = 0) }
        }

        ModeButton(
            text = "Mở và đóng nắp",
            selected = config.confirmMode == 1,
            modifier = Modifier.fillMaxWidth()
        ) {
            vm.updateConfig { it.copy(confirmMode = 1) }
        }

        Text(
            text = confirmModeDescriptions[if (config.confirmMode == 1) 1 else 0],
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ModeButton(
    text: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    if (selected) {
        Button(onClick = onClick, modifier = modifier) {
            Text(text)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier) {
            Text(text)
        }
    }
}


@Composable
private fun ScheduleRow(
    title: String,
    subtitle: String,
    value: String,
    onChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        TimeSelector(
            value = value,
            onChange = onChange
        )
    }
}


@Composable
private fun TimeSelector(
    value: String,
    onChange: (String) -> Unit
) {
    val parts = value.split(":")
    val hour = parts.getOrNull(0)?.takeIf { it.isNotEmpty() } ?: "--"
    val minute = parts.getOrNull(1)?.takeIf { it != "--" && it.isNotEmpty() } ?: "00"
    val disabled = hour == "--"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DropdownField(
            current = hour,
            options = HourOptions
        ) { selectedHour ->
            onChange(
                if (selectedHour == "--") ConfigValidator.SCHEDULE_OFF
                else "$selectedHour:$minute"
            )
        }

        Text(":")

        DropdownField(
            current = if (disabled) "--" else minute,
            options = MinuteOptions,
            enabled = !disabled
        ) { selectedMinute ->
            onChange("$hour:$selectedMinute")
        }
    }
}


@Composable
private fun DropdownField(
    current: String,
    options: List<String>,
    enabled: Boolean = true,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled,
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            Text(current)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 192.dp)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}
