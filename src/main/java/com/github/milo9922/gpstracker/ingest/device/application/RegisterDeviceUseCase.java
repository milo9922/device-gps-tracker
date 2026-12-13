package com.github.milo9922.gpstracker.ingest.device.application;

import com.github.milo9922.gpstracker.ingest.device.domain.Device;
import com.github.milo9922.gpstracker.ingest.device.domain.DevicePlatform;
import com.github.milo9922.gpstracker.ingest.device.domain.DeviceRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.time.Clock;
import java.util.UUID;

@ApplicationScoped
public class RegisterDeviceUseCase {
    private final DeviceRepository deviceRepository;
    private final DeviceTokenIssuer deviceTokenIssuer;
    private final Clock clock;

    public RegisterDeviceUseCase(DeviceRepository deviceRepository, DeviceTokenIssuer deviceTokenIssuer, Clock clock) {
        this.deviceRepository = deviceRepository;
        this.deviceTokenIssuer = deviceTokenIssuer;
        this.clock = clock;
    }

    @Transactional
    public RegisteredDevice register(String name, DevicePlatform platform) {
        IssuedDeviceToken issuedToken = deviceTokenIssuer.issue();
        Device device = new Device(
                UUID.randomUUID(),
                name,
                platform,
                issuedToken.tokenHash(),
                clock.instant());
        Device savedDevice = deviceRepository.save(device);
        return new RegisteredDevice(savedDevice, issuedToken.rawToken());
    }
}
