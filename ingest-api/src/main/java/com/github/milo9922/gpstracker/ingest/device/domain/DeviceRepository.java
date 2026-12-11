package com.github.milo9922.gpstracker.ingest.device.domain;

import java.util.List;

public interface DeviceRepository {
    Device save(Device device);

    List<Device> findFirst(int limit);

    List<Device> findAfter(DeviceCursor cursor, int limit);
}
