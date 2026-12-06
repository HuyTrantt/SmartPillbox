package com.smartpillbox.app.data

import com.smartpillbox.app.model.DeviceCommand
import com.smartpillbox.app.model.DeviceInfo
import com.smartpillbox.app.model.PillboxConfig
import com.smartpillbox.app.model.PillboxEvent
import com.smartpillbox.app.model.PillboxTelemetry
import kotlinx.coroutines.flow.Flow

interface PillboxRepository {

    fun observeConnection(): Flow<Boolean>

    fun observeTelemetry(deviceId: String): Flow<PillboxTelemetry?>

    fun observeConfig(deviceId: String): Flow<PillboxConfig?>

    fun observeEvents(
        deviceId: String,
        limit: Int = 500
    ): Flow<List<PillboxEvent>>

    suspend fun updateConfig(
        deviceId: String,
        config: PillboxConfig
    )

    suspend fun sendCommand(
        deviceId: String,
        command: DeviceCommand
    )

    // Quản lý danh sách thiết bị
    fun observeDevices(uid: String): Flow<List<DeviceInfo>>

    // Tạo thiết bị chỉ tồn tại trên app và Firebase
    suspend fun createAppOnlyDevice(
        uid: String,
        deviceName: String
    ): String

    // Liên kết thiết bị vật lý đã tồn tại với tài khoản
    suspend fun ensureExistingDeviceLinked(
        uid: String,
        deviceId: String
    )
}