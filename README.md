# device-gps-tracker

Backend for registering mobile devices and ingesting GPS data from those devices.

The project uses Java 25 and Quarkus 4.0.1. It is a Gradle multi-project build with `ingest-api` and `writer-service` 
as Quarkus applications and `contracts` as a dependency-free Java library.

Run the applications in separate terminals:

```shell
./gradlew :ingest-api:quarkusDev
./gradlew :writer-service:quarkusDev
```

The ingest API listens on port 8080 and the writer service listens on port 8081.

Run tests with `./gradlew test` and build all projects with `./gradlew build`.
