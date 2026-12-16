-- Módulo afiliado, E2-P1: afiliados (RF-AFI-002, RF-AFI-005; sección 10.6 del DRS; plan docs/plan-E2-P1.md).
-- Se agrega region_id, copia controlada de la región de la comuna de su unidad (D-E2-3), y el motivo de anulación
-- (S-2). Las FK hacia otros esquemas son solo de integridad (A-5).

create schema afiliado;

create table afiliado.afiliado (
    id                          bigint generated always as identity primary key,
    persona_id                  bigint      not null references persona.persona (id),
    institucion_id              bigint      references catalogo.institucion (id),
    unidad_id                   bigint      references catalogo.unidad (id),
    region_id                   bigint      references catalogo.region (id),
    rol_mineduc                 varchar(15),
    sub_rol                     varchar(10),
    programa_id                 bigint      references catalogo.programa (id),
    estado_afiliacion           varchar(12) not null check (estado_afiliacion in ('VIGENTE', 'RENUNCIADO', 'FALLECIDO')),
    situacion_laboral           varchar(10) check (situacion_laboral in ('ACTIVO', 'JUBILADO')),
    moroso                      boolean     not null default false,
    habilitado                  boolean     not null default true,
    calidad_juridica            varchar(10) check (calidad_juridica in ('PLANTA', 'CONTRATA')),
    escalafon                   varchar(15) check (escalafon in
        ('DIRECTIVO', 'PROFESIONAL', 'TECNICO', 'ADMINISTRATIVO', 'AUXILIAR')),
    grado                       smallint    check (grado between 1 and 99),
    asignacion_profesional      boolean,
    -- Se crean para que la importación no pierda el dato; no se muestran hasta resolver PA-07 (S-6)
    indicador_titulo            smallint,
    serbima                     boolean,
    estado_civil                varchar(10) check (estado_civil in ('SOLTERO', 'CASADO', 'VIUDO', 'OTRO')),
    institucion_previsional_id  bigint      references catalogo.institucion_previsional (id),
    institucion_salud_id        bigint      references catalogo.institucion_salud (id),
    destacado_en                varchar(254),
    fecha_ingreso_institucion   date,
    fecha_afiliacion            date,
    fecha_continuidad           date,
    fecha_renuncia              date,
    -- RN-049: falso marca al jubilado que no estuvo afiliado antes de jubilar
    afiliado_antes_de_jubilar   boolean,
    creado_en                   timestamptz not null,
    creado_por                  bigint,
    actualizado_en              timestamptz,
    actualizado_por             bigint,
    version                     int not null default 0,
    eliminado_en                timestamptz,
    eliminado_por               bigint,
    motivo_anulacion            varchar(300),
    constraint afiliado_anulacion_ck check ((eliminado_en is null) = (motivo_anulacion is null))
);

-- Una persona tiene a lo más una afiliación vigente; las anuladas no cuentan
create unique index afiliado_persona_vigente_uk on afiliado.afiliado (persona_id)
    where estado_afiliacion = 'VIGENTE' and eliminado_en is null;
create index afiliado_persona_idx on afiliado.afiliado (persona_id);
create index afiliado_estado_idx on afiliado.afiliado (estado_afiliacion);
create index afiliado_unidad_idx on afiliado.afiliado (unidad_id);
create index afiliado_region_idx on afiliado.afiliado (region_id);
create index afiliado_institucion_idx on afiliado.afiliado (institucion_id);
create index afiliado_programa_idx on afiliado.afiliado (programa_id);
create index afiliado_prevision_idx on afiliado.afiliado (institucion_previsional_id);
create index afiliado_salud_idx on afiliado.afiliado (institucion_salud_id);
