-- Módulo acceso: usuarios y perfiles (RF-ACC-001, RF-ACC-006, RN-039, RN-047; sección 10.4 del DRS).
-- acceso.modulo y acceso.perfil_permiso se crean en P4. La FK de region_id se agrega cuando exista
-- catalogo.region (P6); la de persona_id, cuando exista persona.persona (P4).

create schema acceso;

create table acceso.usuario (
    id                 bigint generated always as identity primary key,
    persona_id         bigint,
    login              varchar(60)  not null unique,
    clave_hash         varchar(100),
    intentos_fallidos  smallint     not null default 0 check (intentos_fallidos >= 0),
    bloqueado_hasta    timestamptz,
    debe_cambiar_clave boolean      not null default true,
    run                varchar(12)  unique,
    nombre             varchar(150) not null,
    cargo              varchar(100),
    region_id          bigint,
    activo             boolean      not null default true,
    aprobado_en        timestamptz,
    aprobado_por       bigint references acceso.usuario (id),
    -- creado_por es nulo solo en el primer Administrador, que crea el sistema (D-P3-5)
    creado_en          timestamptz  not null,
    creado_por         bigint,
    actualizado_en     timestamptz,
    actualizado_por    bigint,
    version            int          not null default 0,
    eliminado_en       timestamptz,
    eliminado_por      bigint
);

create index usuario_aprobado_por_idx on acceso.usuario (aprobado_por);

create table acceso.perfil (
    id          bigint generated always as identity primary key,
    nombre      varchar(60)  not null unique,
    descripcion varchar(200)
);

create table acceso.usuario_perfil (
    usuario_id bigint not null references acceso.usuario (id),
    perfil_id  bigint not null references acceso.perfil (id),
    primary key (usuario_id, perfil_id)
);

create index usuario_perfil_perfil_idx on acceso.usuario_perfil (perfil_id);

-- Perfiles confirmados (sección 4 y 10.8 del DRS)
insert into acceso.perfil (nombre, descripcion) values
    ('Administrador', 'Usuarios, perfiles, catálogos y parámetros'),
    ('Supervisor', 'Revisión y aprobación de solicitudes'),
    ('Contador', 'Pagos, aportes, descuentos y conciliación');
