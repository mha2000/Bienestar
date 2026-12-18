package cl.mineduc.bienestar.persona.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.catalogo.ValorCatalogo;
import cl.mineduc.bienestar.persona.AntecedenteInvalidoException;
import cl.mineduc.bienestar.persona.Antecedentes;
import cl.mineduc.bienestar.persona.Contacto;
import cl.mineduc.bienestar.persona.Direccion;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Antecedentes personales, direcciones y contactos (RF-AFI-002; validaciones de la sección 10.9 del DRS). Nada se
 * elimina físicamente (RN-032) y cada cambio queda auditado con los valores anterior y nuevo (RF-ACC-005).
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
class AntecedentesServicio {

    static final int MAXIMO_CONTACTOS = 20;
    private static final String PARTICULAR = "PARTICULAR";
    private static final String LABORAL = "LABORAL";
    private static final LocalDate NACIMIENTO_MINIMO = LocalDate.of(1900, 1, 1);
    private static final ZoneId ZONA = ZoneId.of("America/Santiago");
    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final PersonaRepositorio personas;
    private final JdbcClient jdbc;
    private final Catalogos catalogos;
    private final Auditoria auditoria;
    private final ObjectProvider<UsuarioActual> usuarioActual;
    private final AvisosDeCambio avisos;

    AntecedentesServicio(PersonaRepositorio personas, JdbcClient jdbc, Catalogos catalogos, Auditoria auditoria,
            ObjectProvider<UsuarioActual> usuarioActual, AvisosDeCambio avisos) {
        this.avisos = avisos;
        this.personas = personas;
        this.jdbc = jdbc;
        this.catalogos = catalogos;
        this.auditoria = auditoria;
        this.usuarioActual = usuarioActual;
    }

    Antecedentes leer(long personaId) {
        PersonaEntidad persona = persona(personaId);
        List<Contacto> contactos = jdbc.sql("select nombre, correo, telefono from persona.contacto "
                        + "where persona_id = :persona and eliminado_en is null order by id")
                .param("persona", personaId)
                .query((rs, n) -> new Contacto(rs.getString("nombre"), rs.getString("correo"), rs.getString("telefono")))
                .list();
        return new Antecedentes(persona.getFechaNacimiento(), persona.getSexo(), persona.getCorreoPersonal(),
                direccion(personaId, PARTICULAR), direccion(personaId, LABORAL), contactos);
    }

    void guardar(long personaId, Antecedentes pedido) {
        // Dos guardados simultáneos de la misma persona no deben intercalar sus direcciones ni sus contactos
        jdbc.sql("select id from persona.persona where id = :id for update").param("id", personaId)
                .query(Long.class).optional().orElseThrow(() -> noExiste(personaId));
        Antecedentes actual = leer(personaId);
        Antecedentes nuevo = validar(pedido, actual);
        if (nuevo.equals(actual)) {
            return;
        }
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        Long usuario = usuario();
        PersonaEntidad persona = persona(personaId);
        avisos.antesDeCambiar(personaId, persona.getPrimerCorreo(), persona.aPersona().datos().nombreCompleto());
        avisos.cambiaron(personaId, cambiados(actual, nuevo));
        persona.actualizarAntecedentes(nuevo.fechaNacimiento(), nuevo.sexo(), nuevo.correoPersonal(),
                ahora.toInstant(), usuario);
        personas.saveAndFlush(persona);
        guardarDireccion(personaId, PARTICULAR, actual.particular(), nuevo.particular(), ahora, usuario);
        guardarDireccion(personaId, LABORAL, actual.laboral(), nuevo.laboral(), ahora, usuario);
        if (!nuevo.contactos().equals(actual.contactos())) {
            reemplazarContactos(personaId, nuevo.contactos(), ahora, usuario);
        }
        auditoria.registrar(new NuevoEvento("persona", "persona", personaId, "MODIFICAR", valores(actual),
                valores(nuevo)));
    }

    /** Valida antecedentes de una persona que todavía no existe. */
    void validar(Antecedentes antecedentes) {
        validar(antecedentes, Antecedentes.sinDatos());
    }

