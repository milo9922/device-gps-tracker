package com.github.milo9922.gpstracker.ingest.device.application;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class DeviceTokenIssuerTest {
    @Test
    void issuesTokenAndSha256Hash() throws NoSuchAlgorithmException {
        DeviceTokenIssuer issuer = new DeviceTokenIssuer(new SecureRandom());

        IssuedDeviceToken first = issuer.issue();
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(first.rawToken().getBytes(StandardCharsets.UTF_8));

        assertEquals(43, first.rawToken().length());
        assertEquals(64, first.tokenHash().length());
        assertEquals(HexFormat.of().formatHex(digest), first.tokenHash());
    }

    @Test
    void issuesDifferentTokens() {
        DeviceTokenIssuer issuer = new DeviceTokenIssuer(new SecureRandom());

        IssuedDeviceToken first = issuer.issue();
        IssuedDeviceToken second = issuer.issue();

        assertNotEquals(first.rawToken(), second.rawToken());
    }
}
