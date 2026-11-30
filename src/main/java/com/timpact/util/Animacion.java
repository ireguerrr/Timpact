package com.timpact.util;

import java.util.function.LongFunction;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleLongProperty;
import javafx.scene.control.Label;
import javafx.util.Duration;

/**
 * El único movimiento de la app: una cifra que cuenta hacia arriba en unos 300 ms. Se usa solo en
 * dos sitios: las horas del resultado de la Calculadora y «Has recuperado…» al descartar.
 * Con la propiedad {@code timpact.animaciones=no} (la ponen las pruebas) el texto final sale al momento.
 *
 * @author Irene Guerrero Recio
 */
public class Animacion {

    /** Propiedad para quitar el movimiento. */
    public static final String PROPIEDAD = "timpact.animaciones";
    private static final Duration DURACION = Duration.millis(300);

    private Animacion() {
    }

    /**
     * La etiqueta cuenta de {@code desde} a {@code hasta} minutos; {@code texto} convierte cada valor
     * en lo que se ve («10 h 23 min»). Al terminar queda siempre el texto final exacto.
     */
    public static void contar(Label etiqueta, long desde, long hasta, LongFunction<String> texto) {
        Object anterior = etiqueta.getProperties().get(PROPIEDAD);
        if (anterior instanceof Animation animacion) animacion.stop();      // un cálculo nuevo corta el anterior
        if ("no".equals(System.getProperty(PROPIEDAD)) || desde == hasta) {
            etiqueta.setText(texto.apply(hasta));
            return;
        }
        SimpleLongProperty valor = new SimpleLongProperty(desde);
        valor.addListener((obs, antes, ahora) -> etiqueta.setText(texto.apply(ahora.longValue())));
        etiqueta.setText(texto.apply(desde));
        Timeline cuenta = new Timeline(new KeyFrame(DURACION, new KeyValue(valor, hasta)));
        cuenta.setOnFinished(e -> etiqueta.setText(texto.apply(hasta)));
        etiqueta.getProperties().put(PROPIEDAD, cuenta);
        cuenta.play();
    }
}
