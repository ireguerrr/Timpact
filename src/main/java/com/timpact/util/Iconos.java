package com.timpact.util;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;

/**
 * Iconos que se repiten en varias pantallas y se crean desde el código. Así el mismo icono es siempre el
 * mismo SVG, del mismo tamaño y color, esté donde esté.
 *
 * @author Irene Guerrero Recio
 */
public final class Iconos {

    /**
     * El icono de información (i), en una caja de 18 x 18: un círculo, el palo y el punto. Es el mismo
     * trazo que el botón «¿Cómo se calcula?» de Perfil (perfil.fxml); una prueba comprueba que coinciden.
     */
    public static final String INFORMACION = "M2.25 9a6.75 6.75 0 1 0 13.5 0a6.75 6.75 0 1 0-13.5 0M9 8.25v4.5M9 5.6v0.15";
    /** Lado de la caja del icono de información, en píxeles. */
    public static final double LADO_INFORMACION = 18;
    /** El aspa «×» de cerrar un aviso o eliminar una fila, en una caja de 14 x 14. */
    public static final String ASPA = "M3 3l8 8M11 3l-8 8";
    private static final double LADO_ASPA = 14;

    private Iconos() {
    }

    /**
     * Un trazo SVG dentro de una caja transparente de {@code lado} x {@code lado}: así el icono ocupa
     * siempre lo mismo aunque su dibujo no llegue a los bordes. El color lo pone el CSS según la clase.
     */
    public static Group enCaja(String trazo, double lado, String clase) {
        SVGPath dibujo = new SVGPath();
        dibujo.setContent(trazo);
        dibujo.getStyleClass().add(clase);
        return new Group(new Rectangle(lado, lado, Color.TRANSPARENT), dibujo);
    }

    /**
     * Un icono (i) nuevo, listo para poner en una etiqueta, un enlace o una cabecera de tabla. Lleva la
     * clase {@code icono-informacion}: en el CSS va en el gris de los iconos, como en Perfil.
     */
    public static Group informacion() {
        Group icono = enCaja(INFORMACION, LADO_INFORMACION, "icono");
        icono.getStyleClass().add("icono-informacion");
        return icono;
    }

    /** Un aspa «×» nueva, para el botón de cerrar un aviso o el de eliminar una fila. */
    public static Group aspa() {
        return enCaja(ASPA, LADO_ASPA, "icono");
    }
}
