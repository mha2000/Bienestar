package cl.mineduc.bienestar.consejo.internal;

import cl.mineduc.bienestar.comun.ExportadorTabular;
import cl.mineduc.bienestar.consejo.Acuerdo;
import cl.mineduc.bienestar.consejo.TipoSesion;
import cl.mineduc.bienestar.consejo.internal.ActasServicio.ActaDescargada;
import cl.mineduc.bienestar.consejo.internal.SesionesServicio.FichaSesion;
import cl.mineduc.bienestar.consejo.internal.SesionesServicio.FilaIntegrante;
import cl.mineduc.bienestar.consejo.internal.SesionesServicio.FormularioSesion;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** PT-16 Consejo: lista y ficha de sesiones, asistencia y acta firmada (RF-CSJ-001; P-03). */
@Controller
class SesionesControlador {

    /** Filas vacías que se agregan al final de la nómina para escribir integrantes sin JavaScript. */
    static final int FILAS_EN_BLANCO = 2;

    private static final Pattern CAMPO_INTEGRANTE = Pattern.compile("integrantes\\[(\\d{1,2})]\\.(nombre|representacion|asistio)");

    private final SesionesServicio sesiones;
    private final AcuerdosServicio acuerdos;
    private final ActasServicio actas;
    private final ListadoSesiones listado;
    private final ExportacionSesiones exportacion;

    SesionesControlador(SesionesServicio sesiones, AcuerdosServicio acuerdos, ActasServicio actas,
            ListadoSesiones listado, ExportacionSesiones exportacion) {
        this.sesiones = sesiones;
        this.acuerdos = acuerdos;
        this.actas = actas;
        this.listado = listado;
        this.exportacion = exportacion;
    }

