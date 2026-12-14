package cl.mineduc.bienestar.consejo.internal;

import cl.mineduc.bienestar.consejo.TipoSesion;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Fila de consejo.sesion con sus integrantes (consejo.sesion_integrante). */
@Entity
@Table(schema = "consejo", name = "sesion")
class SesionEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private short anio;
    private int numero;
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    private TipoSesion tipo;

    /** Se calcula de la nómina; no se escribe a mano. */
    @Column(name = "integrantes")
    private short cantidadIntegrantes;

    private short asistentes;
    private Long actaDocumentoId;
    private Long aprobadaEnSesionId;

    @ElementCollection
    @CollectionTable(schema = "consejo", name = "sesion_integrante", joinColumns = @JoinColumn(name = "sesion_id"))
    @OrderColumn(name = "orden")
    private List<IntegranteSesion> nomina = new ArrayList<>();

    private Instant creadoEn;
    private Long creadoPor;
    private Instant actualizadoEn;
    private Long actualizadoPor;

    @Version
    private int version;

    protected SesionEntidad() {
        // Para JPA
    }

    static SesionEntidad nueva(int numero, LocalDate fecha, TipoSesion tipo, List<IntegranteSesion> integrantes,
            Instant ahora, Long usuario) {
        SesionEntidad sesion = new SesionEntidad();
        sesion.aplicar(numero, fecha, tipo, integrantes);
        sesion.creadoEn = ahora;
        sesion.creadoPor = usuario;
        return sesion;
    }

    void actualizar(int numero, LocalDate fecha, TipoSesion tipo, List<IntegranteSesion> integrantes, Instant ahora,
            Long usuario) {
        aplicar(numero, fecha, tipo, integrantes);
        tocar(ahora, usuario);
    }

    private void aplicar(int numero, LocalDate fecha, TipoSesion tipo, List<IntegranteSesion> integrantes) {
        this.numero = numero;
        this.fecha = fecha;
        this.anio = (short) fecha.getYear();
        this.tipo = tipo;
        nomina.clear();
        nomina.addAll(integrantes);
        cantidadIntegrantes = (short) integrantes.size();
        asistentes = (short) integrantes.stream().filter(IntegranteSesion::asistio).count();
    }

    void asignarActa(long documentoId, Instant ahora, Long usuario) {
        actaDocumentoId = documentoId;
        tocar(ahora, usuario);
    }

    void aprobarActaEn(long sesionId, Instant ahora, Long usuario) {
        aprobadaEnSesionId = sesionId;
        tocar(ahora, usuario);
    }

    private void tocar(Instant ahora, Long usuario) {
        actualizadoEn = ahora;
        actualizadoPor = usuario;
    }

    boolean tieneQuorum() {
        return Quorum.tiene(cantidadIntegrantes, asistentes);
    }

    Long getId() {
        return id;
    }

    short getAnio() {
        return anio;
    }

    int getNumero() {
        return numero;
    }

    LocalDate getFecha() {
        return fecha;
    }

    TipoSesion getTipo() {
        return tipo;
    }

    int getCantidadIntegrantes() {
        return cantidadIntegrantes;
    }

    int getAsistentes() {
        return asistentes;
    }

    Long getActaDocumentoId() {
        return actaDocumentoId;
    }

    Long getAprobadaEnSesionId() {
        return aprobadaEnSesionId;
    }

    List<IntegranteSesion> getNomina() {
        return List.copyOf(nomina);
    }

    int getVersion() {
        return version;
    }

    /** Valores para la auditoría (D-P5-4). */
    Map<String, Object> valores() {
        Map<String, Object> valores = new LinkedHashMap<>();
        valores.put("anio", (int) anio);
        valores.put("numero", numero);
        valores.put("fecha", fecha.toString());
        valores.put("tipo", tipo.name());
        valores.put("integrantes", (int) cantidadIntegrantes);
        valores.put("asistentes", (int) asistentes);
        valores.put("nomina", nomina.stream().map(i -> {
            Map<String, Object> integrante = new LinkedHashMap<>();
            integrante.put("nombre", i.nombre());
            integrante.put("representacion", i.representacion());
            integrante.put("asistio", i.asistio());
            return integrante;
        }).toList());
        valores.put("actaDocumentoId", actaDocumentoId);
        valores.put("aprobadaEnSesionId", aprobadaEnSesionId);
        return valores;
    }
}
