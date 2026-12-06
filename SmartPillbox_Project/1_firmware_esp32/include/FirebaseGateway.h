#pragma once
#include <Arduino.h>
#include "PillboxState.h"

class FirebaseGateway {
public:
  bool begin();
  void loop();
  bool ready() const;
  bool fetchConfig(PillboxConfigData& config);
  bool fetchCommands(PillboxCommands& commands);
  bool publishTelemetry(const PillboxTelemetry& telemetry);
  bool publishEvent(const PillboxEvent& event);
  bool publishConfigAck(uint32_t revision, const char* status);
  bool publishRefillMode(bool enabled);
  void markCommandProcessed(const char* key, uint64_t value);
private:
  uint32_t lastConfigPoll_ = 0;
  uint32_t lastCommandPoll_ = 0;
};
