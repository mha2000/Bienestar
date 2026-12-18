package cl.mineduc.bienestar.comun;

/**
 * Alcance con que el usuario de la sesión puede actuar en un módulo (D-P4-1, RN-028, C-02). La implementa acceso; la
 * usan los módulos con datos por región, sin depender de acceso.
 *
 * <p>{@code @PreAuthorize} dice si el usuario tiene el permiso; esta interfaz dice sobre qué registros.
 */
public interface AlcanceActual {

    /**
     * El alcance más amplio que da algún perfil del usuario que tenga, por sí solo, todas las acciones indicadas. Sin
     * sesión, sin ese permiso o con alcance regional y sin región, es {@link Alcance#ninguno()}.
     *
     * @param modulo   código del módulo en la matriz, por ejemplo {@code AFI}
     * @param acciones letras de la matriz, por ejemplo {@code V}, o {@code CX} para crear y aprobar con un mismo perfil
     */
    Alcance de(String modulo, String acciones);
}
