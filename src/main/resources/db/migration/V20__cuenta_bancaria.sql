-- Cuenta bancaria del afiliado (E2-P4.2; RF-AFI-006, RN-040, RN-046, RN-055; S-1 y S-3 del plan).
-- Una cuenta aprobada en uso por afiliado; las anteriores quedan como historial (REEMPLAZADA). Una cuenta nueva o
-- cambiada queda PENDIENTE hasta que la apruebe el Jefe de Finanzas, que no es quien la registró; mientras tanto sigue
-- en uso la aprobada anterior. creado_por es quien la registró; resuelta_por y resuelta_en, quien la aprobó o rechazó.

create table afiliado.cuenta_bancaria (
    id              bigint generated always as identity primary key,
    afiliado_id     bigint      not null references afiliado.afiliado (id),
    banco_id        bigint      not null references catalogo.banco (id),
    tipo            varchar(12) not null check (tipo in ('CORRIENTE', 'VISTA', 'AHORRO', 'CUENTA_RUT')),
    numero          varchar(20) not null check (numero ~ '^[0-9]{6,20}$'),
    estado          varchar(12) not null check (estado in ('PENDIENTE', 'APROBADA', 'RECHAZADA', 'REEMPLAZADA')),
    resuelta_por    bigint,
    resuelta_en     timestamptz,
    motivo          varchar(300),
    creado_en       timestamptz not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint cuenta_resolucion_ck check ((estado = 'PENDIENTE') = (resuelta_en is null)),
    constraint cuenta_motivo_ck check (estado <> 'RECHAZADA' or motivo is not null)
);

create index cuenta_afiliado_idx on afiliado.cuenta_bancaria (afiliado_id, id desc);
create unique index cuenta_pendiente_uk on afiliado.cuenta_bancaria (afiliado_id) where estado = 'PENDIENTE';
create unique index cuenta_en_uso_uk on afiliado.cuenta_bancaria (afiliado_id) where estado = 'APROBADA';
