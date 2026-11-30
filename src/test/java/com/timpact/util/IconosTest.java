package com.timpact.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// El icono (i) es el mismo SVG en todas partes: el botón «¿Cómo se calcula?» de Perfil (en el FXML), el
// aviso de compra grande de la Calculadora y, desde el código, la cabecera «Momento de decisión» y el
// enlace «Cómo funciona la pausa» de Deseos (Iconos.informacion()).
class IconosTest {

    @Test
    void elIconoDeInformacionEsElMismoQueElDePerfilYElDeLaCalculadora() throws IOException {
        for (String vista : new String[] {"perfil.fxml", "calculadora.fxml"}) {
            assertTrue(leer("/com/timpact/view/" + vista).contains("content=\"" + Iconos.INFORMACION + "\""),
                    vista + ": el (i) debe ser Iconos.INFORMACION");
        }
    }

    @Test
    void deseosUsaElIconoComunYNoUnoPropio() throws IOException {
        // el código fuente, desde la carpeta del proyecto (donde Maven lanza las pruebas)
        String controlador = Files.readString(Path.of("src/main/java/com/timpact/controller/DeseosController.java"));
        assertTrue(controlador.contains("Iconos.informacion()"), "La cabecera y el enlace usan Iconos.informacion()");
        assertTrue(!controlador.contains("ICONO_INFORMACION"), "Sin un segundo dibujo del (i)");
    }

    private static String leer(String recurso) throws IOException {
        try (InputStream in = IconosTest.class.getResourceAsStream(recurso)) {
            assertNotNull(in, "No se encuentra " + recurso);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
