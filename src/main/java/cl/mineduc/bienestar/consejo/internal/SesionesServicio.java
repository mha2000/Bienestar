package cl.mineduc.bienestar.consejo.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.consejo.TipoSesion;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Sesiones del Consejo con su asistencia (RF-CSJ-001, RN-036, D-P5-2). */
@Service
class SesionesServicio {

    static final String MODULO = "consejo";
    static final String ENTIDAD = "sesion";
    static final int MAXIMO_INTEGRANTES = 50;

    /** Datos que llegan del formulario. Sin número, se usa el siguiente del año (S-1). */
    record FormularioSesion(LocalDate fecha, Integer numero, TipoSesion tipo, List<FilaIntegrante> integrantes) {
    }

    /** Fila de la nómina de integrantes. */
    public record FilaIntegrante(String nombre, String representacion, boolean asistio) {
    }

    /** Sesión para mostrar. */
    public record FichaSesion(long id, int anio, int numero, LocalDate fecha, TipoSesion tipo,
            List<FilaIntegrante> integrantes, int cantidadIntegrantes, int asistentes, boolean quorum,
            Long actaDocumentoId, Long aprobadaEnSesionId, int version) {

        /** Por ejemplo, «1/2026». */
        public String nombreCorto() {
            return numero + "/" + anio;
        }
    }

    private final SesionRepositorio repositorio;
    private final AcuerdoRepositorio acuerdos;
    private final Auditoria auditoria;
    private final ObjectProvider<UsuarioActual> usuarioActual;

    SesionesServicio(SesionRepositorio repositorio, AcuerdoRepositorio acuerdos, Auditoria auditoria,
            ObjectProvider<UsuarioActual> usuarioActual) {
        this.repositorio = repositorio;
        this.acuerdos = acuerdos;
        this.auditoria = auditoria;
        this.usuarioActual = usuarioActual;
    }

    @Transactional
    public long crear(FormularioSesion formulario) {
        List<IntegranteSesion> integrantes = validar(formulario);
        int numero = numero(formulario, null, null);
        SesionEntidad sesion = repositorio.saveAndFlush(SesionEntidad.nueva(numero, formulario.fecha(),
                formulario.tipo(), integrantes, ahora(), usuario()));
        auditoria.registrar(NuevoEvento.creacion(MODULO, ENTIDAD, sesion.getId(), sesion.valores()));
        return sesion.getId();
    }

    @Transactional
    public void actualizar(long id, FormularioSesion formulario) {
        SesionEntidad sesion = sesion(id);
        List<IntegranteSesion> integrantes = validar(formulario);
        int numero = numero(formulario, id, sesion);
        long asistentes = integrantes.stream().filter(IntegranteSesion::asistio).count();
        if (!Quorum.tiene(integrantes.size(), (int) asistentes) && acuerdos.countBySesionId(id) > 0) {
            // S-2: los acuerdos ya adoptados exigen que la sesión conserve el quórum
            throw new ConsejoInvalidoException("integrantes", "La sesión tiene acuerdos y no puede quedar sin quórum");
        }
        Map<String, Object> antes = sesion.valores();
        sesion.actualizar(numero, formulario.fecha(), formulario.tipo(), integrantes, ahora(), usuario());
        repositorio.saveAndFlush(sesion);
        registrarCambio(id, antes, sesion.valores());
    }

    @Transactional(readOnly = true)
    public FichaSesion buscar(long id) {
        return ficha(sesion(id));
    }

    /** S-1: el siguiente número del año. */
    @Transactional(readOnly = true)
    public int siguienteNumero(int anio) {
        return repositorio.ultimoNumero((short) anio) + 1;
    }

    /** S-5: una sesión nueva parte con los integrantes de la sesión más reciente, sin marcas de asistencia. */
    @Transactional(readOnly = true)
    public List<FilaIntegrante> integrantesPropuestos() {
        return repositorio.findFirstByOrderByFechaDescNumeroDesc()
                .map(s -> s.getNomina().stream()
                        .map(i -> new FilaIntegrante(i.nombre(), i.representacion(), false))
                        .toList())
                .orElse(List.of());
    }

    SesionEntidad sesion(long id) {
        return repositorio.findById(id).orElseThrow(() -> new NoSuchElementException("No existe la sesión " + id));
    }

    void registrarCambio(long id, Map<String, Object> antes, Map<String, Object> despues) {
        if (!antes.equals(despues)) {
            auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, id, "MODIFICAR", antes, despues));
        }
    }

    static FichaSesion ficha(SesionEntidad s) {
        return new FichaSesion(s.getId(), s.getAnio(), s.getNumero(), s.getFecha(), s.getTipo(),
                s.getNomina().stream().map(i -> new FilaIntegrante(i.nombre(), i.representacion(), i.asistio()))
                        .toList(),
                s.getCantidadIntegrantes(), s.getAsistentes(), s.tieneQuorum(), s.getActaDocumentoId(),
                s.getAprobadaEnSesionId(), s.getVersion());
    }

    /** Sin número: al modificar se conserva el actual si el año no cambia; si no, el siguiente del año (S-1). */
    private int numero(FormularioSesion formulario, Long id, SesionEntidad actual) {
        short anio = (short) formulario.fecha().getYear();
        if (formulario.numero() == null) {
            return actual != null && actual.getAnio() == anio ? actual.getNumero() : repositorio.ultimoNumero(anio) + 1;
        }
        int numero = formulario.numero();
        if (numero < 1) {
            throw new ConsejoInvalidoException("numero", "El número de sesión debe ser mayor que cero");
        }
        boolean repetido = id == null ? repositorio.existsByAnioAndNumero(anio, numero)
                : repositorio.existsByAnioAndNumeroAndIdNot(anio, numero, id);
        if (repetido) {
            throw new ConsejoInvalidoException("numero", "Ya existe la sesión N.º " + numero + " de " + anio);
        }
        return numero;
    }

    private static List<IntegranteSesion> validar(FormularioSesion formulario) {
        if (formulario.fecha() == null) {
            throw new ConsejoInvalidoException("fecha", "Debe ingresar la fecha de la sesión");
        }
        if (formulario.tipo() == null) {
            throw new ConsejoInvalidoException("tipo", "Debe indicar el tipo de sesión");
        }
        List<IntegranteSesion> integrantes = new ArrayList<>();
        for (FilaIntegrante fila : formulario.integrantes() == null ? List.<FilaIntegrante>of()
                : formulario.integrantes()) {
            String nombre = limpiar(fila.nombre());
            String representacion = limpiar(fila.representacion());
            if (nombre == null && representacion == null) {
                continue;
            }
            if (nombre == null) {
                throw new ConsejoInvalidoException("integrantes", "Debe ingresar el nombre del integrante");
            }
            if (nombre.length() > 120) {
                throw new ConsejoInvalidoException("integrantes",
                        "El nombre del integrante admite hasta 120 caracteres");
            }
            if (representacion != null && representacion.length() > 80) {
                throw new ConsejoInvalidoException("integrantes", "La representación admite hasta 80 caracteres");
            }
            integrantes.add(new IntegranteSesion(nombre, representacion, fila.asistio()));
        }
        if (integrantes.isEmpty()) {
            throw new ConsejoInvalidoException("integrantes", "Debe registrar al menos un integrante");
        }
        if (integrantes.size() > MAXIMO_INTEGRANTES) {
            throw new ConsejoInvalidoException("integrantes",
                    "La sesión admite hasta " + MAXIMO_INTEGRANTES + " integrantes");
        }
        return integrantes;
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    Long usuario() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }

    static Instant ahora() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
