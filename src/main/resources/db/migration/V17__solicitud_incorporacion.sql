-- Módulo afiliado, E2-P2: solicitud de incorporación (RF-AFI-001, RN-050; plan docs/plan-E2-P2.md).
-- La solicitud guarda su propia copia de los datos del formulario en `datos`: a la persona y a la ficha se traspasan
-- solo al registrar la afiliación. RUT y nombres van además en columnas, para listar y buscar. Los adjuntos están en
-- documento.documento, con entidad 'solicitud_incorporacion'.

create table afiliado.solicitud_incorporacion (
    id                     bigint generated always as identity primary key,
    folio_anio             smallint    not null,
    folio                  int         not null check (folio > 0),
    estado                 varchar(15) not null check (estado in
        ('EN_PREPARACION', 'EN_REVISION', 'APROBADA', 'REGISTRADA', 'RECHAZADA')),
    rut                    varchar(12) not null,
    nombres                varchar(100) not null,
    apellido_paterno       varchar(60) not null,
    apellido_materno       varchar(60),
    datos                  jsonb       not null,
    fecha_recepcion        date        not null,
    motivo                 varchar(300),
    enviada_por            bigint,
    fecha_aprobacion       date,
    resuelta_por           bigint,
    fecha_primer_descuento date,
    afiliado_id            bigint      references afiliado.afiliado (id),
    creado_en              timestamptz not null,
    creado_por             bigint      not null,
    actualizado_en         timestamptz,
    actualizado_por        bigint,
    version                int         not null default 0,
    constraint solicitud_incorporacion_folio_uk unique (folio_anio, folio),
    -- D-E2-P2-3: la fecha de aprobación es la de afiliación
    constraint solicitud_incorporacion_aprobacion_ck
        check ((estado in ('APROBADA', 'REGISTRADA')) = (fecha_aprobacion is not null)),
    constraint solicitud_incorporacion_registro_ck check ((estado = 'REGISTRADA') = (afiliado_id is not null)),
    constraint solicitud_incorporacion_rechazo_ck check (estado <> 'RECHAZADA' or motivo is not null)
);

-- S-4: una sola solicitud abierta por persona
create unique index solicitud_incorporacion_abierta_uk on afiliado.solicitud_incorporacion (rut)
    where estado in ('EN_PREPARACION', 'EN_REVISION', 'APROBADA');
create index solicitud_incorporacion_estado_idx on afiliado.solicitud_incorporacion (estado);
create index solicitud_incorporacion_afiliado_idx on afiliado.solicitud_incorporacion (afiliado_id);
