package cl.mineduc.bienestar.acceso.internal;

import java.security.SecureRandom;

/** Contraseñas temporales aleatorias de 16 caracteres, sin caracteres que se confundan (RN-047). */
final class GeneradorClave {

    static final int LARGO = 16;
    private static final String CARACTERES = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789-_";
    private static final SecureRandom AZAR = new SecureRandom();

    private GeneradorClave() {
    }

    static String nueva() {
        StringBuilder clave = new StringBuilder(LARGO);
        for (int i = 0; i < LARGO; i++) {
            clave.append(CARACTERES.charAt(AZAR.nextInt(CARACTERES.length())));
        }
        return clave.toString();
    }
}
