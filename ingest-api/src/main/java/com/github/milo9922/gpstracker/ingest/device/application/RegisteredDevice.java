package com.github.milo9922.gpstracker.ingest.device.application;

import com.github.milo9922.gpstracker.ingest.device.domain.Device;

public record RegisteredDevice(Device device, String rawToken) {
}
