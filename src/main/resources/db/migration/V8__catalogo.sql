-- Módulo catalogo, parte P6A: catálogos simples (RF-CAT-001; sección 10.5 del DRS). Todos los catálogos tienen
-- activo (D-P6-3): un valor desactivado no se ofrece, pero se sigue viendo en los registros anteriores (RN-032).
-- Semilla de las listas públicas (D-P6-2), verificadas el 14-12-2026: instituciones de la sección 3.5 del DRS,
-- AFP según la Superintendencia de Pensiones (spensiones.cl, Fiscalización y Regulación) e Isapres abiertas según
-- la Superintendencia de Salud (superdesalud.gob.cl/registro/isapres); las cerradas se agregan por pantalla (S-3).
-- El territorio se siembra en V9.

create schema catalogo;

create table catalogo.region (
    id              bigint generated always as identity primary key,
    codigo          varchar(3)  not null,
    nombre          varchar(80) not null,
    activo          boolean     not null default true,
    creado_en       timestamptz not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint region_codigo_uk unique (codigo),
    constraint region_nombre_uk unique (nombre)
);

create table catalogo.provincia (
    id              bigint generated always as identity primary key,
    region_id       bigint      not null references catalogo.region (id),
    codigo          varchar(3)  not null,
    nombre          varchar(80) not null,
    activo          boolean     not null default true,
    creado_en       timestamptz not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint provincia_region_codigo_uk unique (region_id, codigo)
);

-- D-P6-6: la comuna lleva su código único territorial (CUT)
create table catalogo.comuna (
    id              bigint generated always as identity primary key,
    provincia_id    bigint      not null references catalogo.provincia (id),
    codigo          varchar(5)  not null,
    nombre          varchar(80) not null,
    activo          boolean     not null default true,
    creado_en       timestamptz not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint comuna_codigo_uk unique (codigo),
    constraint comuna_provincia_nombre_uk unique (provincia_id, nombre)
);

create table catalogo.institucion (
    id              bigint generated always as identity primary key,
    nombre          varchar(120) not null,
    activo          boolean      not null default true,
    creado_en       timestamptz  not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint institucion_nombre_uk unique (nombre)
);

create table catalogo.unidad (
    id              bigint generated always as identity primary key,
    codigo          varchar(10)  not null,
    institucion_id  bigint references catalogo.institucion (id),
    comuna_id       bigint references catalogo.comuna (id),
    nombre          varchar(150) not null,
    direccion       varchar(200),
    telefono        varchar(20),
    activo          boolean      not null default true,
    creado_en       timestamptz  not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint unidad_codigo_uk unique (codigo)
);

create table catalogo.institucion_previsional (
    id              bigint generated always as identity primary key,
    regimen         varchar(3)  not null check (regimen in ('AFP', 'IPS')),
    nombre          varchar(80) not null,
    activo          boolean     not null default true,
    creado_en       timestamptz not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint institucion_previsional_uk unique (regimen, nombre)
);

create table catalogo.institucion_salud (
    id              bigint generated always as identity primary key,
    sistema         varchar(6)  not null check (sistema in ('FONASA', 'ISAPRE')),
    nombre          varchar(80) not null,
    activo          boolean     not null default true,
    creado_en       timestamptz not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint institucion_salud_nombre_uk unique (nombre)
);

create table catalogo.parentesco (
    id              bigint generated always as identity primary key,
    nombre          varchar(40) not null,
    activo          boolean     not null default true,
    creado_en       timestamptz not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint parentesco_nombre_uk unique (nombre)
);

-- Programa presupuestario o centro de costo
create table catalogo.programa (
    id              bigint generated always as identity primary key,
    codigo          varchar(5)   not null,
    nombre          varchar(100),
    activo          boolean      not null default true,
    creado_en       timestamptz  not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint programa_codigo_uk unique (codigo)
);

-- Toda FK lleva índice (convención del diseño)
create index provincia_region_idx on catalogo.provincia (region_id);
create index comuna_provincia_idx on catalogo.comuna (provincia_id);
create index unidad_institucion_idx on catalogo.unidad (institucion_id);
create index unidad_comuna_idx on catalogo.unidad (comuna_id);

insert into catalogo.institucion (nombre, creado_en) values
    ('Subsecretaría de Educación', now()),
    ('Subsecretaría de Educación Parvularia', now()),
    ('Subsecretaría de Educación Superior', now()),
    ('Ministerio de la Cultura', now()),
    ('Dirección de Educación Pública', now());

insert into catalogo.institucion_previsional (regimen, nombre, creado_en) values
    ('AFP', 'Capital', now()),
    ('AFP', 'Cuprum', now()),
    ('AFP', 'Habitat', now()),
    ('AFP', 'Modelo', now()),
    ('AFP', 'PlanVital', now()),
    ('AFP', 'ProVida', now()),
    ('AFP', 'Uno', now()),
    ('IPS', 'Instituto de Previsión Social', now());

insert into catalogo.institucion_salud (sistema, nombre, creado_en) values
    ('FONASA', 'Fonasa', now()),
    ('ISAPRE', 'Banmédica', now()),
    ('ISAPRE', 'Colmena Golden Cross', now()),
    ('ISAPRE', 'Consalud', now()),
    ('ISAPRE', 'Cruz Blanca', now()),
    ('ISAPRE', 'Esencial', now()),
    ('ISAPRE', 'Nueva Masvida', now()),
    ('ISAPRE', 'Vida Tres', now());
