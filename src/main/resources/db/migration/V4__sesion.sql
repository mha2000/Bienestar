-- Sesiones web compartidas entre réplicas con Spring Session JDBC (A-4).
-- Esquema de spring-session-jdbc para PostgreSQL, en el esquema sesion.

create schema sesion;

create table sesion.spring_session (
    primary_id            char(36) not null,
    session_id            char(36) not null,
    creation_time         bigint   not null,
    last_access_time      bigint   not null,
    max_inactive_interval int      not null,
    expiry_time           bigint   not null,
    principal_name        varchar(100),
    constraint spring_session_pk primary key (primary_id)
);

create unique index spring_session_ix1 on sesion.spring_session (session_id);
create index spring_session_ix2 on sesion.spring_session (expiry_time);
create index spring_session_ix3 on sesion.spring_session (principal_name);

create table sesion.spring_session_attributes (
    session_primary_id char(36)     not null,
    attribute_name     varchar(200) not null,
    attribute_bytes    bytea        not null,
    constraint spring_session_attributes_pk primary key (session_primary_id, attribute_name),
    constraint spring_session_attributes_fk foreign key (session_primary_id)
        references sesion.spring_session (primary_id) on delete cascade
);
