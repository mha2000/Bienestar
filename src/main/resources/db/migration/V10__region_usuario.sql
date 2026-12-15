-- Región del usuario (D-P4-3) y perfil Coordinación regional (D-P6-5, RN-028), en P6A.
-- La columna acceso.usuario.region_id existe desde V3; ahora tiene su FK hacia catalogo.region (A-5: integridad
-- entre esquemas, sin consultas ni relaciones JPA entre módulos).

alter table acceso.usuario
    add constraint usuario_region_fk foreign key (region_id) references catalogo.region (id);
create index usuario_region_idx on acceso.usuario (region_id);

insert into acceso.perfil (nombre, descripcion) values
    ('Coordinación regional', 'Consulta los datos de su región y gestiona la sala cuna regional');

-- Columna COO de la matriz de permisos 0.4. El alcance R exige que el usuario tenga región; el filtro de datos
-- por región (C-02) se aplica en cada módulo cuando exista.
insert into acceso.perfil_permiso (perfil_id, modulo_codigo, consultar, crear, modificar, eliminar, aprobar, exportar,
                                   alcance)
select p.id, v.modulo,
       position('V' in v.permisos) > 0, position('C' in v.permisos) > 0, position('M' in v.permisos) > 0,
       position('N' in v.permisos) > 0, position('X' in v.permisos) > 0, position('E' in v.permisos) > 0,
       v.alcance
from (values
    ('CAT', 'V', 'T'), ('AFI', 'V', 'R'), ('CAR', 'V', 'R'), ('BEN', 'V', 'R'), ('CON', 'V', 'R'),
    ('SCJ', 'VCM', 'R'), ('REP', 'V', 'R')
) as v (modulo, permisos, alcance)
join acceso.perfil p on p.nombre = 'Coordinación regional';
