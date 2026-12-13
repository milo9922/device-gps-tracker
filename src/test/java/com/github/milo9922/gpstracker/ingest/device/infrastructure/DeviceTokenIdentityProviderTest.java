package com.github.milo9922.gpstracker.ingest.device.infrastructure;

import com.github.milo9922.gpstracker.ingest.device.application.DeviceTokenHasher;
import com.github.milo9922.gpstracker.ingest.device.domain.Device;
import com.github.milo9922.gpstracker.ingest.device.domain.DeviceCursor;
import com.github.milo9922.gpstracker.ingest.device.domain.DevicePlatform;
import com.github.milo9922.gpstracker.ingest.device.domain.DeviceRepository;
import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.identity.SecurityIdentity;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeviceTokenIdentityProviderTest {
    @Test
    void createsDeviceIdentityForKnownTokenHash() {
        UUID deviceId = UUID.randomUUID();
        DeviceTokenHasher hasher = new DeviceTokenHasher();
        String rawToken = "A".repeat(43);
        Device device = new Device(
                deviceId,
                "Test device",
                DevicePlatform.ANDROID,
                hasher.hash(rawToken),
                Instant.parse("2026-01-02T03:04:05Z"));
        DeviceTokenIdentityProvider provider = new DeviceTokenIdentityProvider(
                new InMemoryDeviceRepository(device),
                hasher);

        SecurityIdentity identity = provider.authenticateBlocking(new TokenAuthenticationRequest(rawToken));

        assertThat(identity.getPrincipal().getName()).isEqualTo(deviceId.toString());
        assertThat(identity.getRoles()).containsExactly(DeviceTokenIdentityProvider.DEVICE_ROLE);
    }

    @Test
    void rejectsUnknownTokenHash() {
        DeviceTokenIdentityProvider provider = new DeviceTokenIdentityProvider(
                new InMemoryDeviceRepository(null),
                new DeviceTokenHasher());

        assertThatThrownBy(() -> provider.authenticateBlocking(
                new TokenAuthenticationRequest("A".repeat(43))))
                .isInstanceOf(AuthenticationFailedException.class);
    }

    private static class InMemoryDeviceRepository implements DeviceRepository {
        private final Device device;

        private InMemoryDeviceRepository(Device device) {
            this.device = device;
        }

        @Override
        public Device save(Device device) {
            return device;
        }

        @Override
        public Optional<Device> findByDeviceId(UUID deviceId) {
            return Optional.ofNullable(device)
                    .filter(savedDevice -> savedDevice.id().equals(deviceId));
        }

        @Override
        public Optional<Device> findByTokenHash(String tokenHash) {
            return Optional.ofNullable(device)
                    .filter(savedDevice -> savedDevice.tokenHash().equals(tokenHash));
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
