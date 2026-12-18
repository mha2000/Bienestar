package cl.mineduc.bienestar.catalogo.internal;

import static cl.mineduc.bienestar.catalogo.internal.Campo.entero;
import static cl.mineduc.bienestar.catalogo.internal.Campo.mayusculas;
import static cl.mineduc.bienestar.catalogo.internal.Campo.opcion;
import static cl.mineduc.bienestar.catalogo.internal.Campo.referencia;
import static cl.mineduc.bienestar.catalogo.internal.Campo.sino;
import static cl.mineduc.bienestar.catalogo.internal.Campo.texto;

import cl.mineduc.bienestar.catalogo.Catalogo;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Descripción de un catálogo simple (D-P6-4): tabla, títulos, campos y valores únicos. La pantalla genérica y el
 * servicio genérico se arman con estas descripciones; solo usan los nombres de tabla y columna de aquí.
 *
 * @param ruta            segmento de la dirección, por ejemplo {@code comunas}
 * @param titulo          plural para mostrar, por ejemplo «Comunas»
 * @param singular        por ejemplo «comuna»
 * @param femenino        para «Nueva comuna» o «Nuevo parentesco»
 * @param columnaCodigo   nula si el catálogo no tiene código
 * @param expresionNombre expresión SQL del nombre para mostrar, sobre el alias {@code t}
 */
