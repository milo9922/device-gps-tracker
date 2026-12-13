package com.github.milo9922.gpstracker.ingest.device.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeviceRepository {
    Device save(Device device);

    Optional<Device> findByDeviceId(UUID deviceId);

    Optional<Device> findByTokenHash(String tokenHash);

    List<Device> findFirst(int limit);

    List<Device> findAfter(DeviceCursor cursor, int limit);
}
