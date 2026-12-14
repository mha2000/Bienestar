package cl.mineduc.bienestar.consejo;

/** RN-037: falta el acuerdo del Consejo que respalda un registro, o el indicado no existe. */
public class AcuerdoRequeridoException extends RuntimeException {

    public AcuerdoRequeridoException(String mensaje) {
        super(mensaje);
    }
}
