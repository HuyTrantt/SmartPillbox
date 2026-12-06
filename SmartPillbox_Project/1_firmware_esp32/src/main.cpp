#include <Arduino.h>
#include <WiFi.h>
#include <time.h>
#include <math.h>
#include <Preferences.h>
#include "config.h"
#include "PillboxState.h"
#include "Hardware.h"
#include "PillboxLogic.h"
#include "FirebaseGateway.h"
#include "secrets.h"

Hardware hardware;
PillboxLogic logic;
FirebaseGateway firebase;
Preferences preferences;
PillboxConfigData deviceConfig;
uint32_t lastTelemetryAt = 0;
PillboxTelemetry lastPublishedTelemetry;
bool hasPublishedTelemetry = false;
uint32_t lastConfigPollAt = 0;
uint32_t lastCommandPollAt = 0;
uint32_t lastWifiAttemptAt = 0;
uint32_t lastNtpAttemptAt = 0;
uint32_t lastConfigAckRevision = UINT32_MAX;
uint64_t lastAckAlarmAt = 0, lastTestBuzzerAt = 0, lastTestLedAt = 0;
uint64_t savedLastTakenAt = 0;
bool ntpConfigured = false;
bool configLoadedFromFirebase = false;
bool pendingRefillSync = false;
uint32_t lastRefillSyncAt = 0;

static uint64_t nowEpochMs() {
  const time_t now = time(nullptr);
  if (now < 1700000000) return 0;
  return (uint64_t)now * 1000ULL;
}

static void loadConfig() {
  preferences.begin("pillbox", false);
  strlcpy(deviceConfig.schedule1, preferences.getString("s1", "08:00").c_str(), sizeof(deviceConfig.schedule1));
  strlcpy(deviceConfig.schedule2, preferences.getString("s2", "--:--").c_str(), sizeof(deviceConfig.schedule2));
  deviceConfig.missedTimeoutMin = constrain(preferences.getUShort("timeout", PillboxConfig::DEFAULT_MISSED_TIMEOUT_MIN), 1, 180);
  deviceConfig.confirmMode = preferences.getUChar("mode", 0) == 1 ? ConfirmMode::OPEN_CLOSE : ConfirmMode::TOUCH_CHANGE;
  deviceConfig.buzzerEnabled = preferences.getBool("buzzEn", true);
  deviceConfig.ledEnabled = preferences.getBool("ledEn", true);
  deviceConfig.refillMode = preferences.getBool("refill", false);
  deviceConfig.revision = preferences.getUInt("revision", 0);
  savedLastTakenAt = preferences.getULong64("lastTaken", 0);
}

static void saveConfig(const PillboxConfigData& c) {
  preferences.putString("s1", c.schedule1);
  preferences.putString("s2", c.schedule2);
  preferences.putUShort("timeout", c.missedTimeoutMin);
  preferences.putUChar("mode", (uint8_t)c.confirmMode);
  preferences.putBool("buzzEn", c.buzzerEnabled);
  preferences.putBool("ledEn", c.ledEnabled);
  preferences.putBool("refill", c.refillMode);
  preferences.putUInt("revision", c.revision);
}

static void maintainWiFiAndTime() {
  const uint32_t ms = millis();
  if (WiFi.status() != WL_CONNECTED) {
    if (!lastWifiAttemptAt || ms - lastWifiAttemptAt > 15000) {
      lastWifiAttemptAt = ms;
      Serial.println("[WiFi] Reconnecting...");
      WiFi.disconnect();
      WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
    }
    return;
  }
  if (!ntpConfigured || ms - lastNtpAttemptAt > 6UL * 60UL * 60UL * 1000UL) {
    lastNtpAttemptAt = ms;
    ntpConfigured = true;
    configTzTime("<+07>-7", "pool.ntp.org", "time.google.com", "time.nist.gov");
  }
}

static bool telemetryChanged(const PillboxTelemetry& a, const PillboxTelemetry& b) {
  return a.state != b.state || a.lidOpen != b.lidOpen || a.touchActive != b.touchActive ||
      a.refillMode != b.refillMode || a.buzzerActive != b.buzzerActive || a.ledActive != b.ledActive ||
      a.batteryPercent != b.batteryPercent || fabsf(a.batteryVoltage - b.batteryVoltage) >= 0.02f ||
      a.wifiRssi != b.wifiRssi || a.lastTakenAt != b.lastTakenAt || a.timeSynced != b.timeSynced;
}

