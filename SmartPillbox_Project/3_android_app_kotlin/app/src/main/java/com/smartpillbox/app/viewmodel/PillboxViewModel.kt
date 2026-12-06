
package com.smartpillbox.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartpillbox.app.data.PillboxRepository
import com.smartpillbox.app.model.ConfigValidator
import com.smartpillbox.app.model.DeviceCommand
import com.smartpillbox.app.model.PillboxConfig
import com.smartpillbox.app.model.PillboxEvent
import com.smartpillbox.app.model.PillboxTelemetry
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/** Hộp được coi là offline nếu quá chừng này mà không có lastSeenAt mới. */
const val ONLINE_TIMEOUT_MS = 2 * 60 * 1000L

data class PillboxUiState(
    /** null = thiết bị chưa gửi dữ liệu nào (SW01). */
    val telemetry: PillboxTelemetry? = null,
    val config: PillboxConfig? = null,
    val events: List<PillboxEvent> = emptyList(),
    /** Kết nối từ app tới Firebase (SW09). */
    val connected: Boolean = true,
    val nowMs: Long = System.currentTimeMillis(),
    val loading: Boolean = true,
    val error: String? = null
) {
    /** Online dựa trên lastSeenAt, không tin cờ do thiết bị tự ghi. */
    val deviceOnline: Boolean
        get() {
            val seen = telemetry?.lastSeenAt ?: 0L
            return seen > 0 && nowMs - seen <= ONLINE_TIMEOUT_MS
        }
}

class PillboxViewModel(
    private val repository: PillboxRepository,
    private val deviceId: String,
    private val onNewEvent: (PillboxEvent) -> Unit = {}
) : ViewModel() {

    private val _uiState = MutableStateFlow(PillboxUiState())
    val uiState: StateFlow<PillboxUiState> = _uiState

    private val startMs = System.currentTimeMillis()
    private val notified = mutableSetOf<String>()
    private var offlineNotified = false
    private var lowBatteryNotified = false
    private val lowBatteryPercent = 20

    init {
        // Cập nhật đồng hồ nội bộ mỗi 5 giây.
        // Giúp kiểm tra trạng thái Online/Offline và thời gian hoạt động.
        viewModelScope.launch {
            while (true) {
                _uiState.update {
                    it.copy(
                        nowMs = System.currentTimeMillis()
                    )
                }
                delay(5_000L.milliseconds)
            }
        }

        collect(repository.observeTelemetry(deviceId)) {
            copy(telemetry = it, loading = false)
        }

        collect(repository.observeConfig(deviceId)) {
            copy(config = it)
        }

        // Lắng nghe sự kiện Firebase và cập nhật lịch sử.
        // Không thông báo lại các sự kiện đã tồn tại lúc mở ứng dụng.
        viewModelScope.launch {
            var initialSnapshotReceived = false
            val knownEventIds = mutableSetOf<String>()

            repository.observeEvents(deviceId)
                .catch { e ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            error = e.message ?: "Lỗi đọc dữ liệu sự kiện"
                        )
                    }
                }
                .collect { events ->

                    if (!initialSnapshotReceived) {
                        // Ghi nhận các sự kiện cũ.
                        knownEventIds.addAll(
                            events.map { it.id }.filter { it.isNotBlank() }
                        )
                        initialSnapshotReceived = true

                    } else {
                        // Chỉ phát thông báo cho sự kiện mới.
                        val newEvents = events.filter { event ->
                            event.id.isNotBlank() &&
                                    knownEventIds.add(event.id)
                        }

                        newEvents.forEach { event ->
                            onNewEvent(event)
                        }
                    }

                    // Luôn cập nhật danh sách lịch sử.
                    _uiState.update {
                        it.copy(events = events)
                    }
                }
        }

        collect(repository.observeConnection()) {
            copy(connected = it)
        }

        viewModelScope.launch {
            _uiState.collect { ui ->
                val t = ui.telemetry ?: return@collect

                // Bỏ qua khoảng 20 giây đầu sau khi mở ứng dụng.
                if (ui.nowMs - startMs < 20_000) {
                    return@collect
                }

                // Kiểm tra mất kết nối quá 2 phút.
                if (t.lastSeenAt > 0) {
                    if (!ui.deviceOnline && !offlineNotified) {
                        offlineNotified = true

                        onNewEvent(
                            PillboxEvent(
                                id = "local-offline-${ui.nowMs}",
                                type = "DEVICE_OFFLINE",
                                message = "Hộp thuốc đã mất kết nối quá 2 phút",
                                createdAt = ui.nowMs
                            )
                        )

                    } else if (ui.deviceOnline) {
                        offlineNotified = false
                    }
                }

                // Kiểm tra pin yếu dưới 20%.
                if (t.batteryPercent != null) {
                    val battery = t.batteryPercent

                    if (battery < lowBatteryPercent && !lowBatteryNotified) {
                        lowBatteryNotified = true

                        onNewEvent(
                            PillboxEvent(
                                id = "local-battery-${ui.nowMs}",
                                type = "LOW_BATTERY",
                                message = "Pin còn $battery%",
                                createdAt = ui.nowMs
                            )
                        )

                    } else if (battery >= 25) {
                        lowBatteryNotified = false
                    }
                }
            }
        }
    }

    private fun <T> collect(
        flow: kotlinx.coroutines.flow.Flow<T>,
        reduce: PillboxUiState.(T) -> PillboxUiState
    ) {
        viewModelScope.launch {
            flow
                .catch { e ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            error = e.message ?: "Lỗi đọc dữ liệu"
                        )
                    }
                }
                .collect { value ->
                    _uiState.update {
                        it.reduce(value)
                    }
                }
        }
    }

    /** Áp dụng thay đổi lên cấu hình hiện tại, kiểm tra hợp lệ rồi ghi. */
    fun updateConfig(change: (PillboxConfig) -> PillboxConfig) {
        val next = change(
            _uiState.value.config ?: PillboxConfig()
        )

        val problem = ConfigValidator.validate(next)

        if (problem != null) {
            _uiState.update {
                it.copy(error = problem)
            }
            return
        }

        viewModelScope.launch {
            runCatching {
                repository.updateConfig(deviceId, next)
            }.onFailure { e ->
                _uiState.update {
                    it.copy(error = e.message ?: "Không lưu được cấu hình")
                }
            }
        }
    }

    fun setRefill(on: Boolean) =
        updateConfig { it.copy(refillMode = on) }

    fun sendCommand(command: DeviceCommand) {
        viewModelScope.launch {
            runCatching {
                repository.sendCommand(deviceId, command)
            }.onFailure { e ->
                _uiState.update {
                    it.copy(error = e.message ?: "Không gửi được lệnh")
                }
            }
        }
    }

    fun clearError() =
        _uiState.update { it.copy(error = null) }
}

class PillboxViewModelFactory(
    private val repository: PillboxRepository,
    private val deviceId: String,
    private val onNewEvent: (PillboxEvent) -> Unit = {}
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T =
        PillboxViewModel(
            repository,
            deviceId,
            onNewEvent
        ) as T
}
