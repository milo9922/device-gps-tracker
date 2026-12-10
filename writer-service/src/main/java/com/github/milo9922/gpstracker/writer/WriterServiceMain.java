package com.github.milo9922.gpstracker.writer;

import io.quarkus.runtime.Quarkus;
import io.quarkus.runtime.annotations.QuarkusMain;

@QuarkusMain
public final class WriterServiceMain {
    public static void main(String[] args) {
        Quarkus.run(args);
    }
}
