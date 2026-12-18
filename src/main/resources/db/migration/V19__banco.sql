-- Catálogo de bancos (E2-P4.1, D-E2-4, D-E2-P4-1). Semilla de la lista pública de la CMF: «Bancos», entidades
-- fiscalizadas (https://www.cmfchile.cl/cmf/principal/Entidades-Fiscalizadas/Bancos-e-Instituciones-Financieras/Bancos/),
-- consultada el 18-12-2026; copia en docs/fuentes/cmf-bancos-2026-12-18.html. El código es el código SBIF que publica la
-- página, con tres cifras (la página muestra 62 y 63 sin el cero inicial). Un banco nuevo o fusionado se agrega o se
-- desactiva por pantalla, con auditoría (RN-032).

create table catalogo.banco (
    id              bigint generated always as identity primary key,
    codigo          varchar(3)  not null check (codigo ~ '^[0-9]{3}$'),
    nombre          varchar(80) not null,
    activo          boolean     not null default true,
    creado_en       timestamptz not null,
    creado_por      bigint,
    actualizado_en  timestamptz,
    actualizado_por bigint,
    version         int not null default 0,
    constraint banco_codigo_uk unique (codigo),
    constraint banco_nombre_uk unique (nombre)
);

insert into catalogo.banco (codigo, nombre, creado_en) values
    ('001', 'Banco de Chile', now()),
    ('009', 'Banco Internacional', now()),
    ('012', 'Banco del Estado de Chile', now()),
    ('014', 'Scotiabank Chile', now()),
    ('016', 'Banco de Crédito e Inversiones', now()),
    ('028', 'Banco BICE', now()),
    ('031', 'HSBC Bank (Chile)', now()),
    ('037', 'Banco Santander-Chile', now()),
    ('039', 'Banco Itaú Chile', now()),
    ('041', 'JP Morgan Chase Bank, N. A.', now()),
    ('051', 'Banco Falabella', now()),
    ('053', 'Banco Ripley', now()),
    ('055', 'Banco Consorcio', now()),
    ('059', 'Banco BTG Pactual Chile', now()),
    ('060', 'China Construction Bank, Agencia en Chile', now()),
    ('061', 'Bank of China, Agencia en Chile', now()),
    ('062', 'Tanner Banco Digital', now()),
    ('063', 'Tenpo Bank Chile', now());
