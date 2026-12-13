package com.github.milo9922.gpstracker.ingest.location.application;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

import java.time.Duration;

@ConfigMapping(prefix = "ingest.location")
public interface LocationConfiguration {
    @WithDefault("500")
    int maxBatchSize();

    @WithDefault("PT5M")
    Duration maxFutureSkew();

    @WithDefault("PT5S")
    Duration retryAfter();
}
