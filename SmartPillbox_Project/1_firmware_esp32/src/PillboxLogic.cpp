#include "PillboxLogic.h"
#include "config.h"
#include <time.h>
#include <stdio.h>
#include <string.h>

const char* stateToString(PillboxState s) {
  switch (s) {
    case PillboxState::NORMAL: return "NORMAL";
    case PillboxState::WAITING: return "WAITING";
    case PillboxState::LID_OPEN: return "LID_OPEN";
    case PillboxState::TAKEN: return "TAKEN";
    case PillboxState::MISSED: return "MISSED";
    case PillboxState::WRONG_TIME: return "WRONG_TIME";
    case PillboxState::REFILL: return "REFILL";
  }
  return "NORMAL";
}

static int parseSchedule(const char* s) {
  if (!s || strcmp(s, "--:--") == 0) return -1;
  int h = -1, m = -1;
  if (sscanf(s, "%d:%d", &h, &m) != 2 || h < 0 || h > 23 || m < 0 || m > 59) return -1;
  return h * 60 + m;
}

void PillboxLogic::begin(const PillboxConfigData& c, uint64_t savedLastTakenAt) {
  config_ = c;
  config_.missedTimeoutMin = constrain(config_.missedTimeoutMin, 1, 180);
  scheduleMinutes_[0] = parseSchedule(config_.schedule1);
  scheduleMinutes_[1] = parseSchedule(config_.schedule2);
  lastTakenAt_ = savedLastTakenAt;
}

void PillboxLogic::applyConfig(const PillboxConfigData& c) {
  const bool scheduleChanged = strcmp(config_.schedule1, c.schedule1) || strcmp(config_.schedule2, c.schedule2);
  const bool refillChangedByApp = config_.refillMode != c.refillMode;
  config_ = c;
  config_.missedTimeoutMin = constrain(config_.missedTimeoutMin, 1, 180);
  scheduleMinutes_[0] = parseSchedule(config_.schedule1);
  scheduleMinutes_[1] = parseSchedule(config_.schedule2);
  if (scheduleChanged) { lastDueKey_[0] = 0; lastDueKey_[1] = 0; }
  if (refillChangedByApp) {
    inSession_ = false; settling_ = false; touchEdges_ = 0;
    buzzMuted_ = false; ledMuted_ = false; beepUntil_ = millis() + PillboxConfig::BEEP_MS;
  }
}

bool PillboxLogic::needsPickup() const { return baseState_ == PillboxState::WAITING || baseState_ == PillboxState::MISSED; }

void PillboxLogic::emit(const char* type, const char* message, uint64_t now) {
  // Firebase Rules yêu cầu createdAt là epoch milliseconds; không xếp event không có NTP.
  if (now == 0) {
    Serial.printf("[EVENT] Deferred locally (clock not synced): %s\n", type);
    return;
  }
  const uint8_t next = (eventHead_ + 1) % 8;
  if (next == eventTail_) eventTail_ = (eventTail_ + 1) % 8; // drop oldest if queue full
  PillboxEvent& e = events_[eventHead_];
  strlcpy(e.type, type, sizeof(e.type));
  strlcpy(e.message, message, sizeof(e.message));
  e.createdAt = now;
  eventHead_ = next;
  Serial.printf("[EVENT] %s: %s\n", type, message);
}

bool PillboxLogic::peekEvent(PillboxEvent& e) const {
  if (eventTail_ == eventHead_) return false;
  e = events_[eventTail_];
  return true;
}

void PillboxLogic::discardEvent() {
  if (eventTail_ != eventHead_) eventTail_ = (eventTail_ + 1) % 8;
}

void PillboxLogic::markTaken(uint64_t now) {
  baseState_ = PillboxState::TAKEN;
  if (now > 0) lastTakenAt_ = now;
  if (now > 0) {
    char msg[100];
    snprintf(msg, sizeof(msg), "Đã lấy thuốc lúc %02u:%02u", (unsigned)((now / 60000ULL + 7 * 60) % 1440 / 60), (unsigned)((now / 60000ULL + 7 * 60) % 60));
    emit("MEDICATION_TAKEN", msg, now);
  } else {
    Serial.println("[EVENT] MEDICATION_TAKEN: time unavailable; local state updated");
  }
}

