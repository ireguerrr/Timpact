package com.timpact.util;

import com.timpact.model.PerfilLaboral;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.Duration;
import javafx.util.StringConverter;

/**
 * Ayudas de interfaz que comparten varias pantallas (las de las tablas están en {@link Tablas}).
 *
 * @author Irene Guerrero Recio
 */
public class Pantalla {

    // Una barra de progreso con un valor muy pequeño no se vería: se le da este mínimo
    private static final double PROGRESO_MINIMO = 0.015;

    /** Horas destacadas: ver {@link #tiempoDestacado(Label, String, long, PerfilLaboral)} con «X h Y min». */
    public static void tiempoDestacado(Label cifra, long minutos, PerfilLaboral perfil) {
        tiempoDestacado(cifra, Formato.tiempo(minutos), minutos, perfil);
    }

    /**
     * Horas de una fila de totales: como {@link #tiempoDestacado(Label, long, PerfilLaboral)}, pero la
     * equivalencia sin «de trabajo» («≈ 2,1 semanas»): la columna es estrecha y ya se llama «Tiempo».
     */
    public static void totalDestacado(Label cifra, long minutos, PerfilLaboral perfil) {
        destacar(cifra, Formato.tiempo(minutos),
                Formato.esTiempoGrande(minutos, perfil) ? Formato.tiempoGrandeCorto(minutos, perfil) : null);
    }

    /**
     * Horas destacadas: la cifra es siempre el {@code texto} en «X h Y min» y, si los {@code minutos}
     * llegan a una jornada, debajo y en gris la equivalencia ({@link Formato#tiempoGrande}: «≈ 2,1 semanas
     * de trabajo»). La equivalencia va como «graphic» de la misma etiqueta, así la cifra sigue siendo
     * una sola etiqueta y su texto, las horas.
     */
    public static void tiempoDestacado(Label cifra, String texto, long minutos, PerfilLaboral perfil) {
        destacar(cifra, texto, Formato.esTiempoGrande(minutos, perfil) ? Formato.tiempoGrande(minutos, perfil) : null);
    }

    // Las horas y, si hay equivalencia, debajo y en gris
    private static void destacar(Label cifra, String texto, String textoEquivalencia) {
        cifra.setText(texto);
        if (textoEquivalencia == null) {
            cifra.setGraphic(null);
            cifra.setContentDisplay(ContentDisplay.TEXT_ONLY);
            return;
        }
        // JavaFX centraría el graphic bajo el texto, así que las horas y la equivalencia van juntas en
        // un VBox alineado como la etiqueta, y la etiqueta solo enseña ese VBox. La copia de las horas
        // toma el color y la letra de la etiqueta («inherit» en base.css)
        Label horas = new Label(texto);
        horas.getStyleClass().add("tiempo-grande");
        Label equivalencia = new Label(textoEquivalencia);
        equivalencia.getStyleClass().add("tiempo-equivalencia");
        VBox caja = new VBox(horas, equivalencia);
        caja.setAlignment(cifra.getAlignment().getHpos() == HPos.RIGHT ? Pos.TOP_RIGHT : Pos.TOP_LEFT);
        cifra.setGraphic(caja);
        cifra.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
    }

    /**
     * Ayuda de un botón de decisión: debajo del botón mientras {@code visible} (la primera vez) y,
     * después, solo en el tooltip del botón, para no llenar la pantalla de textos que ya se conocen.
     * Se llama después de poner el texto de la ayuda.
     */
    public static void ayudaPrimeraVez(Label ayuda, Button boton, boolean visible) {
        mostrar(ayuda, visible);
        boton.setTooltip(visible ? null : new Tooltip(ayuda.getText()));
    }

    /**
     * Fila de paneles que se apila en una sola columna cuando no cabe: con la ventana estrecha
     * (p. ej. un portátil de 1366 × 768 con el escalado de Windows al 150 %) cada panel pasa a
     * ocupar todo el ancho, uno debajo de otro, en vez de cortar sus textos. Al ensanchar, vuelve
     * a su sitio. {@code anchoMinimo} está medido con letra de 14 px y crece con la letra.
     */
    public static void columnasAdaptables(GridPane rejilla, double anchoMinimo) {
        List<ColumnConstraints> columnas = new ArrayList<>(rejilla.getColumnConstraints());
        List<RowConstraints> filas = new ArrayList<>(rejilla.getRowConstraints());
        List<Node> hijos = new ArrayList<>(rejilla.getChildren());
        List<int[]> sitios = new ArrayList<>();               // columna, fila y columnas que ocupa
        for (Node nodo : hijos) {
            sitios.add(new int[]{indice(GridPane.getColumnIndex(nodo)), indice(GridPane.getRowIndex(nodo)),
                                 Math.max(1, indice(GridPane.getColumnSpan(nodo)))});
        }
        boolean[] apilada = {false};
        rejilla.widthProperty().addListener((obs, antes, ahora) -> {
            boolean apilar = ahora.doubleValue() > 0 && ahora.doubleValue() < anchoMinimo * EscalaTexto.factor();
            if (apilar == apilada[0]) return;
            apilada[0] = apilar;
            if (apilar) {
                ColumnConstraints unica = new ColumnConstraints();
                unica.setPercentWidth(100);
                rejilla.getColumnConstraints().setAll(unica);
                rejilla.getRowConstraints().clear();
                for (int i = 0; i < hijos.size(); i++) {
                    GridPane.setConstraints(hijos.get(i), 0, i, 1, 1);
                }
            } else {
                rejilla.getColumnConstraints().setAll(columnas);
                rejilla.getRowConstraints().setAll(filas);
                for (int i = 0; i < hijos.size(); i++) {
                    int[] s = sitios.get(i);
                    GridPane.setConstraints(hijos.get(i), s[0], s[1], s[2], 1);
                }
            }
            // El cambio llega en mitad del cálculo del diseño y JavaFX no avisa a los contenedores de
            // arriba (el ScrollPane se quedaba con el alto de antes): se pide otro cálculo al terminar
            Platform.runLater(rejilla::requestLayout);
        });
    }