record DefinicionCatalogo(Catalogo catalogo, String tabla, String ruta, String titulo, String singular,
        boolean femenino, String grupo, List<Campo> campos, List<Unico> unicos, String columnaCodigo,
        String expresionNombre) {

    /** Combinación de columnas que no se repite; el mensaje se muestra junto a {@code campo}. */
    record Unico(List<String> columnas, String campo, String mensaje) {
    }

    static final List<String> GRUPOS = List.of("Territorio", "Instituciones", "Previsión y salud", "Personas",
            "Beneficios");

    /** Opciones del tipo de beneficio (catalogo.beneficio.tipo). */
    static final Map<String, String> TIPOS_BENEFICIO = ordenado("MEDICO", "Médico", "SUBSIDIO", "Subsidio");

    private static final Map<Catalogo, DefinicionCatalogo> TODAS = definir();

    static DefinicionCatalogo de(Catalogo catalogo) {
        return TODAS.get(catalogo);
    }

    static List<DefinicionCatalogo> todas() {
        return List.copyOf(TODAS.values());
    }

    static Optional<DefinicionCatalogo> porRuta(String ruta) {
        return TODAS.values().stream().filter(d -> d.ruta().equals(ruta)).findFirst();
    }

    Optional<Campo> campo(String columna) {
        return campos.stream().filter(c -> c.columna().equals(columna)).findFirst();
    }

    /** Referencia al nivel superior de la jerarquía, si tiene. */
    Optional<Campo> padre() {
        return campos.stream().filter(Campo::padre).findFirst();
    }

    /** «Nueva comuna», «Nuevo parentesco». */
    String nuevo() {
        return (femenino ? "Nueva " : "Nuevo ") + singular;
    }

    /** «Comuna», para encabezados. */
    String singularMayuscula() {
        return Character.toUpperCase(singular.charAt(0)) + singular.substring(1);
    }

    private static Map<Catalogo, DefinicionCatalogo> definir() {
        Campo codigo3 = texto("codigo", "Código", false, 3, true);
        Campo nombre80 = texto("nombre", "Nombre", false, 80, true);
        Unico codigoUnico = new Unico(List.of("codigo"), "codigo", "El código ya existe");
        Unico nombreUnico = new Unico(List.of("nombre"), "nombre", "El nombre ya existe");

        List<DefinicionCatalogo> lista = new ArrayList<>();
        lista.add(new DefinicionCatalogo(Catalogo.REGION, "region", "regiones", "Regiones", "región", true,
                "Territorio", List.of(codigo3, nombre80), List.of(codigoUnico, nombreUnico), "codigo", "t.nombre"));
        lista.add(new DefinicionCatalogo(Catalogo.PROVINCIA, "provincia", "provincias", "Provincias", "provincia",
                true, "Territorio",
                List.of(referencia("region_id", "Región", true, Catalogo.REGION, true, true), codigo3, nombre80),
                List.of(new Unico(List.of("region_id", "codigo"), "codigo", "El código ya existe en la región")),
                "codigo", "t.nombre"));
        lista.add(new DefinicionCatalogo(Catalogo.COMUNA, "comuna", "comunas", "Comunas", "comuna", true,
                "Territorio",
                List.of(referencia("provincia_id", "Provincia", true, Catalogo.PROVINCIA, true, true),
                        texto("codigo", "Código", false, 5, true), nombre80),
                List.of(codigoUnico, new Unico(List.of("provincia_id", "nombre"), "nombre",
                        "El nombre ya existe en la provincia")),
                "codigo", "t.nombre"));
        lista.add(new DefinicionCatalogo(Catalogo.INSTITUCION, "institucion", "instituciones", "Instituciones",
                "institución", true, "Instituciones", List.of(texto("nombre", "Nombre", false, 120, true)),
                List.of(nombreUnico), null, "t.nombre"));
        lista.add(new DefinicionCatalogo(Catalogo.UNIDAD, "unidad", "unidades", "Unidades", "unidad", true,
                "Instituciones",
                List.of(texto("codigo", "Código", false, 10, true), texto("nombre", "Nombre", false, 150, true),
                        referencia("institucion_id", "Institución", true, Catalogo.INSTITUCION, false, false),
                        referencia("comuna_id", "Comuna", true, Catalogo.COMUNA, false, false),
                        texto("direccion", "Dirección", true, 200, false),
                        texto("telefono", "Teléfono", false, 20, false)),
                List.of(codigoUnico), "codigo", "t.nombre"));
        lista.add(new DefinicionCatalogo(Catalogo.PROGRAMA, "programa", "programas", "Programas", "programa", false,
                "Instituciones",
                List.of(texto("codigo", "Código", false, 5, true), texto("nombre", "Nombre", false, 100, false)),
                List.of(codigoUnico), "codigo", "coalesce(t.nombre, t.codigo)"));
        lista.add(new DefinicionCatalogo(Catalogo.PREVISION, "institucion_previsional", "prevision", "AFP e IPS",
                "institución previsional", true, "Previsión y salud",
                List.of(opcion("regimen", "Régimen", false, ordenado("AFP", "AFP", "IPS", "IPS")), nombre80),
                List.of(new Unico(List.of("regimen", "nombre"), "nombre", "El nombre ya existe en el régimen")),
                null, "t.nombre"));
        lista.add(new DefinicionCatalogo(Catalogo.SALUD, "institucion_salud", "salud", "Fonasa e Isapres",
                "institución de salud", true, "Previsión y salud",
                List.of(opcion("sistema", "Sistema", false, ordenado("FONASA", "Fonasa", "ISAPRE", "Isapre")),
                        nombre80),
                List.of(nombreUnico), null, "t.nombre"));
        lista.add(new DefinicionCatalogo(Catalogo.PARENTESCO, "parentesco", "parentescos", "Parentescos",
                "parentesco", false, "Personas", List.of(texto("nombre", "Nombre", false, 40, true)),
                List.of(nombreUnico), null, "t.nombre"));
        // P6B, RF-CAT-002: nemónico único sin distinguir mayúsculas y guardado en mayúsculas (S-1)
        lista.add(new DefinicionCatalogo(Catalogo.NEMONICO, "nemonico", "nemonicos", "Nemónicos", "nemónico", false,
                "Beneficios",
                List.of(mayusculas("codigo", "Nemónico", false, 12), texto("nombre", "Nombre", false, 150, true)),
                List.of(new Unico(List.of("codigo"), "codigo", "El nemónico ya existe")), "codigo",
                "t.codigo || ' · ' || t.nombre"));
        lista.add(new DefinicionCatalogo(Catalogo.BENEFICIO, "beneficio", "beneficios", "Beneficios", "beneficio",
                false, "Beneficios",
                List.of(referencia("nemonico_id", "Nemónico", false, Catalogo.NEMONICO, true, true),
                        texto("nombre", "Nombre", false, 200, true),
                        opcion("tipo", "Tipo", false, TIPOS_BENEFICIO),
                        sino("es_catastrofe", "Catástrofe", true),
                        entero("carencia_meses", "Carencia en meses", true, 120, false)),
                List.of(new Unico(List.of("nemonico_id", "nombre"), "nombre", "El beneficio ya existe en el nemónico")),
                null, "t.nombre"));
        lista.add(new DefinicionCatalogo(Catalogo.CODIGO_CONTABLE, "codigo_contable", "codigos-contables",
                "Códigos contables", "código contable", false, "Beneficios",
                List.of(texto("codigo", "Código", false, 10, true),
                        texto("descripcion", "Descripción", true, 150, true)),
                List.of(codigoUnico), "codigo", "t.codigo || ' · ' || t.descripcion"));

        // E2-P4.1, D-E2-4: bancos con su código SBIF, sembrados desde la lista de la CMF
        lista.add(new DefinicionCatalogo(Catalogo.BANCO, "banco", "bancos", "Bancos", "banco", false,
                "Instituciones", List.of(texto("codigo", "Código", false, 3, true), nombre80),
                List.of(codigoUnico, nombreUnico), "codigo", "t.nombre"));

        Map<Catalogo, DefinicionCatalogo> mapa = new EnumMap<>(Catalogo.class);
        lista.forEach(d -> mapa.put(d.catalogo(), d));
        return Collections.unmodifiableMap(mapa);
    }

    private static Map<String, String> ordenado(String... pares) {
        Map<String, String> mapa = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            mapa.put(pares[i], pares[i + 1]);
        }
        return Collections.unmodifiableMap(mapa);
    }
}
