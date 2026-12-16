-- Módulo persona, E2-P1: direcciones y contactos de una persona (sección 10.4 del DRS; RF-AFI-002). Borrado lógico
-- (RN-032). Una dirección vigente de cada tipo por persona (S-3 de E2-P1) y varios contactos.

create table persona.direccion (
    id              bigint generated always as identity primary key,
    persona_id      bigint      not null references persona.persona (id),
    tipo            varchar(10) not null check (tipo in ('PARTICULAR', 'LABORAL')),
    calle           varchar(254),
    -- Integridad entre esquemas; persona no consulta las tablas de catalogo (A-5)
    comuna_id       bigint      references catalogo.comuna (id),
    telefono        varchar(140),
    creado_en       timestamptz not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    eliminado_en    timestamptz,
    eliminado_por   bigint
);

create unique index direccion_persona_tipo_uk on persona.direccion (persona_id, tipo) where eliminado_en is null;
create index direccion_persona_idx on persona.direccion (persona_id);
create index direccion_comuna_idx on persona.direccion (comuna_id);

create table persona.contacto (
    id              bigint generated always as identity primary key,
    persona_id      bigint       not null references persona.persona (id),
    nombre          varchar(150) not null,
    correo          varchar(150),
    telefono        varchar(20),
    creado_en       timestamptz  not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    eliminado_en    timestamptz,
    eliminado_por   bigint
);

create index contacto_persona_idx on persona.contacto (persona_id);
