#pragma once
#include <Arduino.h>
#include "PillboxState.h"
#include "Hardware.h"

struct LogicOutputs { bool buzzer = false; bool led = false; };

class PillboxLogic {
public:
  void begin(const PillboxConfigData& config, uint64_t savedLastTakenAt);
  void applyConfig(const PillboxConfigData& config);
  void update(const HardwareSample& sample, bool timeSynced, uint64_t nowEpochMs);
  bool peekEvent(PillboxEvent& event) const;
  void discardEvent();
  void acknowledgeAlarm();
  void testBuzzer();
  void testLed();
  void setRefill(bool enabled);
  bool refillChanged();
  bool takeRefillChange(bool& value);
  LogicOutputs outputs() const { return outputs_; }
  PillboxTelemetry telemetry(bool timeSynced, uint64_t nowEpochMs, int wifiRssi) const;
  uint64_t lastTakenAt() const { return lastTakenAt_; }
private:
  PillboxConfigData config_;
  PillboxState baseState_ = PillboxState::NORMAL;
  PillboxState shownState_ = PillboxState::NORMAL;
  HardwareSample sample_;
  LogicOutputs outputs_;
  PillboxEvent events_[8];
  uint8_t eventHead_ = 0, eventTail_ = 0;
  int scheduleMinutes_[2] = {480, -1};
  uint32_t lastDueKey_[2] = {0, 0};
  uint32_t waitStart_ = 0;
  uint32_t lastCheck_ = 0;
  uint32_t lidChangedAt_ = 0, touchChangedAt_ = 0, refillChangedAt_ = 0;
  bool lidRaw_ = false, touchRaw_ = false, refillRaw_ = false;
  bool lidStable_ = false, touchStable_ = false, refillStable_ = false;
  bool inSession_ = false, settling_ = false, touchAtOpen_ = false;
  uint16_t touchEdges_ = 0;
  uint32_t settleStart_ = 0;
  bool buzzMuted_ = false, ledMuted_ = false;
  bool buzzForced_ = false, ledForced_ = false;
  uint32_t buzzForceUntil_ = 0, ledForceUntil_ = 0, beepUntil_ = 0;
  bool lowBatteryAlerted_ = false;
  uint64_t lastTakenAt_ = 0;
  bool refillChanged_ = false;
  bool needsPickup() const;
  void emit(const char* type, const char* message, uint64_t nowEpochMs);
  void markTaken(uint64_t nowEpochMs);
  void finalizeSession(uint64_t nowEpochMs);
  void onLidOpened(uint64_t nowEpochMs);
  void onLidClosed();
  void setSchedule(uint8_t slot, const char* value);
  void updateScheduleAndTimeout(uint64_t nowEpochMs);
  void updateOutputs();
  PillboxState computeShown() const;
};
