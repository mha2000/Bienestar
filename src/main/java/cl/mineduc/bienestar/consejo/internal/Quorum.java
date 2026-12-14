package cl.mineduc.bienestar.consejo.internal;

/** RN-036: el Consejo sesiona con mayoría absoluta de sus integrantes. */
final class Quorum {

    private Quorum() {
    }

    /** Hay quórum si asisten más de la mitad de los integrantes: 3 de 5 y 3 de 4 sí; 2 de 4 no. */
    static boolean tiene(int integrantes, int asistentes) {
        return integrantes > 0 && asistentes * 2 > integrantes;
    }
}