    /** Nombres de los antecedentes que cambian, para el aviso a la persona (D-E2-P1-4). */
    private static List<String> cambiados(Antecedentes antes, Antecedentes despues) {
        List<String> datos = new ArrayList<>();
        anotar(datos, "fecha de nacimiento", antes.fechaNacimiento(), despues.fechaNacimiento());
        anotar(datos, "sexo", antes.sexo(), despues.sexo());
        anotar(datos, "correo personal", antes.correoPersonal(), despues.correoPersonal());
        anotar(datos, "dirección particular", antes.particular(), despues.particular());
        anotar(datos, "dirección laboral", antes.laboral(), despues.laboral());
        anotar(datos, "contactos", antes.contactos(), despues.contactos());
        return datos;
    }

    private static void anotar(List<String> datos, String nombre, Object antes, Object despues) {
        if (!Objects.equals(antes, despues)) {
            datos.add(nombre);
        }
    }

    // ------------------------------------------------------------------ validación

    /** Valida y devuelve los antecedentes tal como se guardarán, sin las filas de contacto en blanco. */
    private Antecedentes validar(Antecedentes a, Antecedentes actual) {
        LocalDate nacimiento = a.fechaNacimiento();
        if (nacimiento != null) {
            if (nacimiento.isAfter(LocalDate.now(ZONA))) {
                throw new AntecedenteInvalidoException("fecha_nacimiento", "La fecha no puede ser futura");
            }
            if (nacimiento.isBefore(NACIMIENTO_MINIMO)) {
                throw new AntecedenteInvalidoException("fecha_nacimiento", "La fecha no es válida");
            }
        }
        if (a.sexo() != null && !"F".equals(a.sexo()) && !"M".equals(a.sexo())) {
            throw new AntecedenteInvalidoException("sexo", "Debe elegir el sexo");
        }
        correo("correo_personal", "El correo personal", a.correoPersonal());
        direccion("particular", a.particular(), actual.particular());
        direccion("laboral", a.laboral(), actual.laboral());
        List<Contacto> contactos = new ArrayList<>();
        for (int i = 0; i < a.contactos().size(); i++) {
            Contacto contacto = a.contactos().get(i);
            if (contacto.vacio()) {
                continue;
            }
            String campo = "contacto_" + i + "_";
            if (contacto.nombre() == null) {
                throw new AntecedenteInvalidoException(campo + "nombre", "Debe ingresar el nombre del contacto");
            }
            largo(campo + "nombre", "El nombre del contacto", contacto.nombre(), 150);
            correo(campo + "correo", "El correo del contacto", contacto.correo());
            largo(campo + "telefono", "El teléfono del contacto", contacto.telefono(), 20);
            contactos.add(contacto);
        }
        if (contactos.size() > MAXIMO_CONTACTOS) {
            throw new AntecedenteInvalidoException("contactos",
                    "Puede registrar hasta " + MAXIMO_CONTACTOS + " contactos");
        }
        return new Antecedentes(nacimiento, a.sexo(), a.correoPersonal(), a.particular(), a.laboral(), contactos);
    }

    private void direccion(String tipo, Direccion nueva, Direccion actual) {
        largo(tipo + "_calle", "La dirección " + tipo, nueva.calle(), 254);
        largo(tipo + "_telefono", "El teléfono " + tipo, nueva.telefono(), 140);
        if (nueva.comunaId() != null) {
            ValorCatalogo comuna = catalogos.buscar(Catalogo.COMUNA, nueva.comunaId())
                    .orElseThrow(() -> new AntecedenteInvalidoException(tipo + "_comuna", "Debe elegir la comuna"));
            // D-P6-3: un valor desactivado no se elige, pero se conserva en quien ya lo tenía
            if (!comuna.activo() && !Objects.equals(nueva.comunaId(), actual.comunaId())) {
                throw new AntecedenteInvalidoException(tipo + "_comuna", "La comuna elegida está inactiva");
            }
        }
    }

    private static void correo(String campo, String nombre, String valor) {
        largo(campo, nombre, valor, 150);
        if (valor != null && !CORREO.matcher(valor).matches()) {
            throw new AntecedenteInvalidoException(campo, nombre + " no es válido");
        }
    }

    private static void largo(String campo, String nombre, String valor, int maximo) {
        if (valor != null && valor.length() > maximo) {
            throw new AntecedenteInvalidoException(campo, nombre + " admite hasta " + maximo + " caracteres");
        }
    }

    // ------------------------------------------------------------------ SQL

