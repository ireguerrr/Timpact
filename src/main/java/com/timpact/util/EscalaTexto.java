package com.timpact.util;

import com.timpact.services.EscalaTextoService;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.scene.Parent;
import javafx.scene.Scene;

/**
 * Aplica a la ventana el tamaño de letra que calcula {@link EscalaTextoService}.
 * Pone «-fx-font-size» en la raíz de la escena: como base.css usa em, todo crece a la vez.
 * Las medidas que se calculan en código (anchos de columnas, formulario de Compras) se
 * multiplican por {@link #factor()} y se recalculan cuando cambia {@link #tamanoProperty()}.
 *
 * @author Irene Guerrero Recio
 */
public class EscalaTexto {

    private static final EscalaTextoService SERVICIO = new EscalaTextoService();
    private static final ReadOnlyDoubleWrapper TAMANO = new ReadOnlyDoubleWrapper(EscalaTextoService.TAMANO_MINIMO);

    private EscalaTexto() {
    }

    /** Ajusta la letra de la escena a su tamaño ahora y cada vez que cambie el ancho o el alto. */
    public static void seguirVentana(Scene escena) {
        escena.widthProperty().addListener((obs, antes, ahora) -> actualizar(escena));
        escena.heightProperty().addListener((obs, antes, ahora) -> actualizar(escena));
        actualizar(escena);
    }

    private static void actualizar(Scene escena) {
        double tamano = SERVICIO.tamanoBase(escena.getWidth());
        if (tamano != TAMANO.get() || escena.getRoot().getStyle().isEmpty()) {
            TAMANO.set(tamano);
            aplicar(escena.getRoot());
        }
    }

    /** Pone el tamaño de letra actual en un nodo raíz (también se usa en los diálogos). */
    public static void aplicar(Parent raiz) {
        raiz.setStyle("-fx-font-size: " + TAMANO.get() + "px;");
    }

    /** Tamaño base actual de la letra, en píxeles. */
    public static double tamano() {
        return TAMANO.get();
    }

    /** Propiedad observable del tamaño base, para recalcular medidas cuando cambia. */
    public static ReadOnlyDoubleProperty tamanoProperty() {
        return TAMANO.getReadOnlyProperty();
    }

    /** Factor por el que multiplicar una medida en píxeles del diseño original (hecho a 14 px). */
    public static double factor() {
        return SERVICIO.factor(TAMANO.get());
    }
}
