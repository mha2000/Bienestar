package cl.mineduc.bienestar.consejo.internal;

import jakarta.persistence.Embeddable;

/** Integrante de una sesión, con su asistencia (D-P5-2). Nombre y representación, sin RUT. */
@Embeddable
record IntegranteSesion(String nombre, String representacion, boolean asistio) {
}
