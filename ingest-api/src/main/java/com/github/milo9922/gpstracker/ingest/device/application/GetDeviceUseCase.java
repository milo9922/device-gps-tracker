package com.github.milo9922.gpstracker.ingest.device.application;

import com.github.milo9922.gpstracker.ingest.device.domain.Device;
import com.github.milo9922.gpstracker.ingest.device.domain.DeviceRepository;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class GetDeviceUseCase {
    private final DeviceRepository deviceRepository;

    public GetDeviceUseCase(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    public Optional<Device> getDevice(UUID deviceId) {
        return deviceRepository.findByDeviceId(deviceId);
    }
}
