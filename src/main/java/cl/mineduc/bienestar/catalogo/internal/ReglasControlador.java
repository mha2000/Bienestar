package cl.mineduc.bienestar.catalogo.internal;

import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.catalogo.ValorCatalogo;
import cl.mineduc.bienestar.catalogo.internal.CatalogosControlador.Opcion;
import cl.mineduc.bienestar.catalogo.internal.ReglasServicio.Copia;
import cl.mineduc.bienestar.catalogo.internal.ReglasServicio.Cuenta;
import cl.mineduc.bienestar.catalogo.internal.ReglasServicio.DatosRegla;
import cl.mineduc.bienestar.catalogo.internal.ReglasServicio.Fila;
import cl.mineduc.bienestar.catalogo.internal.ReglasServicio.Filtro;
import cl.mineduc.bienestar.catalogo.internal.ReglasServicio.Regla;
import cl.mineduc.bienestar.comun.ExportadorTabular;
import cl.mineduc.bienestar.consejo.Acuerdo;
import cl.mineduc.bienestar.consejo.Acuerdos;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * PT-05, Reglas y topes (RF-CAT-002, RF-CAT-004; P-02): grilla por año, ficha con códigos contables, nueva versión
 * (S-2) y copiar año (S-3). Ver con V; crear y copiar con C; modificar y nueva versión con M; exportar con E.
 */
@Controller
class ReglasControlador {

    /** Filas en blanco de la tabla de códigos contables, que funciona sin JavaScript. */
    static final int CUENTAS_EN_BLANCO = 3;

    /** Fila de la grilla, con los valores ya formateados. */
    public record VistaFila(long id, String nemonico, String beneficio, String sistema, String porcentaje,
            String tope, String topeAnual, String vigencia, String acuerdo, String codigoContable) {
    }

    /** Fila de la tabla de códigos contables de la ficha. */
    public record FilaCuenta(int indice, String valor, boolean predeterminada) {
    }

    private final ReglasServicio servicio;
    private final Catalogos catalogos;
    private final Acuerdos acuerdos;

    ReglasControlador(ReglasServicio servicio, Catalogos catalogos, Acuerdos acuerdos) {
        this.servicio = servicio;
        this.catalogos = catalogos;
        this.acuerdos = acuerdos;
    }

    @GetMapping("/catalogos/reglas")
    @PreAuthorize("hasAuthority('PERMISO_CAT_V')")
    public String grilla(@RequestParam(required = false) Integer anio, @RequestParam(required = false) Long nemonico,
            @RequestParam(required = false) String sistema, @RequestParam(required = false) String vigentesAl,
            @RequestParam(defaultValue = "1") int pagina, Model modelo) {
        Filtro filtro = filtro(anio, nemonico, sistema, vigentesAl, pagina);
        ReglasServicio.Pagina resultado = servicio.buscar(filtro);
        Map<Long, String> referencias = new HashMap<>();
        List<VistaFila> filas = resultado.filas().stream().map(f -> vista(f, referencias)).toList();
        modelo.addAttribute("filtro", filtro);
        modelo.addAttribute("vigentesAl", filtro.vigentesAl() == null ? null : filtro.vigentesAl().toString());
        modelo.addAttribute("resultado", resultado);
        modelo.addAttribute("filas", filas);
        modelo.addAttribute("anios", anios(filtro.anio()));
        modelo.addAttribute("nemonicos", opciones(catalogos.vigentes(Catalogo.NEMONICO)));
        return "catalogo/reglas";
    }

