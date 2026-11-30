package com.timpact.util;

import java.awt.AWTException;
import java.awt.EventQueue;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;

/**
 * Notificaciones nativas de Windows con java.awt.SystemTray: un icono de Timpact en la bandeja
 * mientras la app está abierta y, desde él, los avisos de «este deseo ha terminado su pausa».
 * Si el sistema no tiene bandeja (o no hay pantalla, como en las pruebas), no hace nada.
 *
 * Hilos: AWT y JavaFX tienen cada uno el suyo. Todo lo de AWT se hace en el suyo
 * (EventQueue.invokeLater) y lo que pasa al pulsar la notificación vuelve al de JavaFX
 * (Platform.runLater).
 *
 * @author Irene Guerrero Recio
 */
public class NotificacionWindows {

    private static final int LADO_ICONO = 32;           // icono de la bandeja de Windows, en píxeles
    private static TrayIcon icono;

    private NotificacionWindows() {
    }

    /**
     * Pone el icono en la bandeja. {@code alPulsar} se ejecuta (en el hilo de JavaFX) cuando el
     * usuario pulsa una notificación. Llamarlo otra vez no añade otro icono.
     */
    public static void iniciar(Runnable alPulsar) {
        if (icono != null || !SystemTray.isSupported()) return;
        Image logo = LogoTimpact.imagen(LADO_ICONO);              // se dibuja en el hilo de JavaFX
        BufferedImage imagen = aImagenAwt(logo);
        EventQueue.invokeLater(() -> {
            try {
                TrayIcon nuevo = new TrayIcon(imagen, "Timpact");
                nuevo.setImageAutoSize(true);
                nuevo.addActionListener(e -> Platform.runLater(alPulsar));
                SystemTray.getSystemTray().add(nuevo);
                icono = nuevo;
            } catch (AWTException e) {
                Logger.getLogger("Timpact").log(Level.WARNING, "No se ha podido poner el icono en la bandeja", e);
            }
        });
    }

    /** Enseña una notificación de Windows (si hay bandeja). */
    public static void mostrar(String titulo, String texto) {
        EventQueue.invokeLater(() -> {
            if (icono != null) icono.displayMessage(titulo, texto, TrayIcon.MessageType.INFO);
        });
    }

    /** Quita el icono de la bandeja al cerrar la app (si no, Java no termina). */
    public static void cerrar() {
        EventQueue.invokeLater(() -> {
            if (icono != null) SystemTray.getSystemTray().remove(icono);
            icono = null;
        });
    }

    // Copia los píxeles de una imagen de JavaFX a una de AWT (sin la librería javafx-swing)
    private static BufferedImage aImagenAwt(Image imagen) {
        int ancho = (int) imagen.getWidth(), alto = (int) imagen.getHeight();
        BufferedImage copia = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        PixelReader pixeles = imagen.getPixelReader();
        for (int y = 0; y < alto; y++) {
            for (int x = 0; x < ancho; x++) {
                copia.setRGB(x, y, pixeles.getArgb(x, y));
            }
        }
        return copia;
    }
}
