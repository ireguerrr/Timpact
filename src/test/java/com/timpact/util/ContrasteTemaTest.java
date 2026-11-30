package com.timpact.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Contraste de TODOS los textos de la app en los dos temas, con la fórmula de las pautas WCAG 2.1:
// texto >= 4,5:1 y bordes o partes gráficas que identifican un control >= 3:1.
// Lee los colores directamente de tema-claro.css y tema-oscuro.css: si alguien cambia un color y
// deja de leerse bien, esta prueba falla.
class ContrasteTemaTest {

    private static final double TEXTO = 4.5;
    private static final double GRAFICO = 3.0;

    // Fondos sobre los que puede ir texto: ventana, tarjetas, cabeceras y totales de las tablas,
    // cajas informativas (el azul suave de la marca, el de la franja de la Calculadora), hover y la fila seleccionada
    private static final List<String> FONDOS = List.of("-c-fondo", "-c-superficie", "-c-superficie-2",
            "-c-franja-marca", "-c-suave", "-c-fila-sel", "-c-fila-hover");

    // Colores de texto que pueden ir sobre cualquiera de esos fondos
    private static final List<String> TEXTOS = List.of(
            "-c-texto",          // texto normal
            "-c-texto-secundario", // gris de apoyo: explicaciones, subtítulos, cabeceras de tabla y «en curso»
            "-c-texto-suave",    // iconos y flechas: se le exige lo mismo que a un texto (4,5:1), no solo 3:1
            "-c-principal",      // tono marca: cálculo, reflexión, preguntas
            "-c-exito",          // tono positivo: recuperado, refuerzo, descartar
            "-c-peligro"         // errores y «Eliminar»
    );

    @Test
    void laFormulaDaLosValoresConocidos() {
        assertEquals(21.0, contraste("#000000", "#FFFFFF"), 0.01);    // máximo posible
        assertEquals(1.0, contraste("#3A6B8F", "#3A6B8F"), 0.001);    // mismo color
        assertEquals(4.54, contraste("#767676", "#FFFFFF"), 0.01);    // el gris más claro que pasa 4,5:1 en blanco
    }