void PillboxLogic::finalizeSession(uint64_t now) {
  const bool evidence = touchEdges_ > 0 || (touchStable_ != touchAtOpen_);
  const bool taken = config_.confirmMode == ConfirmMode::OPEN_CLOSE ? true : evidence;
  if (!config_.refillMode && needsPickup() && taken) markTaken(now);
  inSession_ = false; settling_ = false; touchEdges_ = 0;
}

void PillboxLogic::onLidOpened(uint64_t now) {
  if (!config_.refillMode && !needsPickup()) emit("WRONG_TIME", "Hộp thuốc được mở ngoài giờ uống", now);
  if (!inSession_) { inSession_ = true; touchAtOpen_ = touchStable_; touchEdges_ = 0; }
  settling_ = false;
}
void PillboxLogic::onLidClosed() { if (inSession_) { settling_ = true; settleStart_ = millis(); } }

void PillboxLogic::setRefill(bool enabled) {
  if (enabled == config_.refillMode) return;
  config_.refillMode = enabled;
  inSession_ = false; settling_ = false; touchEdges_ = 0;
  buzzMuted_ = false; ledMuted_ = false; beepUntil_ = millis() + PillboxConfig::BEEP_MS;
  refillChanged_ = true;
}

void PillboxLogic::updateScheduleAndTimeout(uint64_t now) {
  const uint32_t ms = millis();
  if (ms - lastCheck_ < 1000) return;
  lastCheck_ = ms;
  if (!now) return;
  time_t sec = (time_t)(now / 1000ULL);
  struct tm ti;
  localtime_r(&sec, &ti);
  const int nowMin = ti.tm_hour * 60 + ti.tm_min;
  const uint32_t dayKey = (ti.tm_year + 1900) * 10000UL + (ti.tm_mon + 1) * 100 + ti.tm_mday;
  for (uint8_t k = 0; k < 2; ++k) {
    if (!config_.refillMode && scheduleMinutes_[k] >= 0 && nowMin == scheduleMinutes_[k] && lastDueKey_[k] != dayKey) {
      lastDueKey_[k] = dayKey; baseState_ = PillboxState::WAITING; waitStart_ = ms;
      char msg[100]; snprintf(msg, sizeof(msg), "Đã đến giờ uống thuốc (%02d:%02d)", scheduleMinutes_[k] / 60, scheduleMinutes_[k] % 60);
      emit("MEDICINE_REMINDER", msg, now);
    }
  }
  if (baseState_ == PillboxState::WAITING && !lidStable_ && ms - waitStart_ >= (uint32_t)config_.missedTimeoutMin * 60000UL) {
    baseState_ = PillboxState::MISSED;
    char msg[100]; snprintf(msg, sizeof(msg), "Chưa lấy thuốc sau %u phút", config_.missedTimeoutMin);
    emit("MISSED_MEDICATION", msg, now);
  }
}

PillboxState PillboxLogic::computeShown() const {
  if (config_.refillMode) return PillboxState::REFILL;
  if (lidStable_) return needsPickup() ? PillboxState::LID_OPEN : PillboxState::WRONG_TIME;
  if (settling_ && needsPickup()) return PillboxState::LID_OPEN;
  return baseState_;
}

