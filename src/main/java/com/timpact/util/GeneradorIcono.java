package com.timpact.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;

/**
 * Genera, a partir del logo SVG, Timpact.ico (el icono del ejecutable) y los PNG de los iconos de la
 * ventana (img/icono-16.png ... icono-256.png, con fondo transparente), para que el .exe, la barra de
 * título, la barra de tareas y Alt+Tab tengan exactamente el mismo dibujo. Windows necesita un .ico:
 * es un archivo con varias imágenes del mismo icono (16, 24, 32... 256 px) y Windows usa la que le
 * encaja. Cada imagen va guardada en formato PNG dentro del .ico (admitido desde Windows Vista).
 *
 * Uso (desde la carpeta del proyecto): {@code mvnw compile javafx:run@generar-icono}
 * Escribe Timpact.ico y los PNG en src/main/resources/com/timpact/img (o el .ico en la ruta del primer
 * argumento y los PNG en la carpeta del segundo).
 *
 * @author Irene Guerrero Recio
 */
public class GeneradorIcono {

    /** Carpeta de las imágenes de la app, desde la carpeta del proyecto: ahí van el .ico y los PNG. */
    static final String CARPETA_IMAGENES = "src/main/resources/com/timpact/img";

    private GeneradorIcono() {
    }

    /** Dibuja el logo a cada tamaño con JavaFX y guarda el .ico y los PNG. */
    public static void main(String[] args) throws Exception {
        Path carpetaPng = Path.of(args.length > 1 ? args[1] : CARPETA_IMAGENES);
        Path destino = args.length > 0 ? Path.of(args[0]) : Path.of(CARPETA_IMAGENES, "Timpact.ico");
        CompletableFuture<List<byte[]>> pngs = new CompletableFuture<>();
        Platform.startup(() -> {
            try {
                List<byte[]> lista = new ArrayList<>();
                for (int lado : LogoTimpact.TAMANOS_ICONO) {
                    lista.add(png(lado, pixeles(LogoTimpact.imagen(lado), lado)));
                }
                pngs.complete(lista);
            } catch (Exception e) {
                pngs.completeExceptionally(e);
            }
        });
        List<byte[]> paraIco = new ArrayList<>();                // solo los tamaños del .ico
        for (int lado : LogoTimpact.TAMANOS_ICO) {
            paraIco.add(pngs.get().get(Arrays.stream(LogoTimpact.TAMANOS_ICONO).boxed().toList().indexOf(lado)));
        }
        Files.write(destino, ico(paraIco, LogoTimpact.TAMANOS_ICO));
        for (int i = 0; i < LogoTimpact.TAMANOS_ICONO.length; i++) {
            Files.write(carpetaPng.resolve(LogoTimpact.archivoIcono(LogoTimpact.TAMANOS_ICONO[i])), pngs.get().get(i));
        }
        Platform.exit();
        Logger.getLogger("Timpact").info("Icono generado: " + destino.toAbsolutePath() + " y sus PNG en " + carpetaPng.toAbsolutePath());
    }

    // Píxeles ARGB de la imagen, fila a fila
    private static int[] pixeles(Image imagen, int lado) {
        PixelReader lector = imagen.getPixelReader();
        int[] argb = new int[lado * lado];
        for (int y = 0; y < lado; y++) {
            for (int x = 0; x < lado; x++) {
                argb[y * lado + x] = lector.getArgb(x, y);
            }
        }
        return argb;
    }

    /**
     * Codifica una imagen cuadrada en PNG (color RGBA de 8 bits por canal).
     * Un PNG es: firma + bloque IHDR (medidas) + bloque IDAT (píxeles comprimidos) + bloque IEND.
     */
    public static byte[] png(int lado, int[] argb) throws IOException {
        ByteArrayOutputStream filas = new ByteArrayOutputStream();
        try (DeflaterOutputStream comprimido = new DeflaterOutputStream(filas, new Deflater(Deflater.BEST_COMPRESSION))) {
            for (int y = 0; y < lado; y++) {
                comprimido.write(0);                                         // filtro 0: la fila va tal cual
                for (int x = 0; x < lado; x++) {
                    int pixel = argb[y * lado + x];
                    comprimido.write(pixel >> 16 & 0xFF);                        // R
                    comprimido.write(pixel >> 8 & 0xFF);                         // G
                    comprimido.write(pixel & 0xFF);                              // B
                    comprimido.write(pixel >>> 24);                              // A (transparencia)
                }
            }
        }
        ByteBuffer cabecera = ByteBuffer.allocate(13);              // PNG usa big-endian
        cabecera.putInt(lado).putInt(lado).put((byte) 8).put((byte) 6).put((byte) 0).put((byte) 0).put((byte) 0);

        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        salida.write(new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
        bloque(salida, "IHDR", cabecera.array());
        bloque(salida, "IDAT", filas.toByteArray());
        bloque(salida, "IEND", new byte[0]);
        return salida.toByteArray();
    }

    // Bloque de un PNG: longitud + tipo + datos + CRC32 (de tipo y datos)
    private static void bloque(ByteArrayOutputStream salida, String tipo, byte[] datos) throws IOException {
        byte[] t = tipo.getBytes(StandardCharsets.US_ASCII);
        CRC32 crc = new CRC32();
        crc.update(t);
        crc.update(datos);
        salida.write(ByteBuffer.allocate(4).putInt(datos.length).array());
        salida.write(t);
        salida.write(datos);
        salida.write(ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
    }

    /**
     * Junta varias imágenes PNG en un .ico. Formato (little-endian): cabecera de 6 bytes,
     * una entrada de 16 bytes por imagen (medidas, tamaño y posición) y después las imágenes.
     * En la entrada, un lado de 256 se escribe como 0 (solo cabe un byte).
     */
    public static byte[] ico(List<byte[]> pngs, int[] lados) {
        int total = 6 + 16 * pngs.size() + pngs.stream().mapToInt(p -> p.length).sum();
        ByteBuffer bytes = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        bytes.putShort((short) 0).putShort((short) 1).putShort((short) pngs.size());   // reservado, tipo 1 = icono, nº
        int posicion = 6 + 16 * pngs.size();
        for (int i = 0; i < pngs.size(); i++) {
            bytes.put((byte) (lados[i] >= 256 ? 0 : lados[i]));          // ancho
            bytes.put((byte) (lados[i] >= 256 ? 0 : lados[i]));          // alto
            bytes.put((byte) 0).put((byte) 0);                           // sin paleta, reservado
            bytes.putShort((short) 1).putShort((short) 32);              // planos, bits por píxel
            bytes.putInt(pngs.get(i).length).putInt(posicion);
            posicion += pngs.get(i).length;
        }
        pngs.forEach(bytes::put);
        return bytes.array();
    }
}
