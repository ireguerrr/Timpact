package com.timpact.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Reglas del estilo de base.css que no se pueden expresar con variables en JavaFX CSS:
// una escala única de tamaños de letra y otra de espaciados, énfasis con seminegrita (nunca negrita) y
// superficies planas (sin sombras ni degradados, salvo el propio logo).
class EscalaTipograficaTest {

    // 1.07em (15 px): la etiqueta principal de tarjeta (peso normal) y la conclusión de tarjeta (seminegrita)
    // de Estadísticas.
    // Los seis niveles con la letra base de 14 px: apoyo 13, texto 14, título de tarjeta 16, título de
    // sección 20, título de página 28 y cifra grande 34 (56 solo en la Calculadora); y los 14 px de la raíz
    private static final Set<String> ESCALA = Set.of("0.93em", "1em", "1.07em", "1.14em", "1.43em", "2em",
            "2.43em", "4em", "14px");
    private static final double BASE = 14;
    // Escala de espaciado (esp-1 a esp-8 en base.css) y el 0 de «sin separación»
    private static final Set<String> ESPACIADOS = Set.of("0", "4", "8", "12", "16", "24", "32");
    private static final String[] PANTALLAS = {"main", "perfil", "calculadora", "compras", "deseos", "estadisticas"};

    private record Regla(String selector, String cuerpo) { }

    @Test
    void todosLosTamanosDeLetraSonDeLaEscala() throws IOException {
        List<String> fuera = new ArrayList<>();
        for (Regla r : reglas()) {
            // La equivalencia va DENTRO de unas horas destacadas: su em es relativo a ellas (ver base.css)
            if (r.selector().contains("tiempo-equivalencia")) continue;
            Matcher m = Pattern.compile("-fx-font-size:\\s*([0-9.]+(em|px))").matcher(r.cuerpo());
            while (m.find()) {
                if (!ESCALA.contains(m.group(1))) fuera.add(r.selector().trim() + " → " + m.group(1));
            }
        }
        assertTrue(fuera.isEmpty(), "Tamaños fuera de la escala: " + fuera);
    }

    // Nada de 12 px: con la letra base más pequeña (14 px), ningún tamaño baja de 13 px. Las equivalencias
    // de dentro de una cifra se miden sobre la cifra de la que cuelgan (34, 28 o 14 px)
    @Test
    void nadaBajaDe13Px() throws IOException {
        List<String> pequenos = new ArrayList<>();
        for (Regla r : reglas()) {
            Matcher m = Pattern.compile("-fx-font-size:\\s*([0-9.]+)(em|px)").matcher(r.cuerpo());
            while (m.find()) {
                double valor = Double.parseDouble(m.group(1));
                double padre = !r.selector().contains("tiempo-equivalencia") ? BASE
                             : r.selector().contains("fila-totales") ? BASE
                             : r.selector().contains("balance") || r.selector().contains("estrecho") ? 2 * BASE : 2.43 * BASE;
                double px = m.group(2).equals("px") ? valor : valor * padre;
                if (px < 12.95) pequenos.add(r.selector().trim() + " → " + String.format("%.1f px", px));
            }
        }
        assertTrue(pequenos.isEmpty(), "Tamaños por debajo de 13 px: " + pequenos);
    }

    @Test
    void todosLosEspaciadosSonDeLaEscala() throws IOException {
        List<String> fuera = new ArrayList<>();
        Matcher css = Pattern.compile("-fx-(spacing|hgap|vgap):\\s*([0-9.]+)").matcher(base());
        while (css.find()) {
            if (!ESPACIADOS.contains(css.group(2))) fuera.add("base.css: " + css.group());
        }
        for (String pantalla : PANTALLAS) {
            Matcher fxml = Pattern.compile("\\b(spacing|hgap|vgap)=\"([0-9.]+)\"").matcher(leer("/com/timpact/view/" + pantalla + ".fxml"));
            while (fxml.find()) {
                if (!ESPACIADOS.contains(fxml.group(2))) fuera.add(pantalla + ".fxml: " + fxml.group());
            }
        }
        assertTrue(fuera.isEmpty(), "Espaciados fuera de la escala 4/8/12/16/24/32: " + fuera);
    }

    @Test
    void elTextoDeApoyoVaSiempreEnGrisNuncaEnVerdeNiEnNaranja() throws IOException {
        // en base.css, las dos clases de apoyo usan el gris de apoyo
        for (Regla r : reglas()) {
            String selector = r.selector().trim();
            if (selector.equals(".explicacion") || selector.equals(".ayuda")) {
                assertTrue(r.cuerpo().contains("-fx-text-fill: -c-texto-secundario"), selector + " no va en el gris de apoyo");
            }
        }
        // y en las pantallas ninguna etiqueta de apoyo lleva un tono de gasto o de recuperado
        List<String> mal = new ArrayList<>();
        for (String pantalla : PANTALLAS) {
            Matcher m = Pattern.compile("styleClass=\"([^\"]*)\"").matcher(leer("/com/timpact/view/" + pantalla + ".fxml"));
            while (m.find()) {
                String clases = m.group(1);
                boolean apoyo = clases.matches(".*\\b(explicacion|ayuda)\\b.*");
                boolean color = clases.matches(".*\\b(tono-gasto|tono-positivo)\\b.*");
                if (apoyo && color) mal.add(pantalla + ".fxml: " + clases);
            }
        }
        assertTrue(mal.isEmpty(), "Apoyo en verde o naranja: " + mal);
    }

