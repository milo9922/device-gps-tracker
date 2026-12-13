package com.github.milo9922.gpstracker.ingest.device.infrastructure;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DeviceTokenFormatTest {
    @Test
    void acceptsFortyThreeCharacterUrlSafeToken() {
        assertThat(DeviceTokenFormat.isValid("A".repeat(43))).isTrue();
    }

    @Test
    void rejectsTokensWithIncorrectLengths() {
        assertThat(DeviceTokenFormat.isValid("A".repeat(42))).isFalse();
        assertThat(DeviceTokenFormat.isValid("A".repeat(44))).isFalse();
        assertThat(DeviceTokenFormat.isValid("")).isFalse();
    }

    @Test
    void rejectsCharactersOutsideUrlSafeAlphabet() {
        assertThat(DeviceTokenFormat.isValid("A".repeat(21) + "+" + "A".repeat(21))).isFalse();
        assertThat(DeviceTokenFormat.isValid("A".repeat(21) + "/" + "A".repeat(21))).isFalse();
        assertThat(DeviceTokenFormat.isValid("A".repeat(21) + "=" + "A".repeat(21))).isFalse();
        assertThat(DeviceTokenFormat.isValid("A".repeat(21) + " " + "A".repeat(21))).isFalse();
        assertThat(DeviceTokenFormat.isValid("A".repeat(21) + "ł" + "A".repeat(21))).isFalse();
    }
}
