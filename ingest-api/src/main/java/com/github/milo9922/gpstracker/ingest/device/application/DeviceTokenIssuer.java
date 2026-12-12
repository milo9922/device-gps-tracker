package com.github.milo9922.gpstracker.ingest.device.application;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.security.SecureRandom;
import java.util.Base64;

@ApplicationScoped
public class DeviceTokenIssuer {
    private final SecureRandom secureRandom;
    private final DeviceTokenHasher deviceTokenHasher;

    public DeviceTokenIssuer() {
        this(new SecureRandom(), new DeviceTokenHasher());
    }

    public DeviceTokenIssuer(SecureRandom secureRandom) {
        this(secureRandom, new DeviceTokenHasher());
    }

    @Inject
    public DeviceTokenIssuer(DeviceTokenHasher deviceTokenHasher) {
        this(new SecureRandom(), deviceTokenHasher);
    }

    private DeviceTokenIssuer(SecureRandom secureRandom, DeviceTokenHasher deviceTokenHasher) {
        this.secureRandom = secureRandom;
        this.deviceTokenHasher = deviceTokenHasher;
    }

    public IssuedDeviceToken issue() {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        return new IssuedDeviceToken(rawToken, deviceTokenHasher.hash(rawToken));
    }
}
