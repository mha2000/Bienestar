package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.afiliado.internal.AfiliadosControlador.Opcion;
import cl.mineduc.bienestar.afiliado.internal.CuentasBancariasServicio.Cuenta;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.catalogo.ValorCatalogo;
import cl.mineduc.bienestar.comun.NombresDeUsuarios;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Cuenta bancaria de transferencia del afiliado (RF-AFI-006; plan E2-P4.3). Se abre desde la ficha. El permiso y el
 * alcance los aplica el servicio; aquí solo se decide qué acciones se ofrecen. El número viaja en el cuerpo de un
 * POST, nunca en la dirección, y la pantalla lo muestra completo solo a Finanzas y al Jefe de Finanzas.
 */
@Controller
class CuentasBancariasControlador {

    private static final String VISTA = "afiliado/cuenta";
    private static final String MENSAJE = "mensaje";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
    private static final Map<String, String> ESTADOS = Map.of("PENDIENTE", "Pendiente de aprobación",
            "APROBADA", "Aprobada, en uso", "RECHAZADA", "Rechazada", "REEMPLAZADA", "Reemplazada");

    /** Una cuenta, ya con textos para mostrar. */
    public record FilaCuenta(long id, int version, String banco, String tipo, String numero, String estado,
            boolean pendiente, boolean enUso, String registrada, String resuelta, String motivo) {
    }

    private final AfiliadosServicio afiliados;
    private final CuentasBancariasServicio cuentas;
    private final Catalogos catalogos;
    private final NombresDeUsuarios nombres;

    CuentasBancariasControlador(AfiliadosServicio afiliados, CuentasBancariasServicio cuentas, Catalogos catalogos,
            NombresDeUsuarios nombres) {
        this.afiliados = afiliados;
        this.cuentas = cuentas;
        this.catalogos = catalogos;
        this.nombres = nombres;
    }

    @GetMapping("/afiliados/{id}/cuenta")
    @PreAuthorize("hasAuthority('PERMISO_AFI_V')")
    public String ver(@PathVariable long id, Model modelo) {
        return pantalla(modelo, id, Map.of(), Map.of());
    }

    @PostMapping("/afiliados/{id}/cuenta")
    @PreAuthorize("hasAuthority('PERMISO_AFI_V')")
    public String registrar(@PathVariable long id, @RequestParam(name = "banco_id", required = false) Long banco,
            @RequestParam(defaultValue = "") String tipo, @RequestParam(defaultValue = "") String numero,
            Model modelo, RedirectAttributes redireccion) {
        try {
            cuentas.registrar(id, banco, tipo, numero);
            redireccion.addFlashAttribute(MENSAJE, "Cuenta registrada. Queda pendiente hasta que la apruebe el Jefe de "
                    + "Finanzas, y se avisó a la persona");
            return volver(id);
        } catch (AfiliadoInvalidoException e) {
            // El número no se devuelve a la pantalla: se vuelve a escribir
            return pantalla(modelo, id, Map.of(e.campo(), e.getMessage()),
                    Map.of("banco_id", banco == null ? "" : String.valueOf(banco), "tipo", tipo));
        }
    }

    @PostMapping("/afiliados/{id}/cuenta/{cuenta}/aprobar")
    @PreAuthorize("hasAuthority('PERMISO_AFI_X')")
    public String aprobar(@PathVariable long id, @PathVariable long cuenta, @RequestParam int version, Model modelo,
            RedirectAttributes redireccion) {
        propia(id, cuenta);
        try {
            cuentas.aprobar(cuenta, version);
            redireccion.addFlashAttribute(MENSAJE, "Cuenta aprobada: queda en uso para los pagos");
            return volver(id);
        } catch (AfiliadoInvalidoException e) {
            return pantalla(modelo, id, Map.of(e.campo(), e.getMessage()), Map.of());
        }
    }