    // El color va en el dato, no en su título: ningún .nombre-dato lleva tono, y las cifras del resumen
    // de Compras (todas del mismo tipo) tampoco
    @Test
    void losTitulosDeLasTarjetasVanNeutros() throws IOException {
        List<String> mal = new ArrayList<>();
        for (String pantalla : PANTALLAS) {
            Matcher m = Pattern.compile("styleClass=\"([^\"]*)\"").matcher(leer("/com/timpact/view/" + pantalla + ".fxml"));
            while (m.find()) {
                if (m.group(1).matches(".*\\bnombre-dato\\b.*") && m.group(1).contains("tono-")) mal.add(pantalla + ": " + m.group(1));
            }
        }
        assertTrue(mal.isEmpty(), "Títulos de tarjeta con color: " + mal);
        String compras = leer("/com/timpact/view/compras.fxml");
        for (String cifra : List.of("lblHorasTotal", "lblEurosTotal", "lblHorasMes")) {
            assertTrue(compras.contains("fx:id=\"" + cifra + "\" styleClass=\"dato\""), cifra + " va en el color de texto");
        }
    }

    // Una decisión es de la persona: las opciones (Lo compro / deseos / Descartar) llevan las tres relleno
    // sólido y comparten regla, así que miden y pesan lo mismo y ninguna predomina; solo cambia el tono
    @Test
    void lasOpcionesDeUnaDecisionPesanLoMismo() throws IOException {
        for (String pantalla : List.of("calculadora", "deseos")) {
            Matcher m = Pattern.compile("styleClass=\"([^\"]*boton-(comprar|desear|descartar)[^\"]*)\"")
                    .matcher(leer("/com/timpact/view/" + pantalla + ".fxml"));
            int opciones = 0;
            while (m.find()) {
                opciones++;
                assertFalse(m.group(1).contains("boton-primario"), pantalla + ": una opción no es la acción principal");
            }
            assertTrue(opciones >= 2, pantalla + ": faltan las opciones de la decisión");
        }
        boolean reglaComun = false;
        for (Regla r : reglas()) {
            String sel = r.selector();
            if (sel.contains(":")) continue;
            boolean todas = sel.contains(".boton-comprar") && sel.contains(".boton-desear")
                    && sel.contains(".boton-descartar") && sel.contains(".boton-primario");
            if (todas) {
                reglaComun = true;
                assertTrue(r.cuerpo().contains("-c-sobre-relleno"), "Texto blanco sobre el relleno");
                assertTrue(r.cuerpo().contains("Segoe UI Semibold"), "Todas en seminegrita");
            } else if (sel.matches(".*\\.boton-(comprar|desear|descartar)\\b.*")) {
                assertTrue(r.cuerpo().contains("-c-relleno-"), sel + ": relleno sólido de su tono");
            }
            if (sel.matches(".*\\.boton-(primario|comprar|desear|descartar)\\b.*")) {
                assertFalse(r.cuerpo().contains("dropshadow") || r.cuerpo().contains("gradient"),
                        sel + ": sin sombras ni degradados");
            }
        }
        assertTrue(reglaComun, "Las tres opciones y la acción principal comparten la misma regla de tipo y borde");
    }

    @Test
    void elRellenoAzulEsParaLaAccionPrincipalDeLaPantalla() throws IOException {
        assertTrue(leer("/com/timpact/view/calculadora.fxml").contains("fx:id=\"btnCalcular\" text=\"Calcular\" onAction=\"#onCalcular\" styleClass=\"boton, boton-primario\""));
        assertTrue(leer("/com/timpact/view/compras.fxml").contains("fx:id=\"btnAnadir\" text=\"+ Añadir compra\" onAction=\"#onNueva\" styleClass=\"boton, boton-primario\""));
        assertTrue(leer("/com/timpact/view/perfil.fxml").contains("text=\"Guardar perfil\" onAction=\"#onGuardar\" styleClass=\"boton, boton-primario\""));
        String perfil = leer("/com/timpact/view/perfil.fxml");
        assertEquals(1, Pattern.compile("boton-primario").matcher(perfil).results().count(), "Perfil: solo Guardar va relleno");
    }

    @Test
    void elEnfasisEsSeminegritaNuncaNegrita() throws IOException {
        String css = base();
        assertFalse(css.contains("font-weight: bold"), "Usa -fx-font-family: \"Segoe UI Semibold\", no negrita");
        assertTrue(css.contains("\"Segoe UI Semibold\""));
    }

    @Test
    void sinSombrasNiDegradadosSalvoElLogo() throws IOException {
        List<String> adornos = new ArrayList<>();
        for (Regla r : reglas()) {
            boolean logo = r.selector().contains("logo");
            if (!logo && (r.cuerpo().contains("dropshadow") || r.cuerpo().contains("gradient"))) {
                adornos.add(r.selector().trim());
            }
        }
        assertTrue(adornos.isEmpty(), "Superficies que no son planas: " + adornos);
    }

    private static List<Regla> reglas() throws IOException {
        String css = base().replaceAll("(?s)/\\*.*?\\*/", "");      // sin comentarios
        List<Regla> lista = new ArrayList<>();
        Matcher m = Pattern.compile("([^{}]+)\\{([^}]*)}").matcher(css);
        while (m.find()) {
            lista.add(new Regla(m.group(1), m.group(2)));
        }
        return lista;
    }

    private static String base() throws IOException {
        return leer("/com/timpact/css/base.css");
    }

    private static String leer(String recurso) throws IOException {
        try (InputStream in = EscalaTipograficaTest.class.getResourceAsStream(recurso)) {
            assertNotNull(in, "No se encuentra " + recurso);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
