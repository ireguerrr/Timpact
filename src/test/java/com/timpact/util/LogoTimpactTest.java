package com.timpact.util;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// El logo sale de un único SVG: se comprueba que el SVG tiene todas sus piezas (con estilo en
// base.css), que no hay imágenes sueltas del logo y que el PNG y el .ico que se generan
// a partir de él son correctos.
class LogoTimpactTest {

    @Test
    void elSvgTieneTodasLasPiezasDelLogo() {
        List<String[]> trazos = LogoTimpact.trazos();
        List<String> clases = trazos.stream().map(t -> t[0]).toList();
        assertEquals(List.of("logo-anillo", "logo-cuarto", "logo-t"), clases, "Anillo azul, cuarto naranja y T, sin fondo");
        assertEquals(clases, LogoTimpact.trazos(true).stream().map(t -> t[0]).toList(),
                "La variante de 16 y 24 px tiene las mismas piezas, solo más gruesas");
        trazos.forEach(t -> assertTrue(t[1].startsWith("M"), "Trazado vacío o mal escrito en " + t[0]));
    }

    @Test
    void cadaPiezaTieneSuEstiloEnBaseCss() throws IOException {
        String css;
        try (InputStream in = getClass().getResourceAsStream("/com/timpact/css/base.css")) {
            css = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (String[] t : LogoTimpact.trazos()) {
            assertTrue(css.contains("." + t[0] + " "), "Falta la regla ." + t[0] + " en base.css");
        }
    }

    @Test
    void laVarianteSimpleTieneTrazoMasGrueso() throws IOException {
        String css;
        try (InputStream in = getClass().getResourceAsStream("/com/timpact/css/base.css")) {
            css = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertTrue(css.contains(".logo-simple .logo-anillo"), "Falta el trazo grueso de la variante simple");
        assertTrue(css.contains("-fx-stroke-line-cap: butt"), "Las puntas del anillo deben ser planas");
    }

    @Test
    void hayUnIconoDeVentanaPorTamanoConFondoTransparente() throws IOException {
        assertNull(getClass().getResource("/com/timpact/img/timpact-logo.png"), "El logo grande sigue siendo solo el SVG");
        assertNotNull(getClass().getResource("/com/timpact/img/timpact-logo.svg"));
        for (int lado : LogoTimpact.TAMANOS_ICONO) {
            String ruta = "/com/timpact/img/" + LogoTimpact.archivoIcono(lado);
            assertNotNull(getClass().getResource(ruta), "Falta " + ruta + " (mvnw compile javafx:run@generar-icono)");
            BufferedImage icono = ImageIO.read(getClass().getResource(ruta));
            assertEquals(lado, icono.getWidth(), ruta);
            assertEquals(lado, icono.getHeight(), ruta);
            assertEquals(0, icono.getRGB(0, 0) >>> 24, ruta + ": la esquina debe ser transparente");
        }
    }

    @Test
    void elIcoDelEjecutableTieneTodosLosTamanos() throws IOException {
        // Timpact.ico, junto a las imágenes de la app: lo usa jpackage con --icon
        ByteBuffer ico = ByteBuffer.wrap(Files.readAllBytes(Path.of("src/main/resources/com/timpact/img/Timpact.ico"))).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(6, ico.getShort(4), "16, 24, 32, 48, 64 y 256");
        for (int i = 0; i < LogoTimpact.TAMANOS_ICO.length; i++) {
            int lado = Byte.toUnsignedInt(ico.get(6 + 16 * i));
            assertEquals(LogoTimpact.TAMANOS_ICO[i] % 256, lado, "Entrada " + i + " (256 se escribe como 0)");
        }
    }

    @Test
    void elPngGeneradoSeLeeConLosMismosPixeles() throws IOException {
        int[] argb = {0xFF3B6A8E, 0x00000000, 0x80E8A66A, 0xFFFFFFFF};          // 2 x 2
        BufferedImage leida = ImageIO.read(new ByteArrayInputStream(GeneradorIcono.png(2, argb)));
        assertNotNull(leida, "Java debería poder leer el PNG");
        assertEquals(2, leida.getWidth());
        assertEquals(0xFF3B6A8E, leida.getRGB(0, 0));
        assertEquals(0x80E8A66A, leida.getRGB(0, 1));
        assertEquals(0xFFFFFFFF, leida.getRGB(1, 1));
        assertEquals(0, leida.getRGB(1, 0) >>> 24, "El píxel transparente debe seguir siéndolo");
    }

    @Test
    void elIcoTieneUnaEntradaPorTamanoYEl256SeEscribeComoCero() {
        byte[] a = {1, 2, 3}, b = {4, 5};
        ByteBuffer ico = ByteBuffer.wrap(GeneradorIcono.ico(List.of(a, b), new int[]{16, 256}))
                                   .order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(0, ico.getShort(0));            // reservado
        assertEquals(1, ico.getShort(2));            // 1 = icono
        assertEquals(2, ico.getShort(4));            // dos imágenes
        assertEquals(16, ico.get(6));                // primera entrada: 16 px
        assertEquals(3, ico.getInt(6 + 8));          // ocupa 3 bytes
        assertEquals(6 + 32, ico.getInt(6 + 12));    // y empieza tras las dos entradas
        assertEquals(0, ico.get(22));                // segunda entrada: 256 se escribe como 0
        assertEquals(6 + 32 + 3, ico.getInt(22 + 12));
        assertEquals(4, ico.get(6 + 32 + 3));        // los datos de la segunda imagen están donde dice
        assertEquals(6 + 32 + 5, ico.capacity(), "Tamaño total = cabecera + entradas + datos");
    }
}
