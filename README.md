# Device GPS Tracker

Backend API for registering mobile devices, receiving GPS batches, and reading each device's last known position.

The root Gradle project uses Java 25 and Quarkus 4.0.1. Device metadata is stored with Hibernate ORM Panache. GPS batches and last known position queries use PostgreSQL directly; batches are written with JDBC batching.

## Run locally

Quarkus Dev Services can start a TimescaleDB instance automatically:

```powershell
.\gradlew.bat quarkusDev
```

To use the PostgreSQL service from Docker Compose instead, create a `.env` file in the project root with the database settings:

```dotenv
DB_NAME=device_tracker
DB_USERNAME=tracker_user
DB_PASSWORD=change-this-local-password
DB_PORT=5432
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/device_tracker
QUARKUS_DATASOURCE_USERNAME=tracker_user
QUARKUS_DATASOURCE_PASSWORD=change-this-local-password
```

Use the same password for `DB_PASSWORD` and `QUARKUS_DATASOURCE_PASSWORD`. Docker Compose reads `.env` for its container settings, and Quarkus reads it in dev mode for its datasource settings. Keep this local file out of version control.

Start PostgreSQL and the API:

```powershell
docker compose up -d
.\gradlew.bat quarkusDev
```

The API listens on `http://localhost:8080`. Flyway applies the database migrations at startup. An existing PostgreSQL 17 data volume must be migrated before using it with the PostgreSQL 18 Compose image.

Run checks and build the application with:

```powershell
.\gradlew.bat test
.\gradlew.bat build
```

## API examples

All endpoints use the base URL `http://localhost:8080`. JSON request bodies require `Content-Type: application/json`.

Device registration returns a one-time `deviceToken`. For each authenticated request, use the actual value returned by registration in this header:

```text
Authorization: Bearer <deviceToken>
```

The UUID returned by registration is used as `{deviceId}` in device and location endpoints. Values in the request examples below are illustrative; replace the example ID and token with those returned by your registration request.

## Register a device

Registers a device and returns its ID and one-time bearer token.

Request without example values:

**POST** `http://localhost:8080/api/v1/devices`

Authorization: not required.

JSON body:

```json
{
  "name": "Pixel 8",
  "platform": "ANDROID"
}
```

`platform` must be `ANDROID` or `IOS`. The response has status `201 Created`:

```json
{
  "deviceId": "c0a80123-4567-489a-bcde-1234567890ab",
  "deviceToken": "<one-time-token-returned-by-the-api>",
  "registeredAt": "2025-06-15T09:00:00Z"
}
```

The token is shown only once. Store it securely; the API stores its hash.

## List devices

Returns a page of registered devices ordered by registration time and device ID.

Request without example values:

**GET** `http://localhost:8080/api/v1/devices`

Request with example values:

**GET** `http://localhost:8080/api/v1/devices?size=2`

Authorization: `Bearer <deviceToken>`.

JSON body: none.

Example response:

```json
{
  "items": [
    {
      "deviceId": "c0a80123-4567-489a-bcde-1234567890ab",
      "name": "Pixel 8",
      "platform": "ANDROID",
      "registeredAt": "2025-06-15T09:00:00Z"
    }
  ],
  "nextCursor": "",
  "hasNext": false
}
```

The default page size is 50 and the maximum is 100.

### Get the next device page

Returns the next page using the opaque cursor from the previous list response.

Request without example values:

**GET** `http://localhost:8080/api/v1/devices?size=<pageSize>&cursor=<nextCursor>`

Request with example values:

**GET** `http://localhost:8080/api/v1/devices?size=2&cursor=MjAyNS0wNi0xNVQwOTowMDowMFp8YzBhODAxMjMtNDU2Ny00ODlhLWJjZGUtMTIzNDU2Nzg5MGFi`

Authorization: `Bearer <deviceToken>`.

JSON body: none. Use the `nextCursor` value returned by your previous list request.

## Get device details

Returns the public details for one registered device.

Request without example values:

**GET** `http://localhost:8080/api/v1/devices/<deviceId>`

Request with example values:

**GET** `http://localhost:8080/api/v1/devices/c0a80123-4567-489a-bcde-1234567890ab`

Authorization: `Bearer <deviceToken>`.

JSON body: none.

Example response:

```json
{
  "deviceId": "c0a80123-4567-489a-bcde-1234567890ab",
  "name": "Pixel 8",
  "platform": "ANDROID",
  "registeredAt": "2025-06-15T09:00:00Z"
}
```

Device details do not include the bearer token or its stored hash. An unknown device ID returns `404 Not Found`.

## Submit device location data

Stores a batch of GPS points for the authenticated device.

Request without example values:

**POST** `http://localhost:8080/api/v1/devices/<deviceId>/location`

Request with example values:

**POST** `http://localhost:8080/api/v1/devices/c0a80123-4567-489a-bcde-1234567890ab/location`

Authorization: `Bearer <deviceToken>`.

JSON body:

```json
{
  "points": [
    {
      "timestamp": "2025-06-15T10:00:00Z",
      "latitude": 52.2297,
      "longitude": 21.0122
    },
    {
      "timestamp": "2025-06-15T10:05:00Z",
      "latitude": 52.2301,
      "longitude": 21.0130
    }
  ]
}
```

Timestamps must be ISO 8601 and no more than five minutes in the future. Latitude must be within `[-90, 90]`; longitude must be within `[-180, 180]`. The default maximum batch size is 500. The device ID in the URL must match the bearer token.

The response has status `200 OK`, returned after the database transaction commits:

```json
{
  "acceptedPoints": 2
}
```

Repeated points with the same device ID and timestamp do not create duplicate database rows.

## Get the last known position

Returns the saved point with the greatest device timestamp.

Request without example values:

**GET** `http://localhost:8080/api/v1/devices/<deviceId>/location`

Request with example values:

**GET** `http://localhost:8080/api/v1/devices/c0a80123-4567-489a-bcde-1234567890ab/location`

Authorization: `Bearer <deviceToken>`.

JSON body: none.

For the submitted example, the response is:

```json
{
  "deviceId": "c0a80123-4567-489a-bcde-1234567890ab",
  "timestamp": "2025-06-15T10:05:00Z",
  "latitude": 52.2301,
  "longitude": 21.013
}
```

If the device has no recorded position, the API returns `404 Not Found` with error code `LOCATION_NOT_FOUND`.
