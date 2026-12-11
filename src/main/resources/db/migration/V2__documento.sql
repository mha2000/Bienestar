-- Módulo documento: adjuntos (sección 10.4 del DRS). documento.certificado se crea cuando se usen los
-- certificados (D-P2-4).

create schema documento;

create table documento.documento (
    id              bigint generated always as identity primary key,
    tipo            varchar(30)  not null,
    nombre          varchar(200) not null,
    mime            varchar(80)  not null,
    tamano          bigint       not null check (tamano > 0),
    huella          char(64)     not null,
    ruta            varchar(300) not null unique,
    entidad         varchar(60)  not null,
    entidad_id      bigint       not null,
    creado_en       timestamptz  not null,
    creado_por      bigint       not null,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int          not null default 0,
    eliminado_en    timestamptz,
    eliminado_por   bigint
);

create index documento_entidad_idx on documento.documento (entidad, entidad_id) where eliminado_en is null;
