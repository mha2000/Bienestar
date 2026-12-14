package cl.mineduc.bienestar.persona;

import java.util.concurrent.ThreadLocalRandom;

/** RUT inventados con dígito verificador válido, distintos en cada llamada. */
public final class RutsDePrueba {

    private RutsDePrueba() {
    }

    public static Rut nuevo() {
        String cuerpo = String.valueOf(ThreadLocalRandom.current().nextInt(30_000_000, 60_000_000));
        return new Rut(cuerpo + "-" + Rut.digitoVerificador(cuerpo));
    }
}