    @GetMapping("/catalogos/reglas/exportar")
    @PreAuthorize("hasAuthority('PERMISO_CAT_E')")
    public ResponseEntity<byte[]> exportar(@RequestParam(required = false) Integer anio,
            @RequestParam(required = false) Long nemonico, @RequestParam(required = false) String sistema,
            @RequestParam(required = false) String vigentesAl, @RequestParam(defaultValue = "csv") String formato) {
        ExportadorTabular.Archivo archivo = servicio.exportar(filtro(anio, nemonico, sistema, vigentesAl, 1),
                formato);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(archivo.nombre()).build().toString())
                .contentType(MediaType.parseMediaType(archivo.tipo())).body(archivo.contenido());
    }

    @GetMapping("/catalogos/reglas/nuevo")
    @PreAuthorize("hasAuthority('PERMISO_CAT_C')")
    public String nuevo(Model modelo) {
        Map<String, String> valores = new HashMap<>();
        valores.put("vigente_desde", LocalDate.of(Formatos.hoy().getYear() + 1, 1, 1).toString());
        return ficha(modelo, null, valores, List.of(), null);
    }

    @PostMapping("/catalogos/reglas")
    @PreAuthorize("hasAuthority('PERMISO_CAT_C')")
    public String crear(@RequestParam Map<String, String> campos,
            @RequestParam(name = "cuenta", required = false) List<String> cuentas, Model modelo,
            RedirectAttributes redireccion) {
        try {
            long id = servicio.crear(datos(campos, cuentas, true));
            redireccion.addFlashAttribute("mensaje", "Regla guardada");
            return "redirect:/catalogos/reglas/" + id;
        } catch (CatalogoInvalidoException e) {
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return ficha(modelo, null, campos, filasCuentas(cuentas, campos.get("predeterminada")), null);
        }
    }

    @GetMapping("/catalogos/reglas/copiar")
    @PreAuthorize("hasAuthority('PERMISO_CAT_C')")
    public String copiar(Model modelo) {
        int anio = Formatos.hoy().getYear();
        Map<String, String> valores = new HashMap<>();
        valores.put("origen", String.valueOf(anio));
        valores.put("destino", String.valueOf(anio + 1));
        return formularioCopia(modelo, valores);
    }

    @PostMapping("/catalogos/reglas/copiar")
    @PreAuthorize("hasAuthority('PERMISO_CAT_C')")
    public String copiar(@RequestParam Map<String, String> campos, Model modelo, RedirectAttributes redireccion) {
        try {
            Integer origen = anio("origen", campos.get("origen"));
            Integer destino = anio("destino", campos.get("destino"));
            Copia copia = servicio.copiarAnio(origen, destino,
                    Formatos.leerId("acuerdo_id", campos.get("acuerdo_id"), "Debe indicar el acuerdo del Consejo"));
            redireccion.addFlashAttribute("mensaje", "Se copiaron " + copia.copiadas() + " reglas a " + destino
                    + (copia.omitidas() > 0 ? "; se omitieron " + copia.omitidas()
                            + " que ya tenían regla en ese año" : ""));
            return "redirect:/catalogos/reglas?anio=" + destino;
        } catch (CatalogoInvalidoException e) {
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return formularioCopia(modelo, campos);
        }
    }

    @GetMapping("/catalogos/reglas/{id}")
    @PreAuthorize("hasAuthority('PERMISO_CAT_V')")
    public String ver(@PathVariable long id, Model modelo) {
        Regla regla = servicio.leer(id);
        Map<String, String> valores = new HashMap<>();
        valores.put("beneficio_id", String.valueOf(regla.beneficioId()));
        valores.put("sistema_salud", regla.sistemaSalud());
        valores.put("porcentaje", Formatos.numero(regla.porcentaje()));
        valores.put("tope_beneficio", regla.topeBeneficio() == null ? "" : Formatos.entero(regla.topeBeneficio()));
        valores.put("tope_anual", regla.topeAnual() == null ? "" : Formatos.entero(regla.topeAnual()));
        valores.put("tope_por_valor_pagado", String.valueOf(regla.topePorValorPagado()));
        valores.put("vigente_desde", regla.vigenteDesde().toString());
        valores.put("vigente_hasta", regla.vigenteHasta() == null ? "" : regla.vigenteHasta().toString());
        valores.put("acuerdo_id", regla.acuerdoId() == null ? "" : String.valueOf(regla.acuerdoId()));
        List<FilaCuenta> cuentas = new ArrayList<>();
        for (Cuenta c : regla.cuentas()) {
            cuentas.add(new FilaCuenta(cuentas.size(), String.valueOf(c.codigoContableId()), c.predeterminada()));
        }
        if (!regla.futura(Formatos.hoy())) {
            // S-2: la nueva versión pide su propia fecha de inicio y su acuerdo
            valores.put("vigente_desde", "");
            valores.put("vigente_hasta", "");
            valores.put("acuerdo_id", "");
        }
        return ficha(modelo, regla, valores, cuentas, null);
    }

    /** S-2: modificar una regla que aún no empieza. */
    @PostMapping("/catalogos/reglas/{id}")
    @PreAuthorize("hasAuthority('PERMISO_CAT_M')")
    public String modificar(@PathVariable long id, @RequestParam Map<String, String> campos,
            @RequestParam(name = "cuenta", required = false) List<String> cuentas, Model modelo,
            RedirectAttributes redireccion) {
        Regla regla = servicio.leer(id);
        try {
            servicio.modificar(id, datos(campos, cuentas, false));
            redireccion.addFlashAttribute("mensaje", "Regla guardada");
            return "redirect:/catalogos/reglas/" + id;
        } catch (CatalogoInvalidoException e) {
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return ficha(modelo, regla, campos, filasCuentas(cuentas, campos.get("predeterminada")), null);
        }
    }

    /** S-2: nueva versión de una regla vigente, desde la fecha indicada. */
    @PostMapping("/catalogos/reglas/{id}/version")
    @PreAuthorize("hasAuthority('PERMISO_CAT_M')")
    public String nuevaVersion(@PathVariable long id, @RequestParam Map<String, String> campos,
            @RequestParam(name = "cuenta", required = false) List<String> cuentas, Model modelo,
            RedirectAttributes redireccion) {
        Regla regla = servicio.leer(id);
        try {
            long nueva = servicio.nuevaVersion(id, datos(campos, cuentas, false));
            redireccion.addFlashAttribute("mensaje", "Nueva versión creada");
            return "redirect:/catalogos/reglas/" + nueva;
        } catch (CatalogoInvalidoException e) {
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return ficha(modelo, regla, campos, filasCuentas(cuentas, campos.get("predeterminada")), "version");
        }
    }

    // ------------------------------------------------------------------ ficha

    private String ficha(Model modelo, Regla regla, Map<String, String> valores, List<FilaCuenta> cuentas,
            String modo) {
        LocalDate hoy = Formatos.hoy();
        List<FilaCuenta> filas = new ArrayList<>(cuentas);
        for (int i = 0; i < CUENTAS_EN_BLANCO; i++) {
            filas.add(new FilaCuenta(filas.size(), "", false));
        }
        boolean futura = regla == null || regla.futura(hoy);
        modelo.addAttribute("regla", regla);
        modelo.addAttribute("titulo", regla == null ? "Nueva regla"
                : regla.beneficio() + " · " + ReglasServicio.sistema(regla.sistemaSalud()) + " · " + regla.anio());
        modelo.addAttribute("valores", valores);
        modelo.addAttribute("cuentas", filas);
        modelo.addAttribute("futura", futura);
        modelo.addAttribute("modo", modo != null ? modo : futura ? "guardar" : "version");
        modelo.addAttribute("vigencia", regla == null ? null : Formatos.fecha(regla.vigenteDesde()) + " a "
                + (regla.vigenteHasta() == null ? Formatos.fecha(regla.fin()) : Formatos.fecha(regla.vigenteHasta())));
        modelo.addAttribute("beneficios", servicio.opcionesBeneficio(regla == null ? null : regla.beneficioId())
                .stream().map(b -> new Opcion(String.valueOf(b.id()), b.activo() ? b.etiqueta()
                        : b.etiqueta() + " (inactivo)")).toList());
        modelo.addAttribute("sistemas", List.of(new Opcion("FONASA", "Fonasa"), new Opcion("ISAPRE", "Isapre")));
        List<Opcion> codigos = new ArrayList<>(opciones(catalogos.vigentes(Catalogo.CODIGO_CONTABLE)));
        if (regla != null) {
            for (Cuenta c : regla.cuentas()) {
                String valor = String.valueOf(c.codigoContableId());
                if (codigos.stream().noneMatch(o -> o.valor().equals(valor))) {
                    catalogos.buscar(Catalogo.CODIGO_CONTABLE, c.codigoContableId())
                            .ifPresent(v -> codigos.add(0, new Opcion(valor, v.etiqueta())));
                }
            }
        }
        modelo.addAttribute("codigos", codigos);
        modelo.addAttribute("acuerdos", opcionesAcuerdo(regla == null ? null : regla.acuerdoId()));
        return "catalogo/regla";
    }

    private String formularioCopia(Model modelo, Map<String, String> valores) {
        modelo.addAttribute("valores", valores);
        modelo.addAttribute("acuerdos", opcionesAcuerdo(null));
        return "catalogo/copiar-reglas";
    }

    /** Acuerdos de las sesiones de los dos últimos años, y el que la regla ya cita. */
    private List<Opcion> opcionesAcuerdo(Long incluir) {
        List<Acuerdo> lista = new ArrayList<>(acuerdos.recientes(LocalDate.of(Formatos.hoy().getYear() - 2, 1, 1)));
        if (incluir != null && lista.stream().noneMatch(a -> a.id() == incluir)) {
            acuerdos.buscar(incluir).ifPresent(a -> lista.add(0, a));
        }
        return lista.stream().map(a -> new Opcion(String.valueOf(a.id()), etiqueta(a))).toList();
    }

    /** «Sesión 1/2027 · Acuerdo 2 · Topes 2027». */
    static String etiqueta(Acuerdo a) {
        return "Sesión " + a.sesion() + " · Acuerdo " + a.numero() + " · " + a.materia();
    }

    // ------------------------------------------------------------------ conversión

    /** Convierte el formulario; al modificar o crear versiones, beneficio y sistema son los de la regla. */
    private static DatosRegla datos(Map<String, String> campos, List<String> cuentas, boolean nueva) {
        Long beneficio = nueva ? Formatos.leerId("beneficio_id", campos.get("beneficio_id"), "Debe elegir el beneficio")
                : null;
        String sistema = nueva && !Formatos.vacio(campos.get("sistema_salud")) ? campos.get("sistema_salud").strip()
                : null;
        return new DatosRegla(beneficio, sistema,
                Formatos.leerDecimal("porcentaje", campos.get("porcentaje"), "El porcentaje debe ser un número"),
                Formatos.leerPesos("tope_beneficio", campos.get("tope_beneficio")),
                Formatos.leerPesos("tope_anual", campos.get("tope_anual")),
                "true".equals(campos.get("tope_por_valor_pagado")),
                Formatos.leerFecha("vigente_desde", campos.get("vigente_desde"), "La fecha no es válida"),
                Formatos.leerFecha("vigente_hasta", campos.get("vigente_hasta"), "La fecha no es válida"),
                Formatos.leerId("acuerdo_id", campos.get("acuerdo_id"), "Debe indicar el acuerdo del Consejo"),
                cuentas(cuentas, campos.get("predeterminada")));
    }

    /**
     * Las filas vacías se ignoran (una fila se quita vaciándola). {@code predeterminada} es el índice de la fila
     * marcada; si hay un solo código y ninguno marcado, ese es el predeterminado.
     */
    static List<Cuenta> cuentas(List<String> valores, String predeterminada) {
        List<Cuenta> cuentas = new ArrayList<>();
        if (valores == null) {
            return cuentas;
        }
        Map<Integer, Long> elegidas = new LinkedHashMap<>();
        for (int i = 0; i < valores.size(); i++) {
            Long id = Formatos.leerId("cuentas", valores.get(i), "Debe elegir el código contable");
            if (id != null) {
                elegidas.put(i, id);
            }
        }
        String marcada = predeterminada == null ? "" : predeterminada.strip();
        boolean unaSola = elegidas.size() == 1 && marcada.isEmpty();
        elegidas.forEach((indice, id) -> cuentas.add(new Cuenta(id, unaSola || marcada.equals(indice.toString()))));
        return cuentas;
    }

    private static List<FilaCuenta> filasCuentas(List<String> valores, String predeterminada) {
        List<FilaCuenta> filas = new ArrayList<>();
        if (valores != null) {
            for (int i = 0; i < valores.size(); i++) {
                String valor = valores.get(i) == null ? "" : valores.get(i).strip();
                if (!valor.isEmpty()) {
                    filas.add(new FilaCuenta(filas.size(), valor, String.valueOf(i).equals(predeterminada)));
                }
            }
        }
        return filas;
    }

    private static Integer anio(String campo, String texto) {
        if (Formatos.vacio(texto)) {
            return null;
        }
        try {
            int anio = Integer.parseInt(texto.strip());
            if (anio >= 2000 && anio <= 2100) {
                return anio;
            }
        } catch (NumberFormatException e) {
            // se informa abajo
        }
        throw new CatalogoInvalidoException(campo, "Ingrese un año entre 2000 y 2100");
    }

    private static Filtro filtro(Integer anio, Long nemonico, String sistema, String vigentesAl, int pagina) {
        LocalDate al;
        try {
            al = Formatos.leerFecha("vigentesAl", vigentesAl, "");
        } catch (CatalogoInvalidoException e) {
            al = null;
        }
        return new Filtro(anio != null ? anio : Formatos.hoy().getYear(), nemonico, sistema, al, pagina);
    }

    private VistaFila vista(Fila f, Map<Long, String> referencias) {
        String acuerdo = f.acuerdoId() == null ? "" : referencias.computeIfAbsent(f.acuerdoId(),
                id -> acuerdos.buscar(id).map(a -> a.sesion() + " · N.º " + a.numero()).orElse(""));
        String hasta = f.vigenteHasta() == null ? "—" : Formatos.fecha(f.vigenteHasta());
        return new VistaFila(f.id(), f.nemonico(), f.beneficio(), ReglasServicio.sistema(f.sistemaSalud()),
                Formatos.numero(f.porcentaje()), Formatos.pesos(f.topeBeneficio()), Formatos.pesos(f.topeAnual()),
                Formatos.fecha(f.vigenteDesde()) + " a " + hasta, acuerdo,
                f.codigoContable() == null ? "Falta" : f.codigoContable());
    }

    /** El año elegido y los dos anteriores y siguientes al actual. */
    private static List<Integer> anios(int elegido) {
        int actual = Formatos.hoy().getYear();
        List<Integer> anios = new ArrayList<>();
        for (int a = actual + 2; a >= actual - 2; a--) {
            anios.add(a);
        }
        if (!anios.contains(elegido)) {
            anios.add(elegido);
        }
        return anios;
    }

    private static List<Opcion> opciones(List<ValorCatalogo> valores) {
        return valores.stream().map(v -> new Opcion(String.valueOf(v.id()), v.etiqueta())).toList();
    }
}
