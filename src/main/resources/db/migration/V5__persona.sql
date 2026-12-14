-- Módulo persona: persona mínima (sección 10.4 del DRS; D-P3-1). persona.direccion y persona.contacto se
-- crean con afiliados, porque necesitan catalogo.comuna.

create schema persona;

create table persona.persona (
    id                   bigint generated always as identity primary key,
    rut                  varchar(12) unique,
    nombres              varchar(100) not null,
    apellido_paterno     varchar(60),
    apellido_materno     varchar(60),
    nombre_origen        varchar(254),
    fecha_nacimiento     date,
    sexo                 char(1) check (sexo in ('F', 'M')),
    correo_personal      varchar(150),
    correo_institucional varchar(150),
    creado_en            timestamptz not null,
    creado_por           bigint,
    actualizado_en       timestamptz,
    actualizado_por      bigint,
    version              int not null default 0,
    eliminado_en         timestamptz,
    eliminado_por        bigint
);

create index persona_nombre_idx on persona.persona (apellido_paterno, apellido_materno, nombres);

-- Integridad entre esquemas, sin consultas ni relaciones JPA entre módulos (A-5)
alter table acceso.usuario
    add constraint usuario_persona_fk foreign key (persona_id) references persona.persona (id);
create index usuario_persona_idx on acceso.usuario (persona_id);