    /** RN-030: exporta la lista con los filtros aplicados; solo con E en P-03 (Jefatura de Bienestar). */
    @GetMapping("/consejo/sesiones/exportar")
    @PreAuthorize("hasAuthority('PERMISO_CSJ_E')")
    public ResponseEntity<byte[]> exportar(@RequestParam(required = false) Integer anio,
            @RequestParam(required = false) String tipo, @RequestParam(required = false) String acta,
            @RequestParam(defaultValue = "fecha") String orden, @RequestParam(defaultValue = "desc") String direccion,
            @RequestParam(defaultValue = "csv") String formato) {
        ExportadorTabular.Archivo archivo = exportacion.exportar(
                new ListadoSesiones.Filtro(anio, tipo, acta, orden, direccion, 1), formato);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(archivo.nombre()).build().toString())
                .contentType(MediaType.parseMediaType(archivo.tipo()))
                .body(archivo.contenido());
    }

    @GetMapping("/consejo/sesiones")
    @PreAuthorize("hasAuthority('PERMISO_CSJ_V')")
    public String lista(@RequestParam(required = false) Integer anio, @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String acta, @RequestParam(defaultValue = "fecha") String orden,
            @RequestParam(defaultValue = "desc") String direccion, @RequestParam(defaultValue = "1") int pagina,
            Model modelo) {
        ListadoSesiones.Filtro filtro = new ListadoSesiones.Filtro(anio, tipo, acta, orden, direccion, pagina);
        modelo.addAttribute("filtro", filtro);
        modelo.addAttribute("resultado", listado.buscar(filtro));
        modelo.addAttribute("anios", listado.anios());
        modelo.addAttribute("tipos", TipoSesion.values());
        modelo.addAttribute("estadosActa", ListadoSesiones.ESTADOS_ACTA);
        return "consejo/sesiones";
    }

    @GetMapping("/consejo/sesiones/nueva")
    @PreAuthorize("hasAuthority('PERMISO_CSJ_C')")
    public String nueva(Model modelo) {
        LocalDate hoy = LocalDate.now();
        Map<String, String> datos = new HashMap<>();
        datos.put("fecha", hoy.toString());
        datos.put("numero", String.valueOf(sesiones.siguienteNumero(hoy.getYear())));
        datos.put("tipo", TipoSesion.ORDINARIA.name());
        return ficha(modelo, null, datos, sesiones.integrantesPropuestos());
    }

    @PostMapping("/consejo/sesiones")
    @PreAuthorize("hasAuthority('PERMISO_CSJ_C')")
    public String crear(@RequestParam Map<String, String> campos, Model modelo, RedirectAttributes redireccion) {
        List<FilaIntegrante> integrantes = integrantes(campos);
        try {
            long id = sesiones.crear(formulario(campos, integrantes));
            redireccion.addFlashAttribute("mensaje", "Sesión guardada");
            return "redirect:/consejo/sesiones/" + id;
        } catch (ConsejoInvalidoException e) {
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return ficha(modelo, null, campos, integrantes);
        }
    }

    @GetMapping("/consejo/sesiones/{id}")
    @PreAuthorize("hasAuthority('PERMISO_CSJ_V')")
    public String ver(@PathVariable long id, Model modelo) {
        FichaSesion sesion = sesiones.buscar(id);
        Map<String, String> datos = new HashMap<>();
        datos.put("fecha", sesion.fecha().toString());
        datos.put("numero", String.valueOf(sesion.numero()));
        datos.put("tipo", sesion.tipo().name());
        return ficha(modelo, id, datos, sesion.integrantes());
    }

    @PostMapping("/consejo/sesiones/{id}")
    @PreAuthorize("hasAuthority('PERMISO_CSJ_M')")
    public String actualizar(@PathVariable long id, @RequestParam Map<String, String> campos, Model modelo,
            RedirectAttributes redireccion) {
        List<FilaIntegrante> integrantes = integrantes(campos);
        try {
            sesiones.actualizar(id, formulario(campos, integrantes));
            redireccion.addFlashAttribute("mensaje", "Sesión guardada");
            return "redirect:/consejo/sesiones/" + id;
        } catch (ConsejoInvalidoException e) {
            sesiones.buscar(id);
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return ficha(modelo, id, campos, integrantes);
        }
    }

    @PostMapping("/consejo/sesiones/{id}/acta")
    @PreAuthorize("hasAuthority('PERMISO_CSJ_M')")
    public String adjuntarActa(@PathVariable long id, @RequestParam(name = "archivo", required = false)
            MultipartFile archivo, RedirectAttributes redireccion) {
        try {
            actas.adjuntar(id, archivo == null ? null : archivo.getOriginalFilename(),
                    archivo == null ? null : archivo.getBytes());
            redireccion.addFlashAttribute("mensaje", "Acta adjuntada");
        } catch (ConsejoInvalidoException e) {
            redireccion.addFlashAttribute("errorActa", e.getMessage());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return "redirect:/consejo/sesiones/" + id + "#acta";
    }

    @GetMapping("/consejo/sesiones/{id}/acta")
    @PreAuthorize("hasAuthority('PERMISO_CSJ_V')")
    public ResponseEntity<byte[]> descargarActa(@PathVariable long id) {
        ActaDescargada acta = actas.descargar(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(acta.documento().nombre(), java.nio.charset.StandardCharsets.UTF_8).build()
                        .toString())
                .contentType(MediaType.parseMediaType(acta.documento().mime()))
                .body(acta.contenido());
    }

    @PostMapping("/consejo/sesiones/{id}/aprobacion")
    @PreAuthorize("hasAuthority('PERMISO_CSJ_M')")
    public String aprobarActa(@PathVariable long id, @RequestParam(required = false) Long aprobadaEn,
            RedirectAttributes redireccion) {
        try {
            actas.aprobar(id, aprobadaEn);
            redireccion.addFlashAttribute("mensaje", "Aprobación del acta registrada");
        } catch (ConsejoInvalidoException e) {
            redireccion.addFlashAttribute("errorActa", e.getMessage());
        }
        return "redirect:/consejo/sesiones/" + id + "#acta";
    }

    private String ficha(Model modelo, Long id, Map<String, String> datos, List<FilaIntegrante> integrantes) {
        List<FilaIntegrante> filas = new ArrayList<>(integrantes);
        for (int i = 0; i < FILAS_EN_BLANCO; i++) {
            filas.add(new FilaIntegrante(null, null, false));
        }
        modelo.addAttribute("id", id);
        modelo.addAttribute("datos", datos);
        modelo.addAttribute("integrantes", filas);
        modelo.addAttribute("tipos", TipoSesion.values());
        if (id != null) {
            FichaSesion sesion = sesiones.buscar(id);
            List<Acuerdo> lista = acuerdos.listarPorSesion(id);
            Map<Long, Integer> enlaces = new LinkedHashMap<>();
            lista.forEach(a -> enlaces.put(a.id(), acuerdos.enlaces(a.id()).size()));
            modelo.addAttribute("sesion", sesion);
            modelo.addAttribute("acuerdos", lista);
            modelo.addAttribute("enlaces", enlaces);
            modelo.addAttribute("acta", actas.acta(id).orElse(null));
            modelo.addAttribute("opcionesAprobacion", actas.sesionesQuePuedenAprobar(id));
            modelo.addAttribute("aprobadaEn", sesion.aprobadaEnSesionId() == null ? null
                    : sesiones.buscar(sesion.aprobadaEnSesionId()));
        }
        return "consejo/sesion";
    }

    /** Filas de la nómina enviadas como integrantes[i].nombre, integrantes[i].representacion e integrantes[i].asistio. */
    static List<FilaIntegrante> integrantes(Map<String, String> campos) {
        Map<Integer, Map<String, String>> filas = new TreeMap<>();
        campos.forEach((nombre, valor) -> {
            Matcher m = CAMPO_INTEGRANTE.matcher(nombre);
            if (m.matches()) {
                filas.computeIfAbsent(Integer.parseInt(m.group(1)), i -> new HashMap<>()).put(m.group(2), valor);
            }
        });
        return filas.values().stream()
                .map(f -> new FilaIntegrante(f.get("nombre"), f.get("representacion"), f.containsKey("asistio")))
                .filter(f -> !(vacio(f.nombre()) && vacio(f.representacion())))
                .toList();
    }

    private static FormularioSesion formulario(Map<String, String> campos, List<FilaIntegrante> integrantes) {
        LocalDate fecha = null;
        String textoFecha = campos.get("fecha");
        if (!vacio(textoFecha)) {
            try {
                fecha = LocalDate.parse(textoFecha.strip());
            } catch (DateTimeParseException e) {
                throw new ConsejoInvalidoException("fecha", "La fecha no es válida");
            }
        }
        Integer numero = null;
        String textoNumero = campos.get("numero");
        if (!vacio(textoNumero)) {
            try {
                numero = Integer.valueOf(textoNumero.strip());
            } catch (NumberFormatException e) {
                throw new ConsejoInvalidoException("numero", "El número de sesión debe ser mayor que cero");
            }
        }
        TipoSesion tipo = null;
        for (TipoSesion t : TipoSesion.values()) {
            if (t.name().equals(campos.get("tipo"))) {
                tipo = t;
            }
        }
        return new FormularioSesion(fecha, numero, tipo, integrantes);
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }
}