static void pollFirebase() {
  const uint32_t ms = millis();
  if (!firebase.ready()) return;

  if (!lastConfigPollAt || ms - lastConfigPollAt >= PillboxConfig::CONFIG_POLL_INTERVAL_MS) {
    lastConfigPollAt = ms;
    PillboxConfigData incoming = deviceConfig;
    if (firebase.fetchConfig(incoming) && (!configLoadedFromFirebase || incoming.revision != deviceConfig.revision)) {
      // Config từ app chỉ được áp dụng khi hợp lệ.
      incoming.missedTimeoutMin = constrain(incoming.missedTimeoutMin, 1, 180);
      if (incoming.confirmMode != ConfirmMode::TOUCH_CHANGE && incoming.confirmMode != ConfirmMode::OPEN_CLOSE) {
        firebase.publishConfigAck(incoming.revision, "REJECTED");
      } else {
        deviceConfig = incoming;
        logic.applyConfig(deviceConfig);
        saveConfig(deviceConfig);
        if (firebase.publishConfigAck(deviceConfig.revision, "APPLIED"))
          lastConfigAckRevision = deviceConfig.revision;
        configLoadedFromFirebase = true;
        Serial.printf("[Firebase] Applied config revision=%lu\n", (unsigned long)deviceConfig.revision);
      }
    } else if (incoming.revision == deviceConfig.revision) {
      configLoadedFromFirebase = true;
      if (lastConfigAckRevision != deviceConfig.revision) {
        if (firebase.publishConfigAck(deviceConfig.revision, "APPLIED"))
          lastConfigAckRevision = deviceConfig.revision;
      }
    }
  }

  if (!lastCommandPollAt || ms - lastCommandPollAt >= PillboxConfig::COMMAND_POLL_INTERVAL_MS) {
    lastCommandPollAt = ms;
    PillboxCommands cmd;
    if (firebase.fetchCommands(cmd)) {
      if (cmd.ackAlarmAt && cmd.ackAlarmAt != lastAckAlarmAt) {
        logic.acknowledgeAlarm(); lastAckAlarmAt = cmd.ackAlarmAt;
        firebase.markCommandProcessed("ack", lastAckAlarmAt);
      }
      if (cmd.testBuzzerAt && cmd.testBuzzerAt != lastTestBuzzerAt) {
        logic.testBuzzer(); lastTestBuzzerAt = cmd.testBuzzerAt;
        firebase.markCommandProcessed("buzzer", lastTestBuzzerAt);
      }
      if (cmd.testLedAt && cmd.testLedAt != lastTestLedAt) {
        logic.testLed(); lastTestLedAt = cmd.testLedAt;
        firebase.markCommandProcessed("led", lastTestLedAt);
      }
    }
  }
}

static void flushEvents() {
  if (!firebase.ready()) return;
  PillboxEvent event;
  while (logic.peekEvent(event)) {
    if (!firebase.publishEvent(event)) {
      // Giữ event trong RAM và thử gửi lại ở vòng sau.
      Serial.printf("[Firebase] Event remains queued: %s\n", event.type);
      break;
    }
    logic.discardEvent();
  }
}

void setup() {
  Serial.begin(115200);
  delay(300);
  Serial.println("\nSmartPillbox ESP32-C3 - Firebase firmware");
  hardware.begin();
  loadConfig();
  logic.begin(deviceConfig, savedLastTakenAt);
  firebase.begin();
  // FirebaseGateway lưu timestamp command đã xử lý trong namespace NVS riêng.
  Serial.printf("[BOOT] schedule1=%s schedule2=%s timeout=%u GPIO old mapping\n",
      deviceConfig.schedule1, deviceConfig.schedule2, deviceConfig.missedTimeoutMin);
}

void loop() {
  maintainWiFiAndTime();
  firebase.loop();
  HardwareSample sample = hardware.sample(false);
  const uint64_t now = nowEpochMs();
  logic.update(sample, now > 0, now);
  LogicOutputs out = logic.outputs();
  hardware.applyOutputs(out.buzzer, out.led);

  bool refillValue;
  if (logic.takeRefillChange(refillValue)) {
    deviceConfig.refillMode = refillValue;
    saveConfig(deviceConfig);
    pendingRefillSync = true;
  }
  if (pendingRefillSync && firebase.ready() && (!lastRefillSyncAt || millis() - lastRefillSyncAt > 3000)) {
    lastRefillSyncAt = millis();
    if (firebase.publishRefillMode(deviceConfig.refillMode)) pendingRefillSync = false;
  }

  if (logic.lastTakenAt() != savedLastTakenAt) {
    savedLastTakenAt = logic.lastTakenAt();
    preferences.putULong64("lastTaken", savedLastTakenAt);
  }

  pollFirebase();
  flushEvents();

  const uint32_t ms = millis();
  if (firebase.ready()) {
    PillboxTelemetry t = logic.telemetry(now > 0, now, WiFi.RSSI());
    const bool changed = !hasPublishedTelemetry || telemetryChanged(t, lastPublishedTelemetry);
    const bool heartbeatDue = !lastTelemetryAt || ms - lastTelemetryAt >= PillboxConfig::TELEMETRY_INTERVAL_MS;
    if (changed || heartbeatDue) {
      if (firebase.publishTelemetry(t)) {
        lastPublishedTelemetry = t;
        hasPublishedTelemetry = true;
        lastTelemetryAt = ms;
      } else {
        Serial.println("[Firebase] Telemetry publish failed; will retry");
      }
    }
  }
  delay(5);
}
