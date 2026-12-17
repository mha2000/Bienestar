package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.comun.AlcanceActual;
import cl.mineduc.bienestar.persona.AntecedenteInvalidoException;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutInvalidoException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * PT-07 Ficha de afiliado (RF-AFI-002; P-04): ver con V, modificar con M, anular con N, y registrar a un afiliado
 * existente con crear y aprobar en un mismo perfil (D-E2-P1-1). El alcance por región lo aplica el servicio.
 *
 * <p>El RUT viaja siempre en el cuerpo de un POST; las direcciones solo llevan el id del afiliado.
 */
@Controller
class AfiliadosControlador {

    private static final String VISTA_FICHA = "afiliado/ficha";
    private static final String VISTA_RUT = "afiliado/registrar";
    private static final String MENSAJE = "mensaje";
    private static final String ERRORES = "errores";
    static final int CONTACTOS_EN_BLANCO = 2;

    /** Opción de una lista de selección. */
    public record Opcion(String valor, String etiqueta) {
    }

    /** Fila de contacto del formulario. */
    public record FilaContacto(int indice) {
    }

    private static final Map<String, String> ESTADOS = mapa("VIGENTE", "Vigente", "RENUNCIADO", "Renunciado",
            "FALLECIDO", "Fallecido");

    private final AfiliadosServicio servicio;
    private final ListasFicha listas;
    private final AlcanceActual alcances;

    AfiliadosControlador(AfiliadosServicio servicio, ListasFicha listas, AlcanceActual alcances) {
        this.servicio = servicio;
        this.listas = listas;
        this.alcances = alcances;
    }

    /** Primer paso del registro: el RUT. */
    @GetMapping("/afiliados/nuevo")
    @PreAuthorize("hasAuthority('PERMISO_AFI_C') and hasAuthority('PERMISO_AFI_X')")
    public String pedirRut() {
        exigirRegistro();
        return VISTA_RUT;
    }

    /** Segundo paso: la ficha, con los datos de la persona si ya está en el sistema. */
    @PostMapping("/afiliados/nuevo")
    @PreAuthorize("hasAuthority('PERMISO_AFI_C') and hasAuthority('PERMISO_AFI_X')")
    public String fichaNueva(@RequestParam(defaultValue = "") String rut, Model modelo) {
        Rut valido;
        try {
            valido = Rut.de(rut);
            DatosFicha datos = servicio.datosParaRegistrar(valido);
            return ficha(modelo, null, valido, FormularioFicha.valores(datos), Map.of());
        } catch (RutInvalidoException e) {
            modelo.addAttribute(ERRORES, Map.of("rut", "El RUT no es válido"));
        } catch (AfiliadoInvalidoException e) {
            modelo.addAttribute(ERRORES, Map.of(e.campo(), e.getMessage()));
        }
        modelo.addAttribute("rut", rut);
        return VISTA_RUT;
    }

    @PostMapping("/afiliados")
    @PreAuthorize("hasAuthority('PERMISO_AFI_C') and hasAuthority('PERMISO_AFI_X')")
    public String registrar(@RequestParam Map<String, String> campos, Model modelo, RedirectAttributes redireccion) {
        Rut rut;
        try {
            rut = Rut.de(campos.get("rut"));
        } catch (RutInvalidoException e) {
            modelo.addAttribute(ERRORES, Map.of("rut", "El RUT no es válido"));
            return VISTA_RUT;
        }
        try {
            long id = servicio.registrarExistente(rut, FormularioFicha.leer(campos));
            redireccion.addFlashAttribute(MENSAJE, "Afiliado registrado");
            return "redirect:/afiliados/" + id;
        } catch (AfiliadoInvalidoException e) {
            return ficha(modelo, null, rut, campos, Map.of(e.campo(), e.getMessage()));
        } catch (AntecedenteInvalidoException e) {
            return ficha(modelo, null, rut, campos, Map.of(e.campo(), e.getMessage()));
        }
    }

    @GetMapping("/afiliados/{id}")
    @PreAuthorize("hasAuthority('PERMISO_AFI_V')")
    public String ver(@PathVariable long id, Model modelo) {
        Ficha guardada = servicio.ficha(id);
        Map<String, String> valores = FormularioFicha.valores(guardada.datos());
        valores.put("version", String.valueOf(guardada.version()));
        return ficha(modelo, guardada, guardada.rut(), valores, Map.of());
    }

    @PostMapping("/afiliados/{id}")
    @PreAuthorize("hasAuthority('PERMISO_AFI_M')")
    public String modificar(@PathVariable long id, @RequestParam int version, @RequestParam Map<String, String> campos,
            Model modelo, RedirectAttributes redireccion) {
        Ficha guardada = servicio.ficha(id);
        try {
            servicio.modificar(id, version, FormularioFicha.leer(campos));
            redireccion.addFlashAttribute(MENSAJE, "Ficha guardada");
            return "redirect:/afiliados/" + id;
        } catch (AfiliadoInvalidoException e) {
            return ficha(modelo, guardada, guardada.rut(), campos, Map.of(e.campo(), e.getMessage()));
        } catch (AntecedenteInvalidoException e) {
            return ficha(modelo, guardada, guardada.rut(), campos, Map.of(e.campo(), e.getMessage()));
        }
    }

