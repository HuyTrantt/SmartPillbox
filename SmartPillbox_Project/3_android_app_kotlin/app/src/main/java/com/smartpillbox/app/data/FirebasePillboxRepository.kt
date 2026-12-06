package com.smartpillbox.app.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Query
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.smartpillbox.app.model.DeviceCommand
import com.smartpillbox.app.model.PillboxConfig
import com.smartpillbox.app.model.PillboxEvent
import com.smartpillbox.app.model.PillboxTelemetry
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import com.google.firebase.auth.FirebaseAuth
import com.smartpillbox.app.model.DeviceInfo


/**
 * Cài đặt thật dùng Firebase Realtime Database (xem docs/firebase-data-contract.md).
 * Đọc dữ liệu bằng tay thay vì getValue(Class) để chịu được thiếu trường hoặc sai kiểu.
 */
class FirebasePillboxRepository(
    private val db: FirebaseDatabase = FirebaseDatabase.getInstance()
) : PillboxRepository {

    private fun deviceRef(deviceId: String, path: String): DatabaseReference =
        db.getReference("devices/$deviceId/$path")


    private fun <T> Query.observe(map: (DataSnapshot) -> T): Flow<T> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(map(snapshot))
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        addValueEventListener(listener)
        awaitClose { removeEventListener(listener) }
    }

    override fun observeConnection(): Flow<Boolean> =
        db.getReference(".info/connected").observe { it.getValue(Boolean::class.java) ?: false }

    override fun observeTelemetry(deviceId: String): Flow<PillboxTelemetry?> =
        deviceRef(deviceId, "telemetry").observe { snapshot ->
            if (snapshot.exists()) snapshot.toTelemetry() else null
        }

    override fun observeConfig(deviceId: String): Flow<PillboxConfig?> =
        deviceRef(deviceId, "config").observe { snapshot ->
            if (snapshot.exists()) snapshot.toConfig() else null
        }

    override fun observeEvents(deviceId: String, limit: Int): Flow<List<PillboxEvent>> =
        deviceRef(deviceId, "events").orderByChild("createdAt").limitToLast(limit).observe { snapshot ->
            snapshot.children.map { it.toEvent() }.sortedByDescending { it.createdAt }
        }

    override suspend fun updateConfig(deviceId: String, config: PillboxConfig) {
        val updates: Map<String, Any> = mapOf(
            "schedule1" to config.schedule1,
            "schedule2" to config.schedule2,
            "missedTimeoutMin" to config.missedTimeoutMin,
            "confirmMode" to config.confirmMode,
            "buzzerEnabled" to config.buzzerEnabled,
            "ledEnabled" to config.ledEnabled,
            "refillMode" to config.refillMode,
            "updatedAt" to ServerValue.TIMESTAMP,
            "revision" to ServerValue.increment(1)
        )
        deviceRef(deviceId, "config").updateChildren(updates).await()
    }

    override suspend fun sendCommand(deviceId: String, command: DeviceCommand) {
        deviceRef(deviceId, "commands/${command.key}").setValue(ServerValue.TIMESTAMP).await()
    }
    override fun observeDevices(uid: String): Flow<List<DeviceInfo>> =
        db.getReference("users/$uid/devices").observe { snapshot ->

            snapshot.children.mapNotNull { child ->
                val id = child.key ?: return@mapNotNull null

                DeviceInfo(
                    id = id,
                    name = child.child("deviceName")
                        .getValue(String::class.java) ?: "Smart Pillbox",
                    connectionType = child.child("connectionType")
                        .getValue(String::class.java) ?: "APP_ONLY",
                    createdAt = (child.child("createdAt").value as? Number)
                        ?.toLong() ?: 0L
                )
            }.sortedByDescending { it.createdAt }
        }

    override suspend fun createAppOnlyDevice(
        uid: String,
        deviceName: String
    ): String {

        require(uid.isNotBlank()) {
            "Tài khoản chưa đăng nhập"
        }

        val name = deviceName.trim()

        require(name.isNotBlank()) {
            "Tên thiết bị không được để trống"
        }

        val deviceRef = db.getReference("devices").push()

        val deviceId = deviceRef.key
            ?: throw IllegalStateException("Không tạo được Device ID")

        val now = System.currentTimeMillis()

        val defaultConfig = mapOf(
            "schedule1" to "08:00",
            "schedule2" to "--:--",
            "missedTimeoutMin" to 30,
            "confirmMode" to 0,
            "buzzerEnabled" to true,
            "ledEnabled" to true,
            "refillMode" to false,
            "revision" to 0,
            "updatedAt" to now
        )

        val metadata = mapOf(
            "ownerUid" to uid,
            "deviceName" to name,
            "connectionType" to "APP_ONLY",
            "createdAt" to now,
            "schemaVersion" to 1
        )

        val userDevice = mapOf(
            "deviceName" to name,
            "connectionType" to "APP_ONLY",
            "createdAt" to now
        )

        // Bước 1: Tạo metadata trước
        db.getReference("devices/$deviceId/meta")
            .setValue(metadata)
            .await()

        // Bước 2: Tạo config sau khi metadata đã tồn tại
        db.getReference("devices/$deviceId/config")
            .setValue(defaultConfig)
            .await()

        // Bước 3: Thêm thiết bị vào danh sách tài khoản
        db.getReference("users/$uid/devices/$deviceId")
            .setValue(userDevice)
            .await()

        return deviceId
    }

    override suspend fun ensureExistingDeviceLinked(
        uid: String,
        deviceId: String
    ) {
        require(uid.isNotBlank())
        require(deviceId.isNotBlank())

        val meta = db.getReference("devices/$deviceId/meta")
            .get()
            .await()

        if (!meta.exists()) {
            throw IllegalStateException("Thiết bị không tồn tại trên Firebase")
        }

        val ownerUid = meta.child("ownerUid")
            .getValue(String::class.java)

        if (ownerUid != uid) {
            throw SecurityException("Bạn không có quyền quản lý thiết bị này")
        }

        val deviceName = meta.child("deviceName")
            .getValue(String::class.java) ?: "Smart Pillbox"

        val connectionType = meta.child("connectionType")
            .getValue(String::class.java) ?: "ESP32"

        val createdAt = (meta.child("createdAt").value as? Number)
            ?.toLong() ?: 0L

        val userDevice = mapOf(
            "deviceName" to deviceName,
            "connectionType" to connectionType,
            "createdAt" to createdAt
        )

        db.getReference("users/$uid/devices/$deviceId")
            .setValue(userDevice)
            .await()
    }

}

