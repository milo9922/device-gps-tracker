package com.github.milo9922.gpstracker.ingest.device.infrastructure;

import java.util.regex.Pattern;

final class DeviceTokenFormat {
    private static final Pattern TOKEN_FORMAT = Pattern.compile("[A-Za-z0-9_-]{43}");

    private DeviceTokenFormat() {
    }

    static boolean isValid(String token) {
        return TOKEN_FORMAT.matcher(token).matches();
    }
}
