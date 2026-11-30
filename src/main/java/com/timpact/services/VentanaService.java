package com.timpact.services;

import java.util.List;

/**
 * Reglas para recordar el tamaño y la posición de la ventana entre sesiones.
 * <p>
 * Lo guardado puede no servir al volver a abrir: se ha desconectado el segundo monitor, ha cambiado
 * la resolución o el escalado de Windows... Antes de usarlo se comprueba que la ventana se vería en
 * alguna pantalla y se ajusta su tamaño a esa pantalla. Si no, se abre con el tamaño por defecto.
 * Sin JavaFX: así se puede probar con JUnit normal.
 *
 * @author Irene Guerrero Recio
 */
public class VentanaService {

    /** Parte mínima de la barra de título que tiene que quedar dentro de una pantalla (px). */
    public static final double VISIBLE_MINIMO = 100;
    /** Alto de la franja superior de la ventana que se usa para arrastrarla (px). */
    public static final double ALTO_BARRA_TITULO = 32;

    /** Un rectángulo en coordenadas lógicas de pantalla. */
    public record Zona(double x, double y, double ancho, double alto) {
        double derecha() { return x + ancho; }
        double abajo() { return y + alto; }
    }

    /**
     * La zona guardada ya lista para usar, o null si no se vería en ninguna pantalla.
     * Se ajusta a la pantalla donde está su barra de título: nunca más grande que ella, nunca más
     * pequeña que el mínimo y siempre con la barra de título dentro (para poder moverla).
     *
     * @param guardada  lo último que se guardó (null si nunca se guardó nada)
     * @param pantallas zonas útiles de las pantallas conectadas ahora (sin la barra de tareas)
     */
    public Zona zonaValida(Zona guardada, List<Zona> pantallas, double anchoMinimo, double altoMinimo) {
        if (guardada == null || guardada.ancho() <= 0 || guardada.alto() <= 0) return null;
        for (Zona zona : pantallas) {
            double visible = Math.min(guardada.derecha(), zona.derecha()) - Math.max(guardada.x(), zona.x());
            boolean barraDentro = guardada.y() >= zona.y() - ALTO_BARRA_TITULO / 2
                               && guardada.y() + ALTO_BARRA_TITULO / 2 <= zona.abajo();
            if (visible >= VISIBLE_MINIMO && barraDentro) {
                double ancho = Math.min(zona.ancho(), Math.max(Math.min(anchoMinimo, zona.ancho()), guardada.ancho()));
                double alto = Math.min(zona.alto(), Math.max(Math.min(altoMinimo, zona.alto()), guardada.alto()));
                double x = Math.max(zona.x(), Math.min(guardada.x(), zona.derecha() - ancho));
                double y = Math.max(zona.y(), Math.min(guardada.y(), zona.abajo() - alto));
                return new Zona(x, y, ancho, alto);
            }
        }
        return null;
    }
}