private fun DataSnapshot.string(key: String): String? = child(key).value as? String
private fun DataSnapshot.bool(key: String): Boolean? = child(key).value as? Boolean
private fun DataSnapshot.long(key: String): Long? = (child(key).value as? Number)?.toLong()
private fun DataSnapshot.double(key: String): Double? = (child(key).value as? Number)?.toDouble()

internal fun DataSnapshot.toTelemetry(): PillboxTelemetry = PillboxTelemetry(
    state = string("state") ?: "NORMAL",
    lidOpen = bool("lidOpen") ?: false,
    touchActive = bool("touchActive") ?: false,
    refillMode = bool("refillMode") ?: false,
    buzzerActive = bool("buzzerActive") ?: false,
    ledActive = bool("ledActive") ?: false,
    batteryPercent = long("batteryPercent")?.toInt(),
    batteryVoltage = double("batteryVoltage"),
    wifiRssi = long("wifiRssi")?.toInt(),
    lastTakenAt = long("lastTakenAt"),
    lastSeenAt = long("lastSeenAt") ?: 0L,
    timeSynced = bool("timeSynced") ?: false
)

internal fun DataSnapshot.toConfig(): PillboxConfig {
    val defaults = PillboxConfig()
    return PillboxConfig(
        schedule1 = string("schedule1") ?: defaults.schedule1,
        schedule2 = string("schedule2") ?: defaults.schedule2,
        missedTimeoutMin = long("missedTimeoutMin")?.toInt() ?: defaults.missedTimeoutMin,
        confirmMode = long("confirmMode")?.toInt() ?: defaults.confirmMode,
        buzzerEnabled = bool("buzzerEnabled") ?: defaults.buzzerEnabled,
        ledEnabled = bool("ledEnabled") ?: defaults.ledEnabled,
        refillMode = bool("refillMode") ?: defaults.refillMode,
        revision = long("revision") ?: 0L
    )
}

internal fun DataSnapshot.toEvent(): PillboxEvent = PillboxEvent(
    id = key ?: "",
    type = string("type") ?: "UNKNOWN",
    message = string("message") ?: "",
    createdAt = long("createdAt") ?: 0L,

    doseId = string("doseId"),
    scheduledAt = long("scheduledAt"),
    takenAt = long("takenAt"),
    scheduleSlot = long("scheduleSlot")?.toInt()
)
