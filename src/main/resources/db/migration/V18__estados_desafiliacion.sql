-- Módulo afiliado, E2-P3: estados, morosidad, habilitación y desafiliación (RF-AFI-003, RF-AFI-004; plan docs/plan-E2-P3.md).
-- Solo agrega tablas y amplía una restricción. Las FK hacia otros esquemas son solo de integridad (A-5).

-- S-1: «Desafiliado» para las bajas que no son renuncia ni fallecimiento
alter table afiliado.afiliado drop constraint afiliado_estado_afiliacion_check;
alter table afiliado.afiliado add constraint afiliado_estado_afiliacion_check
    check (estado_afiliacion in ('VIGENTE', 'RENUNCIADO', 'FALLECIDO', 'DESAFILIADO'));

-- Una fila por cada cambio de estado, de morosidad o de habilitación (RF-AFI-003)
create table afiliado.estado_historial (
    id              bigint generated always as identity primary key,
    afiliado_id     bigint       not null references afiliado.afiliado (id),
    atributo        varchar(20)  not null check (atributo in ('ESTADO', 'MOROSIDAD', 'HABILITACION')),
    valor_anterior  varchar(30),
    valor_nuevo     varchar(30)  not null,
    motivo          varchar(300),
    cambiado_en     timestamptz  not null,
    cambiado_por    bigint
);
create index estado_historial_afiliado_idx on afiliado.estado_historial (afiliado_id, cambiado_en);

-- Solicitud, resolución y baja de un afiliado (RF-AFI-004). La renuncia exige solicitud, acuerdo del Consejo y
-- resolución ACEPTA antes de fijar la fecha de baja; el servicio lo valida.
create table afiliado.desafiliacion (
    id               bigint generated always as identity primary key,
    folio_anio       smallint     not null,
    folio            int          not null check (folio > 0),
    afiliado_id      bigint       not null references afiliado.afiliado (id),
    motivo           varchar(30)  not null check (motivo in
        ('RENUNCIA', 'FALLECIMIENTO', 'DESVINCULACION', 'NO_PAGO_APORTE', 'PERMISO_SIN_GOCE', 'OTRO')),
    detalle          varchar(300),
    fecha_solicitud  date,
    documento_id     bigint       references documento.documento (id),
    acuerdo_id       bigint       references consejo.acuerdo (id),
    resolucion       varchar(10)  check (resolucion in ('ACEPTA', 'RECHAZA')),
    fecha            date,
    creado_en        timestamptz  not null,
    creado_por       bigint,
    actualizado_en   timestamptz,
    actualizado_por  bigint,
    version          int          not null default 0,
    constraint desafiliacion_folio_uk unique (folio_anio, folio),
    constraint desafiliacion_detalle_ck check (motivo <> 'OTRO' or detalle is not null),
    -- la baja (fecha) solo existe con motivo distinto de renuncia o con la renuncia aceptada
    constraint desafiliacion_renuncia_ck check (motivo <> 'RENUNCIA' or fecha is null or resolucion = 'ACEPTA')
);
create index desafiliacion_afiliado_idx on afiliado.desafiliacion (afiliado_id);
-- Una renuncia pendiente de resolución por afiliado
create unique index desafiliacion_renuncia_pendiente_uk on afiliado.desafiliacion (afiliado_id)
    where motivo = 'RENUNCIA' and resolucion is null;
