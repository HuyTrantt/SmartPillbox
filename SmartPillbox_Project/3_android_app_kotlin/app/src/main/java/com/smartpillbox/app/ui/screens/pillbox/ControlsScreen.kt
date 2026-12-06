
package com.smartpillbox.app.ui.screens.pillbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext

import com.smartpillbox.app.model.DeviceCommand
import com.smartpillbox.app.model.PillboxConfig
import com.smartpillbox.app.notification.NotificationSettingsStore
import com.smartpillbox.app.reminder.MedicationReminderScheduler
import com.smartpillbox.app.viewmodel.PillboxUiState
import com.smartpillbox.app.viewmodel.PillboxViewModel

@Composable
fun ControlsScreen(
    ui: PillboxUiState,
    config: PillboxConfig,
    vm: PillboxViewModel
) {
    ControlsCard(ui, vm)

    // Cài đặt còi và đèn LED của thiết bị
    SettingsCard(config, vm)

    // Cài đặt thông báo trên điện thoại
    NotificationSettingsCard()
}

@Composable
private fun ControlsCard(
    ui: PillboxUiState,
    vm: PillboxViewModel
) {
    val buzzer = ui.telemetry?.buzzerActive == true
    val led = ui.telemetry?.ledActive == true
    val refill = ui.telemetry?.refillMode == true

    SectionCard("Báo động tại hộp") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ControlTile(
                name = "Còi",
                stateText = if (buzzer) "Đang kêu" else "Tắt",
                active = buzzer,
                activeColor = ToneWarn,
                modifier = Modifier.weight(1f)
            ) {
                vm.sendCommand(
                    if (buzzer) DeviceCommand.ACK_ALARM
                    else DeviceCommand.TEST_BUZZER
                )
            }

            ControlTile(
                name = "Đèn LED",
                stateText = if (led) "Đang sáng" else "Tắt",
                active = led,
                activeColor = ToneWarn,
                modifier = Modifier.weight(1f)
            ) {
                vm.sendCommand(
                    if (led) DeviceCommand.ACK_ALARM
                    else DeviceCommand.TEST_LED
                )
            }

            ControlTile(
                name = "Nạp thuốc",
                stateText = if (refill) "Đang bật" else "Tắt",
                active = refill,
                activeColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            ) {
                vm.setRefill(!refill)
            }
        }

        Button(
            onClick = {
                vm.sendCommand(DeviceCommand.ACK_ALARM)
            },
            enabled = buzzer || led,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Tắt cảnh báo")
        }
    }
}

@Composable
private fun ControlTile(
    name: String,
    stateText: String,
    active: Boolean,
    activeColor: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)

    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = if (active) {
            BorderStroke(1.5.dp, activeColor)
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier.padding(
                vertical = 14.dp,
                horizontal = 6.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = name,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = stateText,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) {
                    activeColor
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun SettingsCard(
    config: PillboxConfig,
    vm: PillboxViewModel
) {
    SectionCard("Cho phép báo động") {
        SwitchRow(
            label = "Còi",
            checked = config.buzzerEnabled
        ) { enabled ->
            vm.updateConfig {
                it.copy(buzzerEnabled = enabled)
            }
        }

        SwitchRow(
            label = "Đèn LED",
            checked = config.ledEnabled
        ) { enabled ->
            vm.updateConfig {
                it.copy(ledEnabled = enabled)
            }
        }
    }
}

/**
 * Cài đặt thông báo riêng trên điện thoại.
 *
 * Không thay đổi cấu hình Firebase của thiết bị.
 */
@Composable
private fun NotificationSettingsCard() {
    val context = LocalContext.current.applicationContext

    val settingsStore = remember(context) {
        NotificationSettingsStore(context)
    }

    // Trạng thái nhắc thuốc được lưu bởi MedicationReminderScheduler.
    var medicationReminderEnabled by remember(context) {
        mutableStateOf(
            MedicationReminderScheduler.isEnabled(context)
        )
    }

    // Trạng thái bốn loại cảnh báo được lưu riêng.
    var wrongTimeEnabled by remember(context) {
        mutableStateOf(
            settingsStore.isEnabled(
                NotificationSettingsStore.WRONG_TIME
            )
        )
    }

    var missedMedicationEnabled by remember(context) {
        mutableStateOf(
            settingsStore.isEnabled(
                NotificationSettingsStore.MISSED_MEDICATION
            )
        )
    }

    var lowBatteryEnabled by remember(context) {
        mutableStateOf(
            settingsStore.isEnabled(
                NotificationSettingsStore.LOW_BATTERY
            )
        )
    }

    var deviceOfflineEnabled by remember(context) {
        mutableStateOf(
            settingsStore.isEnabled(
                NotificationSettingsStore.DEVICE_OFFLINE
            )
        )
    }

    SectionCard("Thông báo trên điện thoại") {

        Text(
            text = "Chọn những thông báo bạn muốn nhận trên điện thoại.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SwitchRow(
            label = "Nhắc giờ uống thuốc",
            checked = medicationReminderEnabled
        ) { enabled ->
            medicationReminderEnabled = enabled

            MedicationReminderScheduler.setEnabled(
                context = context,
                enabled = enabled
            )
        }

        SwitchRow(
            label = "Uống sai giờ",
            checked = wrongTimeEnabled
        ) { enabled ->
            wrongTimeEnabled = enabled

            settingsStore.setEnabled(
                NotificationSettingsStore.WRONG_TIME,
                enabled
            )
        }

        SwitchRow(
            label = "Bỏ lỡ liều thuốc",
            checked = missedMedicationEnabled
        ) { enabled ->
            missedMedicationEnabled = enabled

            settingsStore.setEnabled(
                NotificationSettingsStore.MISSED_MEDICATION,
                enabled
            )
        }

        SwitchRow(
            label = "Pin yếu",
            checked = lowBatteryEnabled
        ) { enabled ->
            lowBatteryEnabled = enabled

            settingsStore.setEnabled(
                NotificationSettingsStore.LOW_BATTERY,
                enabled
            )
        }

        SwitchRow(
            label = "Thiết bị ngoại tuyến",
            checked = deviceOfflineEnabled
        ) { enabled ->
            deviceOfflineEnabled = enabled

            settingsStore.setEnabled(
                NotificationSettingsStore.DEVICE_OFFLINE,
                enabled
            )
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f)
        )

        Switch(
            checked = checked,
            onCheckedChange = onChange
        )
    }
}
