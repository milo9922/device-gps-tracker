package com.github.milo9922.gpstracker.ingest.location.domain;

import java.util.List;

public interface LocationPointRepository {
    void insertAll(List<ReceivedLocationPoint> points);
}
