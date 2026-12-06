#pragma once
#include <Arduino.h>

// GPIO theo đúng firmware Hop_thuoc_thong_minh cũ (ESP32-C3 SuperMini).
// Xác nhận lại pinout/đấu dây thực tế trước khi cấp nguồn và nạp firmware.
namespace Pins {
  constexpr uint8_t BATTERY_ADC = 0; // ADC, cầu phân áp 2x100k
  constexpr uint8_t TOUCH = 1;       // module cảm biến chạm digital
  constexpr uint8_t BUZZER = 3;      // active LOW theo firmware cũ
  constexpr uint8_t LED = 4;         // active HIGH
  constexpr uint8_t LID = 5;         // công tắc nắp, INPUT_PULLUP
  constexpr uint8_t REFILL = 6;      // nút/công tắc nạp, INPUT_PULLUP
}

namespace HardwareConfig {
  constexpr bool BUZZER_ACTIVE_LOW = true;
  constexpr bool LED_ACTIVE_HIGH = true;
  constexpr bool LID_OPEN_IS_HIGH = true;
  constexpr bool TOUCH_ACTIVE_HIGH = true;
  constexpr bool REFILL_PRESSED_IS_LOW = true;
  constexpr float BAT_DIVIDER_RATIO = 2.0f;
  constexpr float BAT_MIN_V = 3.20f;
  constexpr float BAT_MAX_V = 4.20f;
  constexpr uint8_t BAT_LOW_THRESHOLD = 15;
}

namespace PillboxConfig {
  constexpr uint32_t LID_DEBOUNCE_MS = 40;
  constexpr uint32_t TOUCH_DEBOUNCE_MS = 30;
  constexpr uint32_t TOUCH_SETTLE_MS = 800;
  constexpr uint32_t FORCE_MS = 3000;
  constexpr uint32_t BEEP_MS = 120;
  constexpr uint32_t TELEMETRY_INTERVAL_MS = 30000;
  constexpr uint32_t BAT_READ_INTERVAL_MS = 5000;
  constexpr uint32_t CONFIG_POLL_INTERVAL_MS = 5000;
  constexpr uint32_t COMMAND_POLL_INTERVAL_MS = 1500;
  constexpr uint16_t DEFAULT_MISSED_TIMEOUT_MIN = 30;
}
