#pragma once
#include <Arduino.h>

enum class PillboxState : uint8_t { NORMAL, WAITING, LID_OPEN, TAKEN, MISSED, WRONG_TIME, REFILL };
enum class ConfirmMode : uint8_t { TOUCH_CHANGE = 0, OPEN_CLOSE = 1 };

struct PillboxConfigData {
  char schedule1[6] = "08:00";
  char schedule2[6] = "--:--";
  uint16_t missedTimeoutMin = 30;
  ConfirmMode confirmMode = ConfirmMode::TOUCH_CHANGE;
  bool buzzerEnabled = true;
  bool ledEnabled = true;
  bool refillMode = false;
  uint32_t revision = 0;
};

struct PillboxEvent {
  char type[32] = {0};
  char message[201] = {0};
  uint64_t createdAt = 0;
};

struct PillboxTelemetry {
  PillboxState state = PillboxState::NORMAL;
  bool lidOpen = false;
  bool touchActive = false;
  bool refillMode = false;
  bool buzzerActive = false;
  bool ledActive = false;
  int batteryPercent = -1;
  float batteryVoltage = -1.0f;
  int wifiRssi = 0;
  uint64_t lastTakenAt = 0;
  uint64_t lastSeenAt = 0;
  bool timeSynced = false;
};

struct PillboxCommands {
  uint64_t ackAlarmAt = 0;
  uint64_t testBuzzerAt = 0;
  uint64_t testLedAt = 0;
};

const char* stateToString(PillboxState state);
