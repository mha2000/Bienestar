-- Cargas del afiliado y sus prórrogas (E2-P5; RF-CAR-001 y RF-CAR-002; RN-012, RN-032, RN-033; plan docs/plan-E2-P5.md).
-- Una carga es una persona que depende de un afiliado. Queda PENDIENTE hasta que la Jefatura la aprueba; una carga
-- rechazada se corrige y vuelve a PENDIENTE. La resolución de la REX es obligatoria (D-E2-P5-4: también el término).
-- El respaldo (el documento de la REX) está en documento.documento, con entidad beneficiario.
-- Una persona es carga de un solo afiliado a la vez, mientras esté pendiente o aprobada (S-6).

create table afiliado.beneficiario (
    id              bigint generated always as identity primary key,
    afiliado_id     bigint      not null references afiliado.afiliado (id),
    persona_id      bigint      not null references persona.persona (id),
    parentesco_id   bigint      not null references catalogo.parentesco (id),
    estado          varchar(10) not null check (estado in ('PENDIENTE', 'APROBADA', 'RECHAZADA')),
    rex             varchar(60) not null,
    fecha_inicio    date        not null,
    fecha_termino   date        not null,
    resuelta_por    bigint,
    resuelta_en     timestamptz,
    motivo          varchar(300),
    creado_en       timestamptz not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint beneficiario_afiliado_persona_uk unique (afiliado_id, persona_id),
    constraint beneficiario_fechas_ck check (fecha_termino >= fecha_inicio),
    constraint beneficiario_resolucion_ck check ((estado = 'PENDIENTE') = (resuelta_en is null)),
    constraint beneficiario_motivo_ck check (estado <> 'RECHAZADA' or motivo is not null)
);

create unique index beneficiario_persona_activa_uk on afiliado.beneficiario (persona_id)
    where estado in ('PENDIENTE', 'APROBADA');
create index beneficiario_afiliado_idx on afiliado.beneficiario (afiliado_id);
create index beneficiario_termino_idx on afiliado.beneficiario (fecha_termino);

-- La prórroga amplía el término de una carga aprobada; vale cuando la aprueba la Jefatura (D-E2-P5-3).
create table afiliado.prorroga (
    id              bigint generated always as identity primary key,
    beneficiario_id bigint      not null references afiliado.beneficiario (id),
    rex             varchar(60) not null,
    fecha_termino   date        not null,
    estado          varchar(10) not null check (estado in ('PENDIENTE', 'APROBADA', 'RECHAZADA')),
    resuelta_por    bigint,
    resuelta_en     timestamptz,
    motivo          varchar(300),
    creado_en       timestamptz not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint prorroga_resolucion_ck check ((estado = 'PENDIENTE') = (resuelta_en is null)),
    constraint prorroga_motivo_ck check (estado <> 'RECHAZADA' or motivo is not null)
);

create index prorroga_beneficiario_idx on afiliado.prorroga (beneficiario_id);
create unique index prorroga_pendiente_uk on afiliado.prorroga (beneficiario_id) where estado = 'PENDIENTE';
