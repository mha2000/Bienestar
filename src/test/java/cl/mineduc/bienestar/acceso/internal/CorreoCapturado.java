package cl.mineduc.bienestar.acceso.internal;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Correo simulado de las pruebas: guarda los mensajes en memoria y puede fallar a pedido. Nunca envía correo real. */
public class CorreoCapturado implements CorreoClaveTemporal {

    /** Mensaje enviado, con la contraseña temporal solo para que la prueba pueda ingresar con ella. */
    public record Mensaje(String destinatario, String nombre, String login, String clave) {
    }

    private final List<Mensaje> enviados = new CopyOnWriteArrayList<>();
    private volatile boolean fallar;

    @Override
    public void enviar(String destinatario, String nombre, String login, String claveTemporal) {
        if (fallar) {
            throw new CorreoNoEnviadoException(new IllegalStateException("Servidor de correo simulado caído"));
        }
        enviados.add(new Mensaje(destinatario, nombre, login, claveTemporal));
    }

    public Mensaje ultimoPara(String login) {
        return enviados.stream().filter(m -> m.login().equals(login)).reduce((a, b) -> b).orElseThrow();
    }

    public long enviadosA(String login) {
        return enviados.stream().filter(m -> m.login().equals(login)).count();
    }

    public void fallar(boolean valor) {
        fallar = valor;
    }
}
