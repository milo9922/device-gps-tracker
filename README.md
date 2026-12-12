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

## Authentication details

Device receives a **one-time bearer token** when it registers. 
The token is a random 32-byte value encoded as a 43-character URL-safe string. 
The API returns the raw token once. It stores only its SHA-256 hash in `devices.token_hash`.

## Device registration

Endpoint: `POST /api/v1/devices`

Request body example: `{"name":"Pixel 8","platform":"ANDROID"}`

Response: `{"deviceId":"<uuid>","deviceToken":"<43 characters>","registeredAt":"<instant>"}`

The `deviceToken` is shown only once.

## Device listing

Endpoint: `GET /api/v1/devices?size=<integer>&cursor=<opaque-cursor>`

Cursor pagination is ordered by registration time and device ID. Omit the cursor to start listing. The default page size is 50 and the maximum is 100. An empty `nextCursor` means there are no more results.

Response: `{"items":[{"deviceId":"<uuid>","name":"<string>","platform":"<ANDROID|IOS>","registeredAt":"<instant>"}],"nextCursor":"<opaque-cursor>","hasNext":true}`

## Device details

Endpoint: `GET /api/v1/devices/{deviceId}`

Response: `{"deviceId":"<uuid>","name":"<string>","platform":"<ANDROID|IOS>","registeredAt":"<instant>"}`

Returns `404` when the device does not exist. Device tokens and token hashes are not included.