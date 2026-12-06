#include "Hardware.h"
#include "config.h"
#include <math.h>

void Hardware::begin() {
  pinMode(Pins::BUZZER, OUTPUT);
  pinMode(Pins::LED, OUTPUT);
  pinMode(Pins::LID, INPUT_PULLUP);
  pinMode(Pins::REFILL, INPUT_PULLUP);
  pinMode(Pins::TOUCH, INPUT);
  analogReadResolution(12);
  writeBuzzer(false);
  writeLed(false);
  updateBattery(true);
}

void Hardware::writeBuzzer(bool on) {
  digitalWrite(Pins::BUZZER, (on != HardwareConfig::BUZZER_ACTIVE_LOW) ? HIGH : LOW);
}
void Hardware::writeLed(bool on) {
  digitalWrite(Pins::LED, (on == HardwareConfig::LED_ACTIVE_HIGH) ? HIGH : LOW);
}

void Hardware::updateBattery(bool force) {
  const uint32_t now = millis();
  if (!force && lastBatteryRead_ && now - lastBatteryRead_ < PillboxConfig::BAT_READ_INTERVAL_MS) return;
  lastBatteryRead_ = now;
  uint32_t sumMv = 0;
  for (int i = 0; i < 16; ++i) sumMv += analogReadMilliVolts(Pins::BATTERY_ADC);
  const float adcV = (sumMv / 16.0f) / 1000.0f;
  batteryVoltage_ = adcV * HardwareConfig::BAT_DIVIDER_RATIO;
  int pct = (int)roundf((batteryVoltage_ - HardwareConfig::BAT_MIN_V) /
      (HardwareConfig::BAT_MAX_V - HardwareConfig::BAT_MIN_V) * 100.0f);
  batteryPercent_ = constrain(pct, 0, 100);
}

HardwareSample Hardware::sample(bool forceBattery) {
  updateBattery(forceBattery);
  HardwareSample s;
  s.lidOpen = ((digitalRead(Pins::LID) == HIGH) == HardwareConfig::LID_OPEN_IS_HIGH);
  s.touchActive = ((digitalRead(Pins::TOUCH) == HIGH) == HardwareConfig::TOUCH_ACTIVE_HIGH);
  s.refillPressed = ((digitalRead(Pins::REFILL) == LOW) == HardwareConfig::REFILL_PRESSED_IS_LOW);
  s.batteryPercent = batteryPercent_;
  s.batteryVoltage = batteryVoltage_;
  return s;
}

void Hardware::applyOutputs(bool buzzerOn, bool ledOn) {
  writeBuzzer(buzzerOn);
  writeLed(ledOn);
}
void Hardware::testBuzzerBlocking(uint16_t durationMs) { writeBuzzer(true); delay(durationMs); writeBuzzer(false); }
void Hardware::testLedBlocking(uint16_t durationMs) { writeLed(true); delay(durationMs); writeLed(false); }