    private Direccion direccion(long personaId, String tipo) {
        return jdbc.sql("select calle, comuna_id, telefono from persona.direccion "
                        + "where persona_id = :persona and tipo = :tipo and eliminado_en is null")
                .param("persona", personaId).param("tipo", tipo)
                .query((rs, n) -> new Direccion(rs.getString("calle"), rs.getObject("comuna_id", Long.class),
                        rs.getString("telefono")))
                .optional().orElse(Direccion.sinDatos());
    }

    private void guardarDireccion(long personaId, String tipo, Direccion actual, Direccion nueva,
            OffsetDateTime ahora, Long usuario) {
        if (nueva.equals(actual)) {
            return;
        }
        String vigente = " where persona_id = :persona and tipo = :tipo and eliminado_en is null";
        if (nueva.vacia()) {
            jdbc.sql("update persona.direccion set eliminado_en = :ahora, eliminado_por = :usuario" + vigente)
                    .param("ahora", ahora).param("usuario", usuario).param("persona", personaId).param("tipo", tipo)
                    .update();
        } else if (actual.vacia()) {
            jdbc.sql("insert into persona.direccion (persona_id, tipo, calle, comuna_id, telefono, creado_en, "
                            + "creado_por) values (:persona, :tipo, :calle, :comuna, :telefono, :ahora, :usuario)")
                    .param("persona", personaId).param("tipo", tipo).param("calle", nueva.calle())
                    .param("comuna", nueva.comunaId()).param("telefono", nueva.telefono()).param("ahora", ahora)
                    .param("usuario", usuario).update();
        } else {
            jdbc.sql("update persona.direccion set calle = :calle, comuna_id = :comuna, telefono = :telefono, "
                            + "actualizado_en = :ahora, actualizado_por = :usuario, version = version + 1" + vigente)
                    .param("calle", nueva.calle()).param("comuna", nueva.comunaId()).param("telefono", nueva.telefono())
                    .param("ahora", ahora).param("usuario", usuario).param("persona", personaId).param("tipo", tipo)
                    .update();
        }
    }

    private void reemplazarContactos(long personaId, List<Contacto> contactos, OffsetDateTime ahora, Long usuario) {
        jdbc.sql("update persona.contacto set eliminado_en = :ahora, eliminado_por = :usuario "
                        + "where persona_id = :persona and eliminado_en is null")
                .param("ahora", ahora).param("usuario", usuario).param("persona", personaId).update();
        for (Contacto contacto : contactos) {
            jdbc.sql("insert into persona.contacto (persona_id, nombre, correo, telefono, creado_en, creado_por) "
                            + "values (:persona, :nombre, :correo, :telefono, :ahora, :usuario)")
                    .param("persona", personaId).param("nombre", contacto.nombre()).param("correo", contacto.correo())
                    .param("telefono", contacto.telefono()).param("ahora", ahora).param("usuario", usuario).update();
        }
    }

    // ------------------------------------------------------------------ apoyo

    private PersonaEntidad persona(long personaId) {
        return personas.findById(personaId).orElseThrow(() -> noExiste(personaId));
    }

    private static NoSuchElementException noExiste(long personaId) {
        return new NoSuchElementException("No existe la persona " + personaId);
    }

    /** Valores para la auditoría. */
    private static Map<String, Object> valores(Antecedentes a) {
        Map<String, Object> valores = new LinkedHashMap<>();
        valores.put("fechaNacimiento", a.fechaNacimiento() == null ? null : a.fechaNacimiento().toString());
        valores.put("sexo", a.sexo());
        valores.put("correoPersonal", a.correoPersonal());
        valores.put("direccionParticular", valores(a.particular()));
        valores.put("direccionLaboral", valores(a.laboral()));
        valores.put("contactos", a.contactos().stream().map(c -> {
            Map<String, Object> contacto = new LinkedHashMap<>();
            contacto.put("nombre", c.nombre());
            contacto.put("correo", c.correo());
            contacto.put("telefono", c.telefono());
            return contacto;
        }).toList());
        return valores;
    }

    private static Map<String, Object> valores(Direccion d) {
        if (d.vacia()) {
            return null;
        }
        Map<String, Object> valores = new LinkedHashMap<>();
        valores.put("calle", d.calle());
        valores.put("comunaId", d.comunaId());
        valores.put("telefono", d.telefono());
        return valores;
    }

    private Long usuario() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }
}
