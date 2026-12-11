create table devices (
    id uuid primary key,
    name varchar(100) not null,
    platform varchar(20) not null,
    token_hash char(64) not null unique,
    registered_at timestamptz not null,
    constraint devices_platform_check check (platform in ('ANDROID', 'IOS'))
);
