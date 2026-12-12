package com.github.milo9922.gpstracker.ingest.device.application;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DeviceTokenHasherTest {
    @Test
    void hashesTokenAsLowercaseSha256Hex() {
        DeviceTokenHasher hasher = new DeviceTokenHasher();

        assertThat(hasher.hash("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }
}