    @PostMapping("/afiliados/{id}/cuenta/{cuenta}/rechazar")
    @PreAuthorize("hasAuthority('PERMISO_AFI_X')")
    public String rechazar(@PathVariable long id, @PathVariable long cuenta, @RequestParam int version,
            @RequestParam(defaultValue = "") String motivo, Model modelo, RedirectAttributes redireccion) {
        propia(id, cuenta);
        try {
            cuentas.rechazar(cuenta, version, motivo);
            redireccion.addFlashAttribute(MENSAJE, "Cuenta rechazada");
            return volver(id);
        } catch (AfiliadoInvalidoException e) {
            return pantalla(modelo, id, Map.of(e.campo(), e.getMessage()), Map.of());
        }
    }

    /** La cuenta de la dirección debe ser de ese afiliado, que además el usuario puede ver. */
    private void propia(long afiliadoId, long cuentaId) {
        if (cuentas.listar(afiliadoId).stream().noneMatch(c -> c.id() == cuentaId)) {
            throw new NoSuchElementException("No existe la cuenta " + cuentaId);
        }
    }

    private String pantalla(Model modelo, long id, Map<String, String> errores, Map<String, String> valores) {
        Ficha ficha = afiliados.ficha(id);
        List<Cuenta> lista = cuentas.listar(id);
        Map<Long, String> quienes = nombres.de(lista.stream()
                .flatMap(c -> Stream.of(c.registradaPor(), c.resueltaPor())).filter(n -> n != null).collect(Collectors.toSet()));
        boolean pendiente = lista.stream().anyMatch(c -> CuentasBancariasServicio.PENDIENTE.equals(c.estado()));
        boolean puedeAprobar = cuentas.puedeAprobar();

        DatosFicha d = ficha.datos();
        modelo.addAttribute("ficha", ficha);
        modelo.addAttribute("titulo", Stream.of(d.nombres(), d.apellidoPaterno(), d.apellidoMaterno())
                .filter(s -> s != null).collect(Collectors.joining(" ")));
        modelo.addAttribute("rutFormateado", ficha.rut().formateado());
        modelo.addAttribute("errores", errores);
        modelo.addAttribute("valores", valores);
        modelo.addAttribute("puedeRegistrar", cuentas.puedeRegistrar() && !pendiente);
        modelo.addAttribute("hayPendiente", pendiente);
        modelo.addAttribute("puedeAprobar", puedeAprobar);
        modelo.addAttribute("numeroCompleto", cuentas.veNumeroCompleto());
        modelo.addAttribute("cuentas", lista.stream().map(c -> fila(c, quienes)).toList());
        modelo.addAttribute("bancos", bancos());
        modelo.addAttribute("tipos", CuentasBancariasServicio.TIPOS.entrySet().stream()
                .map(e -> new Opcion(e.getKey(), e.getValue())).sorted(Comparator.comparing(Opcion::etiqueta)).toList());
        return VISTA;
    }

    private List<Opcion> bancos() {
        List<Opcion> lista = new ArrayList<>();
        for (ValorCatalogo b : catalogos.vigentes(Catalogo.BANCO)) {
            lista.add(new Opcion(String.valueOf(b.id()), b.nombre()));
        }
        lista.sort(Comparator.comparing(Opcion::etiqueta));
        return lista;
    }

    private static FilaCuenta fila(Cuenta c, Map<Long, String> quienes) {
        String registrada = FECHA.format(c.registradaEn().atZoneSameInstant(ValidadorFicha.ZONA)) + " · "
                + quien(c.registradaPor(), quienes);
        String resuelta = c.resueltaEn() == null ? null
                : FECHA.format(c.resueltaEn().atZoneSameInstant(ValidadorFicha.ZONA)) + " · "
                        + quien(c.resueltaPor(), quienes);
        return new FilaCuenta(c.id(), c.version(), c.banco(), CuentasBancariasServicio.TIPOS.get(c.tipo()), c.numero(),
                ESTADOS.getOrDefault(c.estado(), c.estado()), CuentasBancariasServicio.PENDIENTE.equals(c.estado()),
                CuentasBancariasServicio.APROBADA.equals(c.estado()), registrada, resuelta, c.motivo());
    }

    private static String quien(Long id, Map<Long, String> quienes) {
        return id == null ? "Sistema" : quienes.getOrDefault(id, "Usuario eliminado");
    }

    private static String volver(long id) {
        return "redirect:/afiliados/" + id + "/cuenta";
    }
}
