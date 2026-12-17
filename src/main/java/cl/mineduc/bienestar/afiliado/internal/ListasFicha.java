package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.afiliado.internal.AfiliadosControlador.Opcion;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.catalogo.ValorCatalogo;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

/** Listas de selección de los datos de un afiliado, comunes a la ficha (PT-07) y a la solicitud de incorporación. */
@Component
class ListasFicha {

    private static final Map<String, String> SEXOS = mapa("F", "Femenino", "M", "Masculino");
    private static final Map<String, String> ESTADOS_CIVILES = mapa("SOLTERO", "Soltero", "CASADO", "Casado", "VIUDO",
            "Viudo", "OTRO", "Otro");
    private static final Map<String, String> SITUACIONES = mapa("ACTIVO", "Activo", "JUBILADO", "Jubilado");
    private static final Map<String, String> CALIDADES = mapa("PLANTA", "Planta", "CONTRATA", "Contrata");
    private static final Map<String, String> ESCALAFONES = mapa("DIRECTIVO", "Directivo", "PROFESIONAL", "Profesional",
            "TECNICO", "Técnico", "ADMINISTRATIVO", "Administrativo", "AUXILIAR", "Auxiliar");
    private static final Map<String, String> SI_NO = mapa("true", "Sí", "false", "No");

    private final Catalogos catalogos;

    ListasFicha(Catalogos catalogos) {
        this.catalogos = catalogos;
    }

    /** Agrega al modelo todas las listas; en las de catálogo, también el valor elegido aunque esté inactivo (D-P6-3). */
    void agregar(Model modelo, Map<String, String> valores) {
        modelo.addAttribute("sexos", opciones(SEXOS));
        modelo.addAttribute("estadosCiviles", opciones(ESTADOS_CIVILES));
        modelo.addAttribute("situaciones", opciones(SITUACIONES));
        modelo.addAttribute("calidades", opciones(CALIDADES));
        modelo.addAttribute("escalafones", opciones(ESCALAFONES));
        modelo.addAttribute("siNo", opciones(SI_NO));
        List<Opcion> comunas = opciones(catalogos.vigentes(Catalogo.COMUNA));
        modelo.addAttribute("comunasParticular", conElegido(comunas, Catalogo.COMUNA, valores.get("particular_comuna")));
        modelo.addAttribute("comunasLaboral", conElegido(comunas, Catalogo.COMUNA, valores.get("laboral_comuna")));
        modelo.addAttribute("instituciones", vigentes(Catalogo.INSTITUCION, valores.get("institucion_id")));
        modelo.addAttribute("unidades", vigentes(Catalogo.UNIDAD, valores.get("unidad_id")));
        modelo.addAttribute("programas", vigentes(Catalogo.PROGRAMA, valores.get("programa_id")));
        modelo.addAttribute("previsiones", vigentes(Catalogo.PREVISION, valores.get("institucion_previsional_id")));
        modelo.addAttribute("saludes", vigentes(Catalogo.SALUD, valores.get("institucion_salud_id")));
    }

    private List<Opcion> vigentes(Catalogo catalogo, String elegido) {
        return conElegido(opciones(catalogos.vigentes(catalogo)), catalogo, elegido);
    }

    private List<Opcion> conElegido(List<Opcion> vigentes, Catalogo catalogo, String elegido) {
        if (elegido == null || !elegido.matches("\\d{1,18}")
                || vigentes.stream().anyMatch(o -> o.valor().equals(elegido))) {
            return vigentes;
        }
        List<Opcion> opciones = new ArrayList<>(vigentes);
        catalogos.buscar(catalogo, Long.parseLong(elegido))
                .ifPresent(v -> opciones.add(0, new Opcion(elegido, v.etiqueta())));
        return opciones;
    }

    private static List<Opcion> opciones(List<ValorCatalogo> valores) {
        return valores.stream().map(v -> new Opcion(String.valueOf(v.id()), v.etiqueta())).toList();
    }

    private static List<Opcion> opciones(Map<String, String> valores) {
        return valores.entrySet().stream().map(e -> new Opcion(e.getKey(), e.getValue())).toList();
    }

    private static Map<String, String> mapa(String... pares) {
        Map<String, String> mapa = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            mapa.put(pares[i], pares[i + 1]);
        }
        return mapa;
    }
}