    private static int indice(Integer valor) {
        return valor == null ? 0 : valor;
    }

    /**
     * Llena un desplegable con una primera opción «sin valor» (null) que se ve como {@code textoVacio}
     * («Sin indicar») y, detrás, los {@code valores} con su texto ({@code texto}).
     */
    public static <T> void desplegableOpcional(ComboBox<T> combo, String textoVacio, List<T> valores,
                                               Function<T, String> texto) {
        List<T> opciones = new ArrayList<>();
        opciones.add(null);
        opciones.addAll(valores);
        combo.getItems().setAll(opciones);
        combo.setConverter(new StringConverter<>() {
            @Override public String toString(T valor) { return valor == null ? textoVacio : texto.apply(valor); }
            @Override public T fromString(String texto) { return null; }
        });
        combo.setCellFactory(lista -> new ListCell<>() {
            @Override protected void updateItem(T valor, boolean vacia) {
                super.updateItem(valor, vacia);
                setText(vacia ? null : combo.getConverter().toString(valor));
            }
        });
        combo.setButtonCell(combo.getCellFactory().call(null));
        combo.setValue(null);
    }

    /**
     * Pone o quita una clase CSS solo si cambia. Quitarla y volver a ponerla en cada cambio de tamaño de
     * la ventana hace que JavaFX vuelva a aplicar el CSS de todo lo que cuelga del nodo en cada fotograma.
     */
    public static void ponerClase(Node nodo, String clase, boolean poner) {
        boolean tiene = nodo.getStyleClass().contains(clase);
        if (poner && !tiene) nodo.getStyleClass().add(clase);
        if (!poner && tiene) nodo.getStyleClass().remove(clase);
    }

    /** Enseña u oculta un nodo; oculto, además no ocupa espacio (managed). */
    public static void mostrar(Node nodo, boolean visible) {
        nodo.setVisible(visible);
        nodo.setManaged(visible);
    }

    /** Marca un campo en rojo y enseña el motivo en la etiqueta de debajo. */
    public static void marcarError(TextField campo, Label error, String texto) {
        if (!campo.getStyleClass().contains("con-error")) {
            campo.getStyleClass().add("con-error");
        }
        error.setText(texto);
        mostrar(error, true);
    }

    /** Quita la marca roja del campo y oculta su mensaje de error. */
    public static void quitarError(TextField campo, Label error) {
        campo.getStyleClass().remove("con-error");
        mostrar(error, false);
    }

    /** El campo no deja escribir más de {@code maximo} caracteres (también al pegar). */
    public static void limitarLongitud(TextField campo, int maximo) {
        campo.setTextFormatter(new TextFormatter<String>(
                cambio -> cambio.getControlNewText().length() <= maximo ? cambio : null));
    }

    /**
     * Valor para una barra de progreso a partir de un porcentaje: entre 0 y 1, con un mínimo
     * para que un porcentaje muy pequeño se siga viendo (0 % sigue siendo una barra vacía).
     */
    public static double progreso(double porcentaje) {
        if (porcentaje <= 0) return 0;
        return Math.min(1, Math.max(porcentaje / 100, PROGRESO_MINIMO));
    }

    /**
     * Ejecuta una acción cada minuto mientras el nodo esté en pantalla. Si al llegar el minuto el
     * nodo ya no está en una ventana visible (se ha cambiado de pantalla o se ha cerrado la
     * ventana), el reloj se para y no vuelve a leer la base de datos.
     */
    public static void cadaMinuto(Node nodo, Runnable accion) {
        Timeline reloj = new Timeline();
        reloj.getKeyFrames().add(new KeyFrame(Duration.minutes(1), evento -> {
            if (enVentanaVisible(nodo)) accion.run();
            else reloj.stop();
        }));
        reloj.setCycleCount(Animation.INDEFINITE);
        // Al cambiar de pantalla el nodo sale de la escena: el reloj se para ya, sin esperar al siguiente minuto
        nodo.sceneProperty().addListener((obs, antes, ahora) -> {
            if (antes != null && ahora == null) reloj.stop();
        });
        reloj.play();
    }

    private static boolean enVentanaVisible(Node nodo) {
        return nodo.getScene() != null && nodo.getScene().getWindow() != null && nodo.getScene().getWindow().isShowing();
    }

    /**
     * La ventana de la escena descarta los eventos de rueda sin movimiento vertical. Algunos ratones y
     * paneles táctiles de Windows envían sin parar una rueda horizontal mínima, y JavaFX cierra los
     * desplegables abiertos con cualquier evento de rueda: el de Categoría se cerraba nada más abrirse.
     * En Timpact nada se desplaza en horizontal, así que no se pierde nada.
     */
    public static void ignorarRuedaHorizontal(Scene escena) {
        if (escena.getWindow() != null) ignorarRuedaHorizontal(escena.getWindow());
        escena.windowProperty().addListener((obs, antes, ventana) -> {
            if (ventana != null) ignorarRuedaHorizontal(ventana);
        });
    }

    // Se envuelve el repartidor de eventos de la ventana: va antes que el que cierra los desplegables
    private static void ignorarRuedaHorizontal(Window ventana) {
        var original = ventana.getEventDispatcher();
        ventana.setEventDispatcher((evento, cadena) ->
                evento instanceof ScrollEvent rueda && rueda.getDeltaY() == 0 ? null : original.dispatchEvent(evento, cadena));
    }
}
