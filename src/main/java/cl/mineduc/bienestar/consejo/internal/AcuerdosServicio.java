package cl.mineduc.bienestar.consejo.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.consejo.Acuerdo;
import cl.mineduc.bienestar.consejo.AcuerdoRequeridoException;
import cl.mineduc.bienestar.consejo.Acuerdos;
import cl.mineduc.bienestar.consejo.EnlaceAcuerdo;
import cl.mineduc.bienestar.consejo.EnlacesDeAcuerdo;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Acuerdos de cada sesión y sus enlaces (RF-CSJ-002, RN-036, RN-037). */
@Service
class AcuerdosServicio implements Acuerdos {

    static final String ENTIDAD = "acuerdo";
    static final int LARGO_MATERIA = 30;
    static final int LARGO_TEXTO = 4000;
    static final int NUMERO_MAXIMO = 999;

    /** Datos que llegan del formulario. Sin número, se usa el siguiente de la sesión. */
    record FormularioAcuerdo(Integer numero, String materia, String texto) {
    }

    /** Acuerdo para mostrar, con los registros que lo citan. */
    public record FichaAcuerdo(Acuerdo acuerdo, List<EnlaceAcuerdo> enlaces) {
    }

    private final AcuerdoRepositorio repositorio;
    private final SesionesServicio sesiones;
    private final Auditoria auditoria;
    private final ObjectProvider<EnlacesDeAcuerdo> enlaces;

    AcuerdosServicio(AcuerdoRepositorio repositorio, SesionesServicio sesiones, Auditoria auditoria,
            ObjectProvider<EnlacesDeAcuerdo> enlaces) {
        this.repositorio = repositorio;
        this.sesiones = sesiones;
        this.auditoria = auditoria;
        this.enlaces = enlaces;
    }

    /** RN-036: solo una sesión con quórum adopta acuerdos. */
    @Transactional
    public long crear(long sesionId, FormularioAcuerdo formulario) {
        SesionEntidad sesion = sesiones.sesion(sesionId);
        if (!sesion.tieneQuorum()) {
            throw new ConsejoInvalidoException("sesion", "La sesión no tiene quórum");
        }
        Validado datos = validar(formulario);
        int numero = numero(sesionId, formulario.numero(), null);
        AcuerdoEntidad acuerdo = repositorio.saveAndFlush(AcuerdoEntidad.nuevo(sesionId, numero, datos.materia(),
                datos.texto(), SesionesServicio.ahora(), sesiones.usuario()));
        auditoria.registrar(NuevoEvento.creacion(SesionesServicio.MODULO, ENTIDAD, acuerdo.getId(),
                acuerdo.valores()));
        return acuerdo.getId();
    }

    @Transactional
    public void actualizar(long id, FormularioAcuerdo formulario) {
        AcuerdoEntidad acuerdo = acuerdo(id);
        Validado datos = validar(formulario);
        int numero = numero(acuerdo.getSesionId(), formulario.numero(), id);
        Map<String, Object> antes = acuerdo.valores();
        acuerdo.actualizar(numero, datos.materia(), datos.texto(), SesionesServicio.ahora(), sesiones.usuario());
        repositorio.saveAndFlush(acuerdo);
        Map<String, Object> despues = acuerdo.valores();
        if (!antes.equals(despues)) {
            auditoria.registrar(new NuevoEvento(SesionesServicio.MODULO, ENTIDAD, id, "MODIFICAR", antes, despues));
        }
    }

    @Transactional(readOnly = true)
    public List<Acuerdo> listarPorSesion(long sesionId) {
        SesionEntidad sesion = sesiones.sesion(sesionId);
        return repositorio.findBySesionIdOrderByNumero(sesionId).stream().map(a -> aAcuerdo(a, sesion)).toList();
    }

    /** Acuerdo con los registros de otros módulos que lo citan. */
    @Transactional(readOnly = true)
    public FichaAcuerdo ficha(long id) {
        AcuerdoEntidad acuerdo = acuerdo(id);
        return new FichaAcuerdo(aAcuerdo(acuerdo, sesiones.sesion(acuerdo.getSesionId())), enlaces(id));
    }

    /** Registros que citan el acuerdo, reunidos desde cada módulo (RF-CSJ-002). */
    public List<EnlaceAcuerdo> enlaces(long acuerdoId) {
        return enlaces.orderedStream().flatMap(e -> e.enlaces(acuerdoId).stream()).toList();
    }

    @Transactional(readOnly = true)
    public int siguienteNumero(long sesionId) {
        return repositorio.ultimoNumero(sesionId) + 1;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Acuerdo> buscar(long acuerdoId) {
        return repositorio.findById(acuerdoId).map(a -> aAcuerdo(a, sesiones.sesion(a.getSesionId())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Acuerdo> recientes(LocalDate desde) {
        return repositorio.desde(desde).stream()
                .map(fila -> aAcuerdo((AcuerdoEntidad) fila[0], (SesionEntidad) fila[1])).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Acuerdo exigir(Long acuerdoId) {
        if (acuerdoId == null) {
            throw new AcuerdoRequeridoException("Debe indicar el acuerdo del Consejo");
        }
        return buscar(acuerdoId).orElseThrow(() -> new AcuerdoRequeridoException("El acuerdo indicado no existe"));
    }

    AcuerdoEntidad acuerdo(long id) {
        return repositorio.findById(id).orElseThrow(() -> new NoSuchElementException("No existe el acuerdo " + id));
    }

    private int numero(long sesionId, Integer numero, Long id) {
        if (numero == null) {
            return repositorio.ultimoNumero(sesionId) + 1;
        }
        if (numero < 1 || numero > NUMERO_MAXIMO) {
            throw new ConsejoInvalidoException("numero", "El número de acuerdo debe estar entre 1 y " + NUMERO_MAXIMO);
        }
        short corto = numero.shortValue();
        boolean repetido = id == null ? repositorio.existsBySesionIdAndNumero(sesionId, corto)
                : repositorio.existsBySesionIdAndNumeroAndIdNot(sesionId, corto, id);
        if (repetido) {
            throw new ConsejoInvalidoException("numero", "Ya existe el acuerdo N.º " + numero + " en esta sesión");
        }
        return numero;
    }

    private record Validado(String materia, String texto) {
    }

    private static Validado validar(FormularioAcuerdo formulario) {
        String materia = formulario.materia() == null ? "" : formulario.materia().strip();
        String texto = formulario.texto() == null ? "" : formulario.texto().strip();
        if (materia.isEmpty()) {
            throw new ConsejoInvalidoException("materia", "Debe ingresar la materia");
        }
        if (materia.length() > LARGO_MATERIA) {
            throw new ConsejoInvalidoException("materia", "La materia admite hasta " + LARGO_MATERIA + " caracteres");
        }
        if (texto.isEmpty()) {
            throw new ConsejoInvalidoException("texto", "Debe ingresar el texto del acuerdo");
        }
        if (texto.length() > LARGO_TEXTO) {
            throw new ConsejoInvalidoException("texto", "El texto admite hasta " + LARGO_TEXTO + " caracteres");
        }
        return new Validado(materia, texto);
    }

    private static Acuerdo aAcuerdo(AcuerdoEntidad a, SesionEntidad s) {
        return new Acuerdo(a.getId(), s.getId(), s.getNumero() + "/" + s.getAnio(), s.getFecha(), a.getNumero(),
                a.getMateria(), a.getTexto());
    }
}
