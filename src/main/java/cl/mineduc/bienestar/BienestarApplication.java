package cl.mineduc.bienestar;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Punto de entrada. Cada subpaquete de este paquete es un módulo de negocio. */
@SpringBootApplication
public class BienestarApplication {

    public static void main(String[] args) {
        SpringApplication.run(BienestarApplication.class, args);
    }
}
