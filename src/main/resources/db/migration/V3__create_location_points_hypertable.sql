CREATE SCHEMA IF NOT EXISTS locations;

CREATE TABLE locations.location_points (
    device_id uuid NOT NULL,
    device_timestamp timestamptz NOT NULL,
    latitude double precision NOT NULL,
    longitude double precision NOT NULL,
    received_at timestamptz NOT NULL,
    CONSTRAINT location_points_pkey PRIMARY KEY (device_id, device_timestamp),
    CONSTRAINT location_points_latitude_check CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT location_points_longitude_check CHECK (longitude BETWEEN -180 AND 180)
);

SELECT public.create_hypertable(
    'locations.location_points',
    by_range('device_timestamp', INTERVAL '1 day'),
    create_default_indexes => FALSE
);
