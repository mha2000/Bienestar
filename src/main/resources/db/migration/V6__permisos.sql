-- Permisos por perfil y módulo (RF-ACC-004; sección 4 del DRS; matriz de permisos 0.3).
-- Además del CRUD del modelo, Aprobar, Exportar y Alcance (D-P4-1).

create table acceso.modulo (
    codigo varchar(3)  primary key,
    nombre varchar(80) not null
);

insert into acceso.modulo (codigo, nombre) values
    ('ACC', 'Accesos, usuarios y perfiles'),
    ('CAT', 'Catálogos y parámetros'),
    ('CSJ', 'Consejo Administrativo: sesiones, actas y acuerdos'),
    ('AFI', 'Afiliados'),
    ('CAR', 'Cargas'),
    ('BEN', 'Solicitud de beneficios y subsidios'),
    ('PAG', 'Pagos'),
    ('DES', 'Aportes y descuentos'),
    ('PRE', 'Préstamos'),
    ('SEG', 'Seguro complementario'),
    ('CON', 'Convenios'),
    ('CNB', 'Conciliación bancaria y contabilidad'),
    ('SCJ', 'Sala cuna y jardín infantil'),
    ('CER', 'Certificados y firma electrónica'),
    ('REP', 'Reportes, consultas y SLA');

create table acceso.perfil_permiso (
    perfil_id     bigint     not null references acceso.perfil (id),
    modulo_codigo varchar(3) not null references acceso.modulo (codigo),
    consultar     boolean    not null default false,
    crear         boolean    not null default false,
    modificar     boolean    not null default false,
    eliminar      boolean    not null default false,
    aprobar       boolean    not null default false,
    exportar      boolean    not null default false,
    alcance       char(1)    not null default 'T' check (alcance in ('T', 'R', 'P')),
    primary key (perfil_id, modulo_codigo)
);

create index perfil_permiso_modulo_idx on acceso.perfil_permiso (modulo_codigo);

-- Perfiles del 14-12-2026: se renombran (los usuarios que ya los tienen los conservan) y se agregan los nuevos
update acceso.perfil
set nombre = 'Jefatura de Bienestar',
    descripcion = 'Valida el proceso: aprueba afiliación, cargas y beneficios, firma resoluciones y aprueba pagos'
where nombre = 'Supervisor';

update acceso.perfil
set nombre = 'Finanzas',
    descripcion = 'Genera pagos, actualiza cuentas de transferencia, aportes, descuentos y conciliación'
where nombre = 'Contador';

insert into acceso.perfil (nombre, descripcion) values
    ('Beneficios', 'Registra afiliados y cargas, y crea, modifica y aprueba solicitudes'),
    ('Jefe de Finanzas', 'Aprueba cuentas bancarias y pagos, y envía al banco el listado de transferencias');

-- Permisos por defecto de la matriz 0.3 (V ver, C crear, M modificar, N anular, X aprobar, E exportar),
-- con la aprobación de ingreso de la Jefatura de Bienestar (D-P4-2) y la exportación de las jefaturas (D-P4-5).
-- Finanzas modifica en AFI solo la cuenta de transferencia (C-07): se controla en el módulo de afiliados.
insert into acceso.perfil_permiso (perfil_id, modulo_codigo, consultar, crear, modificar, eliminar, aprobar, exportar)
select p.id, v.modulo,
       position('V' in v.permisos) > 0, position('C' in v.permisos) > 0, position('M' in v.permisos) > 0,
       position('N' in v.permisos) > 0, position('X' in v.permisos) > 0, position('E' in v.permisos) > 0
from (values
    ('Administrador', 'ACC', 'VCMN'), ('Administrador', 'CAT', 'VCMN'), ('Administrador', 'CSJ', 'V'),
    ('Administrador', 'AFI', 'VCMN'), ('Administrador', 'CAR', 'VCMN'), ('Administrador', 'BEN', 'V'),
    ('Administrador', 'PAG', 'V'), ('Administrador', 'DES', 'V'), ('Administrador', 'PRE', 'V'),
    ('Administrador', 'SEG', 'V'), ('Administrador', 'CON', 'VCMN'), ('Administrador', 'SCJ', 'V'),
    ('Administrador', 'CER', 'VCMN'), ('Administrador', 'REP', 'V'),

    ('Jefatura de Bienestar', 'ACC', 'VXE'), ('Jefatura de Bienestar', 'CAT', 'VE'),
    ('Jefatura de Bienestar', 'CSJ', 'VCME'), ('Jefatura de Bienestar', 'AFI', 'VCMXE'),
    ('Jefatura de Bienestar', 'CAR', 'VCMXE'), ('Jefatura de Bienestar', 'BEN', 'VCMNXE'),
    ('Jefatura de Bienestar', 'PAG', 'VXE'), ('Jefatura de Bienestar', 'DES', 'VE'),
    ('Jefatura de Bienestar', 'PRE', 'VCME'), ('Jefatura de Bienestar', 'SEG', 'VE'),
    ('Jefatura de Bienestar', 'CON', 'VCME'), ('Jefatura de Bienestar', 'CNB', 'VE'),
    ('Jefatura de Bienestar', 'SCJ', 'VCME'), ('Jefatura de Bienestar', 'CER', 'VCXE'),
    ('Jefatura de Bienestar', 'REP', 'VE'),

    ('Beneficios', 'CAT', 'V'), ('Beneficios', 'CSJ', 'VC'), ('Beneficios', 'AFI', 'VCM'),
    ('Beneficios', 'CAR', 'VCM'), ('Beneficios', 'BEN', 'VCMX'), ('Beneficios', 'PAG', 'V'),
    ('Beneficios', 'DES', 'V'), ('Beneficios', 'PRE', 'VC'), ('Beneficios', 'SEG', 'V'),
    ('Beneficios', 'CON', 'VC'), ('Beneficios', 'SCJ', 'VC'), ('Beneficios', 'CER', 'VC'),
    ('Beneficios', 'REP', 'V'),

    ('Finanzas', 'CAT', 'V'), ('Finanzas', 'CSJ', 'V'), ('Finanzas', 'AFI', 'V'), ('Finanzas', 'CAR', 'V'),
    ('Finanzas', 'BEN', 'V'), ('Finanzas', 'PAG', 'VCM'), ('Finanzas', 'DES', 'VCM'), ('Finanzas', 'PRE', 'VM'),
    ('Finanzas', 'SEG', 'VCM'), ('Finanzas', 'CON', 'VM'), ('Finanzas', 'CNB', 'VCM'), ('Finanzas', 'SCJ', 'VM'),
    ('Finanzas', 'CER', 'V'), ('Finanzas', 'REP', 'V'),

    ('Jefe de Finanzas', 'AFI', 'VXE'), ('Jefe de Finanzas', 'PAG', 'VXE')
) as v (perfil, modulo, permisos)
join acceso.perfil p on p.nombre = v.perfil;
