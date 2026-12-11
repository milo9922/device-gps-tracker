package com.github.milo9922.gpstracker.ingest.device.application;

import com.github.milo9922.gpstracker.ingest.device.domain.Device;
import com.github.milo9922.gpstracker.ingest.device.domain.DeviceCursor;
import com.github.milo9922.gpstracker.ingest.device.domain.DevicePlatform;
import com.github.milo9922.gpstracker.ingest.device.domain.DeviceRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class RegisterDeviceUseCaseTest {
    @Test
    void savesRequestedDeviceAndReturnsItsRawToken() {
        InMemoryDeviceRepository repository = new InMemoryDeviceRepository();
        DeviceTokenIssuer issuer = new DeviceTokenIssuer();
        Instant registeredAt = Instant.parse("2026-01-02T03:04:05Z");
        Clock clock = Clock.fixed(registeredAt, ZoneOffset.UTC);
        RegisterDeviceUseCase useCase = new RegisterDeviceUseCase(repository, issuer, clock);

        RegisteredDevice registeredDevice = useCase.register("Pixel 8", DevicePlatform.ANDROID);

        Device savedDevice = repository.savedDevice;
        assertEquals("Pixel 8", savedDevice.name());
        assertEquals(DevicePlatform.ANDROID, savedDevice.platform());
        assertEquals(registeredAt, savedDevice.registeredAt());
        assertNotEquals(savedDevice.tokenHash(), registeredDevice.rawToken());
        assertSame(savedDevice, registeredDevice.device());
    }

    private static class InMemoryDeviceRepository implements DeviceRepository {
        private Device savedDevice;

        @Override
        public Device save(Device device) {
            savedDevice = device;
            return device;
        }

        @Override
        public Optional<Device> findByDeviceId(UUID deviceId) {
            return Optional.ofNullable(savedDevice)
                    .filter(device -> device.id().equals(deviceId));
        }

        @Override
        public List<Device> findFirst(int limit) {
            return List.of();
        }

        @Override
        public List<Device> findAfter(DeviceCursor cursor, int limit) {
            return List.of();
        }
    }
}
