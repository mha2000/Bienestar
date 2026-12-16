package cl.mineduc.bienestar.persona.internal;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Avisos simulados de las pruebas: se guardan en memoria y pueden fallar a pedido. Nunca se envía correo real. */
public class AvisosCapturados implements CorreoAvisos {

    /** Aviso enviado. */
    public record Aviso(String destinatario, String nombre, List<String> datosModificados) {
    }

    private final List<Aviso> enviados = new CopyOnWriteArrayList<>();
    private volatile boolean fallar;

    @Override
    public void enviar(String destinatario, String nombre, List<String> datosModificados) {
        if (fallar) {
            throw new IllegalStateException("Servidor de correo simulado caído");
        }
        enviados.add(new Aviso(destinatario, nombre, datosModificados));
    }

    public List<Aviso> para(String destinatario) {
        return enviados.stream().filter(a -> a.destinatario().equals(destinatario)).toList();
    }

    public void fallar(boolean valor) {
        fallar = valor;
    }
}
