package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.persona.DatosPersona;
import cl.mineduc.bienestar.persona.PersonaModificada;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mantiene al día la copia del nombre con que se busca a cada afiliado (RF-AFI-005). Escucha en la misma transacción
 * en que cambia la persona, venga el cambio de la ficha o de la pantalla de usuarios. El cambio ya queda auditado por
 * persona.
 */
@Component
class NombreDeAfiliados {

    private final JdbcClient jdbc;

    NombreDeAfiliados(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void actualizar(PersonaModificada evento) {
        DatosPersona datos = evento.persona().datos();
        jdbc.sql("update afiliado.afiliado set nombres = :nombres, apellido_paterno = :paterno, "
                        + "apellido_materno = :materno where persona_id = :persona")
                .param("nombres", datos.nombres()).param("paterno", datos.apellidoPaterno())
                .param("materno", datos.apellidoMaterno()).param("persona", evento.persona().id()).update();
    }
}
