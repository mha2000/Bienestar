-- Módulo afiliado, E2-P1.5: copia controlada del RUT y del nombre para buscar, ordenar y paginar en la base sin
-- consultar las tablas de persona (RF-AFI-005, A-5). El módulo la mantiene al día con el evento PersonaModificada.

alter table afiliado.afiliado
    add column rut              varchar(12),
    add column nombres          varchar(100),
    add column apellido_paterno varchar(60),
    add column apellido_materno varchar(60);

-- Una sola vez, para los afiliados registrados antes de esta migración
update afiliado.afiliado a
set rut = p.rut, nombres = p.nombres, apellido_paterno = p.apellido_paterno, apellido_materno = p.apellido_materno
from persona.persona p
where p.id = a.persona_id;

alter table afiliado.afiliado
    alter column rut set not null,
    alter column nombres set not null;

-- Apellidos y nombres en minúsculas y sin tildes, para buscar y ordenar. Sin la extensión unaccent; las mayúsculas
-- acentuadas van en la lista porque lower() no las convierte con todas las configuraciones regionales.
alter table afiliado.afiliado
    add column nombre_busqueda text generated always as (
        translate(lower(coalesce(apellido_paterno, '') || ' ' || coalesce(apellido_materno, '') || ' ' || nombres),
                  'áàäâéèëêíìïîóòöôúùüûñÁÀÄÂÉÈËÊÍÌÏÎÓÒÖÔÚÙÜÛÑ',
                  'aaaaeeeeiiiioooouuuunaaaaeeeeiiiioooouuuun')) stored;

create index afiliado_nombre_busqueda_idx on afiliado.afiliado (nombre_busqueda);
create index afiliado_rut_idx on afiliado.afiliado (rut);
