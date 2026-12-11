package com.github.milo9922.gpstracker.ingest.device.application;

import com.github.milo9922.gpstracker.ingest.device.domain.Device;
import com.github.milo9922.gpstracker.ingest.device.domain.DeviceCursor;
import com.github.milo9922.gpstracker.ingest.device.domain.DeviceRepository;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class ListDevicesUseCase {
    private final DeviceRepository deviceRepository;

    public ListDevicesUseCase(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    public List<Device> firstPage(int limit) {
        return deviceRepository.findFirst(limit);
    }

    public List<Device> after(DeviceCursor cursor, int limit) {
        return deviceRepository.findAfter(cursor, limit);
    }
}
