-- Módulo auditoria: registro de eventos, solo inserción (RF-ACC-005, RNF-008; sección 10.4 del DRS).

create schema auditoria;

create table auditoria.evento (
    id          bigint generated always as identity primary key,
    ocurrido_en timestamptz not null,
    usuario_id  bigint,
    modulo      varchar(20) not null,
    entidad     varchar(60) not null,
    entidad_id  bigint,
    accion      varchar(20) not null,
    antes       jsonb,
    despues     jsonb
);

create index evento_entidad_idx on auditoria.evento (entidad, entidad_id);
create index evento_ocurrido_en_idx on auditoria.evento (ocurrido_en);

-- Los eventos no se modifican ni se borran, tampoco desde fuera de la aplicación.
create function auditoria.rechazar_cambio() returns trigger
    language plpgsql as
$$
begin
    raise exception 'auditoria.evento solo admite inserción' using errcode = 'restrict_violation';
end;
$$;

create trigger evento_sin_cambios
    before update or delete on auditoria.evento
    for each row execute function auditoria.rechazar_cambio();

create trigger evento_sin_truncate
    before truncate on auditoria.evento
    for each statement execute function auditoria.rechazar_cambio();
