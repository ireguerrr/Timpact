package com.timpact.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Lo que mitiga el parpadeo al redimensionar la ventana (README, «Decisiones de producto»): el fondo de la escena es el del
// tema (no el blanco por defecto) y la barra lateral tiene un ancho fijo en píxeles que no cambia con la letra.
class RedimensionarTest {

    @Test
    void elFondoDeLaEscenaEsElDeCadaTema() throws IOException {
        assertEquals(Tema.FONDO_CLARO.toUpperCase(), fondo("tema-claro.css"), "Tema.FONDO_CLARO = -c-fondo del tema claro");
        assertEquals(Tema.FONDO_OSCURO.toUpperCase(), fondo("tema-oscuro.css"), "Tema.FONDO_OSCURO = -c-fondo del tema oscuro");
    }

    @Test
    void laBarraLateralTieneUnAnchoFijoEnPixeles() throws IOException {
        String css = leer("base.css");
        Matcher regla = Pattern.compile("\\.lateral-desplazamiento, \\.lateral-desplazamiento:focused \\{([^}]*)}").matcher(css);
        assertTrue(regla.find(), "Falta la regla del menú lateral");
        String cuerpo = regla.group(1);
        Matcher anchos = Pattern.compile("-fx-(min|pref|max)-width:\\s*([0-9.]+)(px|em)").matcher(cuerpo);
        String valor = null;
        int encontrados = 0;
        while (anchos.find()) {
            encontrados++;
            assertEquals("px", anchos.group(3), "En píxeles: con em cambia de ancho al crecer la letra");
            if (valor == null) valor = anchos.group(2);
            assertEquals(valor, anchos.group(2), "min = pref = max");
        }
        assertEquals(3, encontrados, "min, pref y max");
    }

    private static String fondo(String tema) throws IOException {
        Matcher m = Pattern.compile("-c-fondo:\\s*(#[0-9A-Fa-f]{6})").matcher(leer(tema));
        assertTrue(m.find(), tema + ": falta -c-fondo");
        return m.group(1).toUpperCase();
    }

    private static String leer(String hoja) throws IOException {
        try (InputStream in = RedimensionarTest.class.getResourceAsStream("/com/timpact/css/" + hoja)) {
            assertNotNull(in, hoja);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
