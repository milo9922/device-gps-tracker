package com.github.milo9922.gpstracker.ingest.device.api;

import java.time.Instant;
import java.util.UUID;

public record RegisterDeviceResponse(UUID deviceId, String deviceToken, Instant registeredAt) {
}
