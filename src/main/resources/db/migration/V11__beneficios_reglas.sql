-- Módulo catalogo, parte P6B: nemónicos, beneficios, códigos contables, reglas y topes anuales, parámetros, proceso
-- anual y folios (RF-CAT-002 y RF-CAT-004; secciones 10.1 y 10.5 del DRS; plan docs/plan-E1-P6B.md).
-- Sin semilla (D-P6B-2): estos valores no tienen fuente oficial pública; se cargan por pantalla o con la migración.
-- Prestaciones y coberturas (RF-CAT-003) llegan en P6C (D-P6B-1).
-- Las FK hacia consejo.acuerdo son solo de integridad (A-5): catalogo no consulta las tablas de consejo.

-- S-1: el nemónico se guarda en mayúsculas; único sin distinguir mayúsculas (RF-CAT-002)
create table catalogo.nemonico (
    id              bigint generated always as identity primary key,
    codigo          varchar(12)  not null check (codigo = upper(codigo)),
    nombre          varchar(150) not null,
    activo          boolean      not null default true,
    creado_en       timestamptz  not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0
);
create unique index nemonico_codigo_uk on catalogo.nemonico (lower(codigo));

-- RN-004: la carencia la propone el servicio según el tipo; es editable
create table catalogo.beneficio (
    id              bigint generated always as identity primary key,
    nemonico_id     bigint       not null references catalogo.nemonico (id),
    nombre          varchar(200) not null,
    tipo            varchar(10)  not null check (tipo in ('MEDICO', 'SUBSIDIO')),
    es_catastrofe   boolean      not null default false,
    carencia_meses  smallint     not null check (carencia_meses >= 0),
    activo          boolean      not null default true,
    creado_en       timestamptz  not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0
);
create unique index beneficio_nemonico_nombre_uk on catalogo.beneficio (nemonico_id, lower(nombre));

create table catalogo.codigo_contable (
    id              bigint generated always as identity primary key,
    codigo          varchar(10)  not null,
    descripcion     varchar(150) not null,
    activo          boolean      not null default true,
    creado_en       timestamptz  not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint codigo_contable_codigo_uk unique (codigo)
);

-- RN-008: reglas por año y versiones; la superposición de vigencias por (beneficio, sistema) la valida el servicio
-- con bloqueo, sin btree_gist (S-6). Sistema nulo: subsidio que no depende de salud. Montos en pesos.
create table catalogo.beneficio_regla (
    id                    bigint generated always as identity primary key,
    beneficio_id          bigint        not null references catalogo.beneficio (id),
    sistema_salud         varchar(6)    check (sistema_salud in ('FONASA', 'ISAPRE')),
    anio                  smallint      not null,
    porcentaje            numeric(5, 2) check (porcentaje between 0 and 100),
    tope_beneficio        numeric(12, 0) check (tope_beneficio >= 0),
    tope_anual            numeric(12, 0) check (tope_anual >= 0),
    tope_por_valor_pagado boolean       not null default false,
    vigente_desde         date          not null,
    vigente_hasta         date,
    acuerdo_id            bigint        references consejo.acuerdo (id),
    creado_en             timestamptz   not null,
    creado_por            bigint,
    actualizado_en        timestamptz,
    actualizado_por       bigint,
    version               int not null default 0,
    constraint beneficio_regla_vigencia_ck check (vigente_hasta is null or vigente_hasta >= vigente_desde),
    constraint beneficio_regla_anio_ck check (extract(year from vigente_desde) = anio
        and (vigente_hasta is null or extract(year from vigente_hasta) = anio))
);
create index beneficio_regla_beneficio_ix on catalogo.beneficio_regla (beneficio_id, sistema_salud, anio);
create index beneficio_regla_acuerdo_ix on catalogo.beneficio_regla (acuerdo_id);

-- Uno o más códigos contables por regla, con uno solo predeterminado (RF-CAT-002)
create table catalogo.beneficio_regla_cuenta (
    beneficio_regla_id bigint  not null references catalogo.beneficio_regla (id),
    codigo_contable_id bigint  not null references catalogo.codigo_contable (id),
    predeterminada     boolean not null default false,
    primary key (beneficio_regla_id, codigo_contable_id)
);
create index beneficio_regla_cuenta_codigo_ix on catalogo.beneficio_regla_cuenta (codigo_contable_id);
create unique index beneficio_regla_cuenta_predeterminada_uk on catalogo.beneficio_regla_cuenta (beneficio_regla_id)
    where predeterminada;

-- RN-056 y S-5: sin lista fija de códigos; letras mayúsculas, números y guion bajo
create table catalogo.parametro (
    id              bigint generated always as identity primary key,
    codigo          varchar(40)    not null check (codigo ~ '^[A-Z][A-Z0-9_]*$'),
    valor           numeric(14, 4) not null,
    vigente_desde   date           not null,
    vigente_hasta   date,
    definido_por    varchar(80),
    acuerdo_id      bigint         references consejo.acuerdo (id),
    creado_en       timestamptz    not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint parametro_codigo_desde_uk unique (codigo, vigente_desde),
    constraint parametro_vigencia_ck check (vigente_hasta is null or vigente_hasta >= vigente_desde)
);
create index parametro_acuerdo_ix on catalogo.parametro (acuerdo_id);

-- RN-011: los beneficios se entregan dentro de un proceso anual abierto. S-4: puede haber dos años abiertos
create table catalogo.proceso_anual (
    id              bigint generated always as identity primary key,
    anio            smallint    not null,
    abierto_en      date,
    cerrado_en      date,
    creado_en       timestamptz not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint proceso_anual_anio_uk unique (anio),
    constraint proceso_anual_fechas_ck check (cerrado_en is null or (abierto_en is not null and cerrado_en >= abierto_en))
);

-- PA-18: folio secuencial y anual, con un contador independiente por proceso (sección 10.1 del DRS)
create table catalogo.folio_secuencia (
    proceso varchar(30) not null check (proceso in ('SOLICITUD_INCORPORACION', 'DESAFILIACION', 'SOLICITUD',
        'NOMINA', 'EGRESO', 'PRESTAMO', 'CONVENIO_SOLICITUD', 'POSTULACION')),
    anio    smallint    not null references catalogo.proceso_anual (anio),
    ultimo  int         not null default 0 check (ultimo >= 0),
    primary key (proceso, anio)
);
create index folio_secuencia_anio_ix on catalogo.folio_secuencia (anio);
