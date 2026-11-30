package com.timpact.util;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// La versión que enseña la app es la del pom.xml, y si el archivo falta o está mal la app no falla
class VersionTest {

    @Test
    void laVersionEsLaDelPom() throws Exception {
        // Maven ejecuta las pruebas desde la carpeta del proyecto, donde está el pom.xml
        String pom = Files.readString(Path.of("pom.xml"), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("<artifactId>Timpact</artifactId>\\s*<version>([^<]+)</version>").matcher(pom);
        assertTrue(m.find(), "No se encuentra la versión en el pom.xml");
        assertEquals(m.group(1).strip(), Version.numero());
        assertEquals("Timpact " + m.group(1).strip(), Version.nombreConVersion());
    }

    @Test
    void sinArchivoLaVersionQuedaVacia() {
        assertEquals("", Version.leer(null));
    }

    @Test
    void sinFiltrarElMarcadorNoSeEnsena() {
        assertEquals("", Version.leer(texto("version=${project.version}")));
    }

    @Test
    void sinLaClaveLaVersionQuedaVacia() {
        assertEquals("", Version.leer(texto("otra=1")));
    }

    @Test
    void leeLaVersionSinEspacios() {
        assertEquals("1.2.3", Version.leer(texto("version= 1.2.3 \n")));
    }

    private static ByteArrayInputStream texto(String contenido) {
        return new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8));
    }
}
