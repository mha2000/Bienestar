package cl.mineduc.bienestar.documento.internal;

import cl.mineduc.bienestar.documento.DocumentoGuardado;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Fila de documento.documento. */
@Entity
@Table(schema = "documento", name = "documento")
class DocumentoEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String tipo;
    private String nombre;
    private String mime;
    private long tamano;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 64)
    private String huella;

    private String ruta;
    private String entidad;
    private long entidadId;
    private Instant creadoEn;
    private long creadoPor;
    private Instant actualizadoEn;
    private Long actualizadoPor;

    @Version
    private int version;

    private Instant eliminadoEn;
    private Long eliminadoPor;

    protected DocumentoEntidad() {
        // Para JPA
    }

    @SuppressWarnings("java:S107") // Una fila con todos sus datos obligatorios
    DocumentoEntidad(String tipo, String nombre, String mime, long tamano, String huella, String ruta,
            String entidad, long entidadId, Instant creadoEn, long creadoPor) {
        this.tipo = tipo;
        this.nombre = nombre;
        this.mime = mime;
        this.tamano = tamano;
        this.huella = huella;
        this.ruta = ruta;
        this.entidad = entidad;
        this.entidadId = entidadId;
        this.creadoEn = creadoEn;
        this.creadoPor = creadoPor;
    }

    void eliminar(long usuario, Instant ahora) {
        eliminadoEn = ahora;
        eliminadoPor = usuario;
        actualizadoEn = ahora;
        actualizadoPor = usuario;
    }

    boolean estaEliminado() {
        return eliminadoEn != null;
    }

    Long getId() {
        return id;
    }

    String getRuta() {
        return ruta;
    }

    String getHuella() {
        return huella;
    }

    DocumentoGuardado aGuardado() {
        return new DocumentoGuardado(id, tipo, nombre, mime, tamano, huella, entidad, entidadId, creadoEn);
    }
}
