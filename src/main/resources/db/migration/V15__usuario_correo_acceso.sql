-- Módulo acceso, E2-P1.6 (D-E2-P1-3): el correo al que se envían las contraseñas temporales es propio del usuario y
-- solo se escribe desde Usuarios. Antes se leía de persona.correo_institucional, que desde E2-P1 también se edita en la
-- ficha de afiliado: quien pudiera editar una ficha podría haberse enviado la contraseña de otra persona.

alter table acceso.usuario add column correo_acceso varchar(150);

-- Una sola vez: los usuarios existentes conservan el correo al que se les enviaba hasta ahora
update acceso.usuario u
set correo_acceso = p.correo_institucional
from persona.persona p
where p.id = u.persona_id;
