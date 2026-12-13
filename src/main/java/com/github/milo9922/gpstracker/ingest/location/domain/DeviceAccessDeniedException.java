package com.github.milo9922.gpstracker.ingest.location.domain;

public class DeviceAccessDeniedException extends RuntimeException {
    public DeviceAccessDeniedException() {
        super("The authenticated device cannot access this resource.");
    }
}
