-- Módulo persona, E2-P1.6 (D-E2-P1-4): primer correo registrado de cada persona. A esa dirección se avisa cuando cambian
-- sus datos personales. Se fija una vez y ninguna pantalla lo modifica, para que quien cambie el correo no pueda desviar
-- también el aviso.

alter table persona.persona add column primer_correo varchar(150);

-- Una sola vez: para las personas existentes, el correo que tienen hoy es el primero que se conoce
update persona.persona set primer_correo = coalesce(correo_institucional, correo_personal);
