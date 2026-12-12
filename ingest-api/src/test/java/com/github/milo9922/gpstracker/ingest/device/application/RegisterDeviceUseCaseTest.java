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

import static org.assertj.core.api.Assertions.assertThat;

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
        assertThat(savedDevice.name()).isEqualTo("Pixel 8");
        assertThat(savedDevice.platform()).isEqualTo(DevicePlatform.ANDROID);
        assertThat(savedDevice.registeredAt()).isEqualTo(registeredAt);
        assertThat(registeredDevice.rawToken()).isNotEqualTo(savedDevice.tokenHash());
        assertThat(registeredDevice.device()).isSameAs(savedDevice);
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
        public Optional<Device> findByTokenHash(String tokenHash) {
            return Optional.empty();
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
