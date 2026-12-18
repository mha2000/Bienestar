package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.comun.NombresDeUsuarios;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Nombres de usuario para las pantallas de otros módulos (historial de cambios, E2-P3). */
@Component
class NombresDeUsuariosJdbc implements NombresDeUsuarios {

    private final JdbcClient jdbc;

    NombresDeUsuariosJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, String> de(Collection<Long> ids) {
        List<Long> pedidos = ids.stream().filter(Objects::nonNull).distinct().toList();
        Map<Long, String> nombres = new HashMap<>();
        if (pedidos.isEmpty()) {
            return nombres;
        }
        jdbc.sql("select id, nombre from acceso.usuario where id in (:ids)").param("ids", pedidos)
                .query((rs, n) -> {
                    nombres.put(rs.getLong("id"), rs.getString("nombre"));
                    return null;
                }).list();
        return nombres;
    }
}
