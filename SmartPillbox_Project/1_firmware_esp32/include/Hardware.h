#pragma once
#include <Arduino.h>
#include "PillboxState.h"

struct HardwareSample {
  bool lidOpen = false;
  bool touchActive = false;
  bool refillPressed = false;
  int batteryPercent = -1;
  float batteryVoltage = -1.0f;
};

class Hardware {
public:
  void begin();
  HardwareSample sample(bool forceBattery = false);
  void applyOutputs(bool buzzerOn, bool ledOn);
  void testBuzzerBlocking(uint16_t durationMs);
  void testLedBlocking(uint16_t durationMs);
private:
  uint32_t lastBatteryRead_ = 0;
  int batteryPercent_ = -1;
  float batteryVoltage_ = -1.0f;
  void updateBattery(bool force);
  void writeBuzzer(bool on);
  void writeLed(bool on);
};
