package com.timpact.util;

import com.timpact.services.VentanaService;
import com.timpact.services.VentanaService.Zona;
import java.util.List;
import java.util.prefs.Preferences;
import javafx.stage.Screen;
import javafx.stage.Stage;

/**
 * Recuerda el tamaño, la posición y si la ventana estaba maximizada, como hacen las apps de
 * Windows. Se guarda con Preferences (en el mismo nodo que el tema) al cerrar la ventana y se
 * recupera al abrirla; VentanaService decide si lo guardado aún se ve en alguna pantalla.
 *
 * @author Irene Guerrero Recio
 */
public final class EstadoVentana {

    private static final String X = "ventanaX", Y = "ventanaY", ANCHO = "ventanaAncho", ALTO = "ventanaAlto";
    private static final String MAXIMIZADA = "ventanaMaximizada";
    private static final VentanaService SERVICIO = new VentanaService();

    private EstadoVentana() {
    }

    /**
     * Coloca la ventana donde estaba la última vez (o centrada con el tamaño por defecto) y
     * prepara que se guarde al cerrarla. Se llama antes de {@code stage.show()}.
     */
    public static void restaurar(Stage stage, double anchoPorDefecto, double altoPorDefecto) {
        Preferences prefs = Tema.preferencias();
        Zona guardada = prefs.getDouble(ANCHO, -1) <= 0 ? null : new Zona(prefs.getDouble(X, 0),
                prefs.getDouble(Y, 0), prefs.getDouble(ANCHO, 0), prefs.getDouble(ALTO, 0));
        List<Zona> pantallas = Screen.getScreens().stream().map(s -> s.getVisualBounds())
                .map(b -> new Zona(b.getMinX(), b.getMinY(), b.getWidth(), b.getHeight())).toList();
        Zona zona = SERVICIO.zonaValida(guardada, pantallas, stage.getMinWidth(), stage.getMinHeight());
        if (zona != null) {
            stage.setX(zona.x());
            stage.setY(zona.y());
            stage.setWidth(zona.ancho());
            stage.setHeight(zona.alto());
        } else {
            stage.setWidth(anchoPorDefecto);
            stage.setHeight(altoPorDefecto);
            stage.centerOnScreen();
        }
        stage.setMaximized(zona != null && prefs.getBoolean(MAXIMIZADA, false));
        stage.setOnHidden(e -> guardar(stage));
    }

    // Minimizada no se guarda nada: su posición no sirve y se volvería a abrir como la última vez.
    // Maximizada, se guarda el tamaño de antes de maximizar (el que tendrá al restaurarla).
    // JavaFX no lo da directamente: mientras está maximizada no se actualiza lo guardado.
    private static void guardar(Stage stage) {
        if (stage.isIconified()) return;
        Preferences prefs = Tema.preferencias();
        prefs.putBoolean(MAXIMIZADA, stage.isMaximized());
        if (!stage.isMaximized()) {
            prefs.putDouble(X, stage.getX());
            prefs.putDouble(Y, stage.getY());
            prefs.putDouble(ANCHO, stage.getWidth());
            prefs.putDouble(ALTO, stage.getHeight());
        }
    }
}
