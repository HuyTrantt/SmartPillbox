#include "FirebaseGateway.h"
#include <WiFi.h>
#include <Preferences.h>
#include <time.h>
#include <Firebase_ESP_Client.h>
#include "secrets.h"
#include "config.h"

static FirebaseData fbdo;
static FirebaseAuth auth;
static FirebaseConfig firebaseConfig;
static Preferences commandPrefs;
static String devicePath;
static bool started = false;

bool FirebaseGateway::begin() {
  WiFi.mode(WIFI_STA);
  WiFi.setSleep(true);
  WiFi.setAutoReconnect(true);
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  devicePath = String("/devices/") + FIREBASE_DEVICE_ID;
  commandPrefs.begin("fbcommands", false);

  firebaseConfig.api_key = FIREBASE_API_KEY;
  firebaseConfig.database_url = FIREBASE_DATABASE_URL;
  auth.user.email = FIREBASE_DEVICE_EMAIL;
  auth.user.password = FIREBASE_DEVICE_PASSWORD;
  Firebase.reconnectWiFi(true);
  Firebase.begin(&firebaseConfig, &auth);
  fbdo.setResponseSize(4096);
  started = true;
  Serial.println("[Firebase] Gateway initialized; waiting for Wi-Fi/Auth...");
  return true;
}

void FirebaseGateway::loop() {
  // Firebase client tự refresh ID token; vòng lặp chính không chặn chờ kết nối.
}

bool FirebaseGateway::ready() const {
  return started && WiFi.status() == WL_CONNECTED && Firebase.ready();
}

static bool readString(FirebaseJson& json, const char* key, char* out, size_t n) {
  FirebaseJsonData d;
  if (!json.get(d, key) || !d.success || d.type != "string") return false;
  strlcpy(out, d.stringValue.c_str(), n);
  return true;
}
static bool readInt(FirebaseJson& json, const char* key, int& out) {
  FirebaseJsonData d;
  if (!json.get(d, key) || !d.success) return false;
  out = d.intValue;
  return true;
}
static bool readBool(FirebaseJson& json, const char* key, bool& out) {
  FirebaseJsonData d;
  if (!json.get(d, key) || !d.success) return false;
  out = d.boolValue;
  return true;
}

bool FirebaseGateway::fetchConfig(PillboxConfigData& c) {
  if (!ready()) return false;
  if (!Firebase.RTDB.getJSON(&fbdo, devicePath + "/config")) {
    Serial.printf("[Firebase] get config failed: %s\n", fbdo.errorReason().c_str());
    return false;
  }
  FirebaseJson &json = fbdo.to<FirebaseJson>();
  readString(json, "schedule1", c.schedule1, sizeof(c.schedule1));
  readString(json, "schedule2", c.schedule2, sizeof(c.schedule2));
  int n = c.missedTimeoutMin;
  if (readInt(json, "missedTimeoutMin", n)) c.missedTimeoutMin = constrain(n, 1, 180);
  if (readInt(json, "confirmMode", n)) c.confirmMode = n == 1 ? ConfirmMode::OPEN_CLOSE : ConfirmMode::TOUCH_CHANGE;
  readBool(json, "buzzerEnabled", c.buzzerEnabled);
  readBool(json, "ledEnabled", c.ledEnabled);
  readBool(json, "refillMode", c.refillMode);
  if (readInt(json, "revision", n)) c.revision = (uint32_t)n;
  return true;
}

bool FirebaseGateway::fetchCommands(PillboxCommands& c) {
  if (!ready()) return false;
  if (!Firebase.RTDB.getJSON(&fbdo, devicePath + "/commands")) return false;
  FirebaseJson &json = fbdo.to<FirebaseJson>();
  FirebaseJsonData d;
  if (json.get(d, "ackAlarmAt") && d.success) c.ackAlarmAt = (uint64_t)d.doubleValue;
  if (json.get(d, "testBuzzerAt") && d.success) c.testBuzzerAt = (uint64_t)d.doubleValue;
  if (json.get(d, "testLedAt") && d.success) c.testLedAt = (uint64_t)d.doubleValue;
  if (c.ackAlarmAt == commandPrefs.getULong64("ack", 0)) c.ackAlarmAt = 0;
  if (c.testBuzzerAt == commandPrefs.getULong64("buzzer", 0)) c.testBuzzerAt = 0;
  if (c.testLedAt == commandPrefs.getULong64("led", 0)) c.testLedAt = 0;
  return true;
}

bool FirebaseGateway::publishTelemetry(const PillboxTelemetry& t) {
  if (!ready()) return false;
  FirebaseJson json;
  json.set("state", stateToString(t.state));
  json.set("lidOpen", t.lidOpen);
  json.set("touchActive", t.touchActive);
  json.set("refillMode", t.refillMode);
  json.set("buzzerActive", t.buzzerActive);
  json.set("ledActive", t.ledActive);
  if (t.batteryPercent >= 0) json.set("batteryPercent", t.batteryPercent);
  if (t.batteryVoltage >= 0) json.set("batteryVoltage", t.batteryVoltage);
  json.set("wifiRssi", t.wifiRssi);
  if (t.lastTakenAt > 0) json.set("lastTakenAt", (double)t.lastTakenAt);
  json.set("lastSeenAt", (double)t.lastSeenAt);
  json.set("timeSynced", t.timeSynced);
  if (!Firebase.RTDB.setJSON(&fbdo, devicePath + "/telemetry", &json)) {
    Serial.printf("[Firebase] telemetry failed: %s\n", fbdo.errorReason().c_str());
    return false;
  }
  return true;
}

bool FirebaseGateway::publishEvent(const PillboxEvent& e) {
  if (!ready() || e.createdAt == 0) return false;
  FirebaseJson json;
  json.set("type", e.type);
  json.set("message", e.message);
  json.set("createdAt", (double)e.createdAt);
  json.set("notificationSent", false);
  if (!Firebase.RTDB.pushJSON(&fbdo, devicePath + "/events", &json)) {
    Serial.printf("[Firebase] event failed: %s\n", fbdo.errorReason().c_str());
    return false;
  }
  return true;
}

bool FirebaseGateway::publishConfigAck(uint32_t revision, const char* status) {
  if (!ready()) return false;
  FirebaseJson json;
  json.set("revision", (int)revision);
  json.set("appliedAt", (double)time(nullptr) * 1000.0);
  json.set("status", status);
  if (!Firebase.RTDB.setJSON(&fbdo, devicePath + "/configAck", &json)) {
    Serial.printf("[Firebase] configAck failed: %s\n", fbdo.errorReason().c_str());
    return false;
  }
  return true;
}

bool FirebaseGateway::publishRefillMode(bool enabled) {
  if (!ready()) return false;
  if (!Firebase.RTDB.setBool(&fbdo, devicePath + "/config/refillMode", enabled)) return false;
  return true;
}

void FirebaseGateway::markCommandProcessed(const char* key, uint64_t value) {
  commandPrefs.putULong64(key, value);
}
