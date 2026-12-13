package com.github.milo9922.gpstracker.ingest.device.application;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;

class DeviceTokenIssuerTest {
    @Test
    void issuesTokenAndSha256Hash() throws NoSuchAlgorithmException {
        DeviceTokenIssuer issuer = new DeviceTokenIssuer(new SecureRandom());

        IssuedDeviceToken first = issuer.issue();
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(first.rawToken().getBytes(StandardCharsets.UTF_8));

        assertThat(first.rawToken()).hasSize(43);
        assertThat(first.tokenHash()).hasSize(64)
                .isEqualTo(HexFormat.of().formatHex(digest));
    }

    @Test
    void issuesDifferentTokens() {
        DeviceTokenIssuer issuer = new DeviceTokenIssuer(new SecureRandom());

        IssuedDeviceToken first = issuer.issue();
        IssuedDeviceToken second = issuer.issue();

        assertThat(first.rawToken()).isNotEqualTo(second.rawToken());
    }
}
