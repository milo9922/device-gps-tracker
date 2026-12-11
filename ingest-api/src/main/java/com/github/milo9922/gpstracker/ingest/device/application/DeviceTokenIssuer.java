package com.github.milo9922.gpstracker.ingest.device.application;

import jakarta.enterprise.context.ApplicationScoped;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

@ApplicationScoped
public class DeviceTokenIssuer {
    private final SecureRandom secureRandom;

    public DeviceTokenIssuer() {
        this(new SecureRandom());
    }

    public DeviceTokenIssuer(SecureRandom secureRandom) {
        this.secureRandom = secureRandom;
    }

    public IssuedDeviceToken issue() {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            String tokenHash = HexFormat.of().formatHex(hash);
            return new IssuedDeviceToken(rawToken, tokenHash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