    @ParameterizedTest
    @ValueSource(strings = {"tema-claro.css", "tema-oscuro.css"})
    void cadaColorDeTextoSeLeeSobreCadaFondo(String tema) throws IOException {
        Map<String, String> c = colores(tema);
        for (String texto : TEXTOS) {
            for (String fondo : FONDOS) {
                comprobar(tema, c, texto, fondo, TEXTO);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"tema-claro.css", "tema-oscuro.css"})
    void elTextoDeCadaBotonYPildoraSeLeeSobreSuRelleno(String tema) throws IOException {
        Map<String, String> c = colores(tema);
        // Botones con relleno sólido: la acción principal (Calcular, Guardar…) y las opciones de una decisión
        // (Lo compro, Añadir a la lista de deseos, Descartar). Texto blanco sobre el relleno, en reposo y al
        // pasar el ratón (4,5:1); el relleno se distingue de la tarjeta (3:1); y el foco, un borde en el
        // color del texto con una línea blanca dentro, se ve sobre la tarjeta (3:1)
        for (String tono : List.of("comprar", "desear", "descartar")) {
            String relleno = "-c-relleno-" + tono;
            comprobar(tema, c, "-c-sobre-relleno", relleno, TEXTO);
            comprobar(tema, c, "-c-sobre-relleno", relleno + "-hover", TEXTO);
            comprobar(tema, c, relleno, "-c-superficie", GRAFICO);
        }
        comprobar(tema, c, "-c-texto", "-c-superficie", GRAFICO);              // borde del foco
        comprobar(tema, c, "-c-sobre-principal", "-c-principal", TEXTO);        // filtro elegido
        comprobar(tema, c, "-c-principal-hover", "-c-nav-activo", TEXTO);       // opción activa del menú
    }

    @ParameterizedTest
    @ValueSource(strings = {"tema-claro.css", "tema-oscuro.css"})
    void losAvisosSeLeen(String tema) throws IOException {
        Map<String, String> c = colores(tema);
        comprobar(tema, c, "-c-texto", "-c-aviso-exito-fondo", TEXTO);
        comprobar(tema, c, "-c-texto", "-c-aviso-error-fondo", TEXTO);
        comprobar(tema, c, "-c-principal", "-c-aviso-exito-fondo", GRAFICO);   // borde de la confirmación
        comprobar(tema, c, "-c-peligro", "-c-aviso-error-fondo", GRAFICO);       // borde del error
        comprobar(tema, c, "-c-superficie", "-c-principal", GRAFICO);          // check del icono de la confirmación
        comprobar(tema, c, "-c-superficie", "-c-exito", GRAFICO);              // check del aviso de horas recuperadas
        comprobar(tema, c, "-c-exito", "-c-aviso-exito-fondo", GRAFICO);       // su icono verde, sobre el aviso
        comprobar(tema, c, "-c-superficie", "-c-peligro", GRAFICO);            // exclamación
    }

    @ParameterizedTest
    @ValueSource(strings = {"tema-claro.css", "tema-oscuro.css"})
    void losCamposSeLeenYSeVen(String tema) throws IOException {
        Map<String, String> c = colores(tema);
        comprobar(tema, c, "-c-texto", "-c-superficie", TEXTO);               // lo que escribe la persona
        comprobar(tema, c, "-c-placeholder", "-c-superficie", TEXTO);         // «Ej. Auriculares»
        comprobar(tema, c, "-c-borde-campo", "-c-superficie", GRAFICO);       // dónde se escribe
    }

    @ParameterizedTest
    @ValueSource(strings = {"tema-claro.css", "tema-oscuro.css"})
    void lasBarrasDeLosGraficosSeDistinguenDelFondo(String tema) throws IOException {
        Map<String, String> c = colores(tema);
        comprobar(tema, c, "-c-acento", "-c-superficie", GRAFICO);            // gasto: balance, motivos, columnas por mes
        comprobar(tema, c, "-c-exito", "-c-superficie", GRAFICO);             // recuperado: balance
        // todas las barras de gasto (balance, mes laboral, motivos y columnas por mes) usan -c-acento
    }

    @ParameterizedTest
    @ValueSource(strings = {"tema-claro.css", "tema-oscuro.css"})
    void elVioletaDelDeseoSeLee(String tema) throws IOException {
        Map<String, String> c = colores(tema);
        comprobar(tema, c, "-c-deseo-texto", "-c-superficie", TEXTO);         // «Añadir a la lista de deseos»
        comprobar(tema, c, "-c-deseo-texto", "-c-deseo-fondo", TEXTO);        // «Listo para decidir» y «2 listos»
        comprobar(tema, c, "-c-deseo-icono", "-c-franja-marca", GRAFICO);     // reloj del aviso de deseos listos
    }

    @ParameterizedTest
    @ValueSource(strings = {"tema-claro.css", "tema-oscuro.css"})
    void laBarraDeLaPausaSeDistingueDeSuPista(String tema) throws IOException {
        Map<String, String> c = colores(tema);
        comprobar(tema, c, "-c-pausa-relleno", "-c-pausa-pista", GRAFICO);
    }

    @ParameterizedTest
    @ValueSource(strings = {"tema-claro.css", "tema-oscuro.css"})
    void losControlesSeDistinguenDelFondo(String tema) throws IOException {
        Map<String, String> c = colores(tema);
        comprobar(tema, c, "-c-borde-boton", "-c-superficie", GRAFICO);        // botones secundarios
        comprobar(tema, c, "-c-peligro", "-c-superficie", GRAFICO);
        comprobar(tema, c, "-c-principal", "-c-superficie", GRAFICO);          // foco y barra de la fila elegida
    }

    @ParameterizedTest
    @ValueSource(strings = {"tema-claro.css", "tema-oscuro.css"})
    void elFondoOscuroNuncaEsNegroPuroYHayDosNivelesDeSuperficie(String tema) throws IOException {
        Map<String, String> c = colores(tema);
        assertTrue(!"#000000".equalsIgnoreCase(c.get("-c-fondo")), tema + ": el fondo no debe ser #000");
        assertTrue(!c.get("-c-superficie").equalsIgnoreCase(c.get("-c-superficie-2")),
                tema + ": debe haber dos niveles de superficie distintos");
    }

    @ParameterizedTest
    @ValueSource(strings = {"tema-claro.css", "tema-oscuro.css"})
    void elIconoLaTendenciaYLaPaletaDelGraficoSeVen(String tema) throws IOException {
        Map<String, String> c = colores(tema);
        c.putAll(colores("base.css"));                    // colores fijos: logo y paleta, iguales en los dos temas
        for (String fondo : List.of("-c-fondo", "-c-superficie")) {
            comprobar(tema, c, "-c-logo-azul", fondo, GRAFICO);       // el anillo, en el menú
        }
        // la línea de la variación, flecha incluida, va en su color: verde si es favorable, naranja si no
        // (y el «+3,2 h respecto a Sep» del gráfico por mes), en la tarjeta
        comprobar(tema, c, "-c-exito", "-c-superficie", TEXTO);
        comprobar(tema, c, "-c-acento-texto", "-c-superficie", TEXTO);
        for (int i = 1; i <= 6; i++) {
            comprobar(tema, c, "-c-serie-" + i, "-c-superficie", GRAFICO); // sectores del gráfico circular
        }
        // dos sectores seguidos se distinguen también por la luminosidad (para quien no distingue bien los
        // colores): al menos 1,5:1 entre cada color y el siguiente, y entre el último y el primero
        for (int i = 1; i <= 6; i++) {
            comprobar(tema, c, "-c-serie-" + i, "-c-serie-" + (i % 6 + 1), 1.5);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"tema-claro.css", "tema-oscuro.css"})
    void elNaranjaDelGastoSeLeeYLaPildoraTambien(String tema) throws IOException {
        Map<String, String> c = colores(tema);
        // texto y cifras de gasto («23 % de tu mes laboral» de la Calculadora): en tarjetas, en el fondo de la ventana («Lo que destaca») y en tablas
        for (String fondo : List.of("-c-fondo", "-c-superficie", "-c-superficie-2")) {
            comprobar(tema, c, "-c-acento-texto", fondo, TEXTO);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"tema-claro.css", "tema-oscuro.css"})
    void lasFranjasDeEquivalenciaYSusSeparadoresSeLeen(String tema) throws IOException {
        Map<String, String> c = colores(tema);
        comprobar(tema, c, "-c-principal", "-c-franja-marca", TEXTO);                    // Calculadora
        comprobar(tema, c, "-c-franja-marca-separador", "-c-franja-marca", GRAFICO);
        comprobar(tema, c, "-c-exito", "-c-franja-exito", TEXTO);                        // Deseos
        comprobar(tema, c, "-c-franja-exito-separador", "-c-franja-exito", GRAFICO);
        comprobar(tema, c, "-c-principal", "-c-franja-marca", GRAFICO);                 // icono de los avisos
        comprobar(tema, c, "-c-franja-marca-borde", "-c-franja-marca", 1.0);            // existe el borde de las cajas
    }

    @ParameterizedTest
    @ValueSource(strings = {"base.css", "tema-claro.css", "tema-oscuro.css"})
    void todosLosAvisosUsanElAzulDeLaMarcaYNoQuedaElCian(String hoja) throws IOException {
        String css;
        try (InputStream in = ContrasteTemaTest.class.getResourceAsStream("/com/timpact/css/" + hoja)) {
            css = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertTrue(!css.contains("-c-caja-info"), hoja + ": las cajas de aviso usan -c-franja-marca, sin cian propio");
    }

    private static void comprobar(String tema, Map<String, String> c, String delante, String detras, double minimo) {
        assertNotNull(c.get(delante), tema + ": falta " + delante);
        assertNotNull(c.get(detras), tema + ": falta " + detras);
        double r = contraste(c.get(delante), c.get(detras));
        assertTrue(r >= minimo, String.format("%s: %s sobre %s tiene un contraste de %.2f:1 (mínimo %.1f:1)",
                tema, delante, detras, r, minimo));
    }

    // Variables «-c-nombre: #RRGGBB;» del bloque .root del tema
    private static Map<String, String> colores(String tema) throws IOException {
        String css;
        try (InputStream in = ContrasteTemaTest.class.getResourceAsStream("/com/timpact/css/" + tema)) {
            assertNotNull(in, "No se encuentra " + tema);
            css = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        String raiz = css.substring(css.indexOf(".root"), css.indexOf('}', css.indexOf(".root")));
        Map<String, String> mapa = new HashMap<>();
        Matcher m = Pattern.compile("(-c-[a-z0-9-]+):\\s*(#[0-9A-Fa-f]{6})").matcher(raiz);
        while (m.find()) {
            mapa.put(m.group(1), m.group(2));
        }
        return mapa;
    }

    /** Relación de contraste WCAG entre dos colores #RRGGBB (de 1:1 a 21:1). */
    static double contraste(String a, String b) {
        double la = luminancia(a), lb = luminancia(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double luminancia(String hex) {
        int rgb = Integer.parseInt(hex.substring(1), 16);
        return 0.2126 * canal((rgb >> 16) & 0xFF) + 0.7152 * canal((rgb >> 8) & 0xFF) + 0.0722 * canal(rgb & 0xFF);
    }

    private static double canal(int valor) {
        double s = valor / 255.0;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }
}