    /** S-2: anular una ficha registrada por error. */
    @PostMapping("/afiliados/{id}/anular")
    @PreAuthorize("hasAuthority('PERMISO_AFI_N')")
    public String anular(@PathVariable long id, @RequestParam(defaultValue = "") String motivo,
            RedirectAttributes redireccion) {
        try {
            servicio.anular(id, motivo);
            redireccion.addFlashAttribute(MENSAJE, "Registro anulado");
            return "redirect:/afiliados";
        } catch (AfiliadoInvalidoException e) {
            redireccion.addFlashAttribute("error", e.getMessage());
            return "redirect:/afiliados/" + id;
        }
    }

    // ------------------------------------------------------------------ armado de la pantalla

    private void exigirRegistro() {
        if (alcances.de(AfiliadosServicio.MODULO_MATRIZ, "CX").esNinguno()) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Sin permiso para registrar afiliados existentes");
        }
    }

    /**
     * @param guardada la ficha guardada; nula en un registro nuevo
     * @param valores  lo que se muestra en los campos: lo guardado o lo que se envió
     */
    private String ficha(Model modelo, Ficha guardada, Rut rut, Map<String, String> valores,
            Map<String, String> errores) {
        boolean editable = guardada == null
                || alcances.de(AfiliadosServicio.MODULO_MATRIZ, "M").incluye(guardada.regionId());
        modelo.addAttribute("ficha", guardada);
        modelo.addAttribute("nuevo", guardada == null);
        modelo.addAttribute("editable", editable);
        modelo.addAttribute("anulable", guardada != null
                && alcances.de(AfiliadosServicio.MODULO_MATRIZ, "N").incluye(guardada.regionId()));
        modelo.addAttribute("sinRegion", guardada != null && guardada.regionId() == null);
        modelo.addAttribute("titulo", titulo(guardada));
        modelo.addAttribute("estado", guardada == null ? null : ESTADOS.get(guardada.estado()));
        modelo.addAttribute("rutNormalizado", rut.valor());
        modelo.addAttribute("rutFormateado", rut.formateado());
        modelo.addAttribute("v", valores);
        modelo.addAttribute(ERRORES, errores);
        modelo.addAttribute("pestana", pestana(errores));
        modelo.addAttribute("contactos", filasDeContacto(valores, editable));
        listas.agregar(modelo, valores);
        return VISTA_FICHA;
    }

    private static String titulo(Ficha guardada) {
        if (guardada == null) {
            return "Registrar afiliado existente";
        }
        DatosFicha d = guardada.datos();
        StringBuilder nombre = new StringBuilder(d.nombres());
        if (d.apellidoPaterno() != null) {
            nombre.append(' ').append(d.apellidoPaterno());
        }
        if (d.apellidoMaterno() != null) {
            nombre.append(' ').append(d.apellidoMaterno());
        }
        return nombre.toString();
    }

    /** La pestaña que se abre: la del campo con error, o la primera. */
    static String pestana(Map<String, String> errores) {
        for (String campo : errores.keySet()) {
            switch (campo) {
                case "situacion_laboral", "calidad_juridica", "institucion_id", "unidad_id", "programa_id", "escalafon",
                        "grado", "asignacion_profesional", "rol_mineduc", "sub_rol", "destacado_en",
                        "fecha_ingreso_institucion", "fecha_afiliacion", "fecha_continuidad",
                        "afiliado_antes_de_jubilar" -> {
                    return "laboral";
                }
                case "institucion_previsional_id", "institucion_salud_id" -> {
                    return "prevision";
                }
                default -> {
                    return "personal";
                }
            }
        }
        return "personal";
    }

    /** Los contactos que hay y, si se puede editar, filas en blanco para agregar (funciona sin JavaScript). */
    private static List<FilaContacto> filasDeContacto(Map<String, String> valores, boolean editable) {
        int filas = 0;
        while (valores.containsKey("contacto_" + filas + "_nombre")
                || valores.containsKey("contacto_" + filas + "_correo")
                || valores.containsKey("contacto_" + filas + "_telefono")) {
            filas++;
        }
        List<FilaContacto> contactos = new ArrayList<>();
        int total = editable ? filas + CONTACTOS_EN_BLANCO : filas;
        for (int i = 0; i < total; i++) {
            contactos.add(new FilaContacto(i));
        }
        return contactos;
    }

    private static Map<String, String> mapa(String... pares) {
        Map<String, String> mapa = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            mapa.put(pares[i], pares[i + 1]);
        }
        return mapa;
    }
}
