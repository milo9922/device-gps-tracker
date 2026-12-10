package com.github.milo9922.gpstracker.ingest;

import io.quarkus.runtime.Quarkus;
import io.quarkus.runtime.annotations.QuarkusMain;

@QuarkusMain
public class IngestApiMain {

    public static void main(String[] args) {
        Quarkus.run(args);
    }
}