void PillboxLogic::updateOutputs() {
  const uint32_t now = millis();
  if (buzzForced_ && (int32_t)(now - buzzForceUntil_) >= 0) buzzForced_ = false;
  if (ledForced_ && (int32_t)(now - ledForceUntil_) >= 0) ledForced_ = false;
  const bool buzzAuto = (shownState_ == PillboxState::WRONG_TIME || shownState_ == PillboxState::WAITING) && !buzzMuted_ && config_.buzzerEnabled;
  bool buzz = buzzForced_ && config_.buzzerEnabled;
  if (!buzz && buzzAuto) buzz = shownState_ == PillboxState::WRONG_TIME || ((now % 1000) < 300);
  if ((int32_t)(beepUntil_ - now) > 0) buzz = config_.buzzerEnabled;
  const bool ledAuto = (shownState_ == PillboxState::WAITING || shownState_ == PillboxState::LID_OPEN || shownState_ == PillboxState::MISSED || shownState_ == PillboxState::WRONG_TIME) && !ledMuted_ && config_.ledEnabled;
  bool led = ledForced_ && config_.ledEnabled;
  if (!led && ledAuto) led = shownState_ == PillboxState::WRONG_TIME ? ((now % 300) < 150) : true;
  else if (!led && shownState_ == PillboxState::REFILL && !ledMuted_ && config_.ledEnabled) led = (now % 2000) < 120;
  outputs_.buzzer = buzz; outputs_.led = led;
}

void PillboxLogic::update(const HardwareSample& s, bool timeSynced, uint64_t now) {
  sample_ = s;
  const uint32_t ms = millis();
  if (s.lidOpen != lidRaw_) { lidRaw_ = s.lidOpen; lidChangedAt_ = ms; }
  if (lidRaw_ != lidStable_ && ms - lidChangedAt_ >= PillboxConfig::LID_DEBOUNCE_MS) {
    lidStable_ = lidRaw_;
    if (lidStable_) onLidOpened(now); else onLidClosed();
  }
  if (s.touchActive != touchRaw_) { touchRaw_ = s.touchActive; touchChangedAt_ = ms; }
  if (touchRaw_ != touchStable_ && ms - touchChangedAt_ >= PillboxConfig::TOUCH_DEBOUNCE_MS) {
    touchStable_ = touchRaw_;
    if (inSession_ && touchEdges_ < 60000) ++touchEdges_;
  }
  if (s.refillPressed != refillRaw_) { refillRaw_ = s.refillPressed; refillChangedAt_ = ms; }
  if (refillRaw_ != refillStable_ && ms - refillChangedAt_ >= PillboxConfig::LID_DEBOUNCE_MS) {
    refillStable_ = refillRaw_;
    if (refillStable_) setRefill(!config_.refillMode);
  }
  if (settling_ && ms - settleStart_ >= PillboxConfig::TOUCH_SETTLE_MS) finalizeSession(now);
  updateScheduleAndTimeout(timeSynced ? now : 0);
  const PillboxState next = computeShown();
  if (next != shownState_) { shownState_ = next; buzzMuted_ = false; ledMuted_ = false; }
  updateOutputs();
}

void PillboxLogic::acknowledgeAlarm() { buzzMuted_ = true; ledMuted_ = true; buzzForced_ = false; ledForced_ = false; updateOutputs(); }
void PillboxLogic::testBuzzer() { if (shownState_ != PillboxState::WAITING && shownState_ != PillboxState::WRONG_TIME) { buzzForced_ = true; buzzForceUntil_ = millis() + PillboxConfig::FORCE_MS; } }
void PillboxLogic::testLed() { ledForced_ = true; ledForceUntil_ = millis() + PillboxConfig::FORCE_MS; }
bool PillboxLogic::refillChanged() { return refillChanged_; }
bool PillboxLogic::takeRefillChange(bool& v) { if (!refillChanged_) return false; refillChanged_ = false; v = config_.refillMode; return true; }

PillboxTelemetry PillboxLogic::telemetry(bool synced, uint64_t now, int rssi) const {
  PillboxTelemetry t;
  t.state = shownState_; t.lidOpen = lidStable_; t.touchActive = touchStable_;
  t.refillMode = config_.refillMode; t.buzzerActive = outputs_.buzzer; t.ledActive = outputs_.led;
  t.batteryPercent = sample_.batteryPercent; t.batteryVoltage = sample_.batteryVoltage;
  t.wifiRssi = rssi; t.lastTakenAt = lastTakenAt_; t.lastSeenAt = now; t.timeSynced = synced;
  return t;
}
