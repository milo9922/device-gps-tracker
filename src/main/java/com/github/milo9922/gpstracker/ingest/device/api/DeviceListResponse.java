package com.github.milo9922.gpstracker.ingest.device.api;

import com.github.milo9922.gpstracker.ingest.device.domain.DevicePlatform;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DeviceListResponse(
        List<DeviceSummary> items,
        String nextCursor,
        boolean hasNext) {
    public DeviceListResponse {
        items = List.copyOf(items);
    }

    public record DeviceSummary(UUID deviceId, String name, DevicePlatform platform, Instant registeredAt) {
    }
}
