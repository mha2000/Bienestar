package cl.mineduc.bienestar.consejo.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/** Fila de consejo.acuerdo. */
@Entity
@Table(schema = "consejo", name = "acuerdo")
class AcuerdoEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long sesionId;
    private short numero;
    private String materia;
    private String texto;
    private Instant creadoEn;
    private Long creadoPor;
    private Instant actualizadoEn;
    private Long actualizadoPor;

    @Version
    private int version;

    protected AcuerdoEntidad() {
        // Para JPA
    }

    static AcuerdoEntidad nuevo(long sesionId, int numero, String materia, String texto, Instant ahora, Long usuario) {
        AcuerdoEntidad acuerdo = new AcuerdoEntidad();
        acuerdo.sesionId = sesionId;
        acuerdo.aplicar(numero, materia, texto);
        acuerdo.creadoEn = ahora;
        acuerdo.creadoPor = usuario;
        return acuerdo;
    }

    void actualizar(int numero, String materia, String texto, Instant ahora, Long usuario) {
        aplicar(numero, materia, texto);
        actualizadoEn = ahora;
        actualizadoPor = usuario;
    }

    private void aplicar(int numero, String materia, String texto) {
        this.numero = (short) numero;
        this.materia = materia;
        this.texto = texto;
    }

    Long getId() {
        return id;
    }

    long getSesionId() {
        return sesionId;
    }

    int getNumero() {
        return numero;
    }

    String getMateria() {
        return materia;
    }

    String getTexto() {
        return texto;
    }

    /** Valores para la auditoría (D-P5-4). */
    Map<String, Object> valores() {
        Map<String, Object> valores = new LinkedHashMap<>();
        valores.put("sesionId", sesionId);
        valores.put("numero", (int) numero);
        valores.put("materia", materia);
        valores.put("texto", texto);
        return valores;
    }
}
