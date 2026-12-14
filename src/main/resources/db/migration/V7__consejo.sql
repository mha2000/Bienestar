-- Módulo consejo: sesiones, asistencia, actas y acuerdos del Consejo Administrativo (RF-CSJ-001 y 002; sección 10.4
-- del DRS). consejo.sesion_integrante se agrega al modelo por D-P5-2: los integrantes se escriben en cada sesión,
-- con nombre y representación, y se marca quién asistió. Nada se elimina (S-4), por eso no hay borrado lógico.

create schema consejo;

create table consejo.sesion (
    id                    bigint generated always as identity primary key,
    anio                  smallint    not null,
    numero                int         not null check (numero > 0),
    fecha                 date        not null,
    tipo                  varchar(15) not null check (tipo in ('ORDINARIA', 'EXTRAORDINARIA')),
    integrantes           smallint    not null check (integrantes > 0),
    asistentes            smallint    not null check (asistentes >= 0),
    acta_documento_id     bigint references documento.documento (id),
    aprobada_en_sesion_id bigint references consejo.sesion (id),
    creado_en             timestamptz not null,
    creado_por            bigint,
    actualizado_en        timestamptz,
    actualizado_por       bigint,
    version               int not null default 0,
    constraint sesion_anio_numero_uk unique (anio, numero),
    constraint sesion_asistentes_ck check (asistentes <= integrantes),
    -- S-1: el año de la sesión es el de su fecha
    constraint sesion_anio_ck check (anio = extract(year from fecha)),
    constraint sesion_aprobada_ck check (aprobada_en_sesion_id <> id)
);

create index sesion_fecha_idx on consejo.sesion (fecha);
create index sesion_acta_idx on consejo.sesion (acta_documento_id);
create index sesion_aprobada_idx on consejo.sesion (aprobada_en_sesion_id);

-- Integrantes de una sesión, en el orden en que se registran; su PK es la sesión y el orden (D-P5-2).
create table consejo.sesion_integrante (
    sesion_id      bigint       not null references consejo.sesion (id),
    orden          int          not null check (orden >= 0),
    nombre         varchar(120) not null,
    representacion varchar(80),
    asistio        boolean      not null,
    primary key (sesion_id, orden)
);

create table consejo.acuerdo (
    id              bigint generated always as identity primary key,
    sesion_id       bigint      not null references consejo.sesion (id),
    numero          smallint    not null check (numero > 0),
    materia         varchar(30) not null,
    texto           text        not null,
    creado_en       timestamptz not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint acuerdo_sesion_numero_uk unique (sesion_id, numero)
);
