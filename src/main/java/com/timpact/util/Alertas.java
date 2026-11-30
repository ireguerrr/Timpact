package com.timpact.util;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Ventanas de mensaje reutilizables en toda la app.
 * Todas usan los estilos de la ventana principal, así respetan el tema claro u oscuro.
 *
 * @author Irene Guerrero Recio
 */
public class Alertas {

    private static final Logger LOG = Logger.getLogger("Timpact");
    private static final double ANCHO_DIALOGO = 460;       // con letra de 15 px; crece con la letra
    /**
     * Orden de los botones de todos los diálogos (códigos de {@link ButtonBar}): el «+» del principio los
     * empuja todos a la derecha y, sin más huecos, quedan juntos, uno al lado del otro. Es el orden de
     * Windows sin sus huecos: «Aceptar» va antes que «Cancelar» como hasta ahora, y «Comprarlo ya»
     * (OTHER, «U») va después de «Esperar» (CANCEL_CLOSE, «C»). Con el orden de Windows, OTHER quedaba
     * solo entre dos huecos, lejos de los demás.
     */
    static final String ORDEN_BOTONES = "+LEFBXIYNOCUAHR";

    /** Aviso de error con un botón «Aceptar». */
    public static void error(String titulo, String mensaje) {
        mostrar(Alert.AlertType.ERROR, titulo, mensaje);
    }

    /**
     * Error inesperado (archivo, pantalla que no carga...): el detalle técnico se registra
     * con Logger, como en errorBD, y el usuario ve un mensaje claro.
     */
    public static void error(String titulo, String mensaje, Exception causa) {
        LOG.log(Level.SEVERE, titulo, causa);
        error(titulo, mensaje);
    }

    /**
     * Error de base de datos: el usuario ve un mensaje claro en español y el detalle técnico
     * (en inglés, con la traza) se escribe con Logger en la consola, que en el IDE sale en la
     * ventana de salida. Así quien programa puede saber qué ha fallado de verdad.
     * El mensaje sale en el aviso rojo de la ventana ({@link Aviso#error}); si aún no hay
     * ventana (al arrancar), en un diálogo.
     */
    public static void errorBD(String titulo, SQLException causa) {
        LOG.log(Level.SEVERE, titulo, causa);
        if (!Aviso.error(titulo, mensajeAmable(causa))) {
            error(titulo, mensajeAmable(causa));
        }
    }

    // Traduce los errores de SQLite más habituales a un texto que entienda cualquiera
    static String mensajeAmable(SQLException error) {
        String tecnico = error.getMessage() == null ? "" : error.getMessage();
        if (tecnico.contains("UNIQUE")) {
            return "Ya existe otro con ese nombre. Prueba con uno distinto.";
        }
        if (tecnico.contains("FOREIGN KEY")) {
            return "Este dato está relacionado con otros y no se ha podido cambiar. Tus datos siguen como estaban.";
        }
        if (tecnico.contains("CHECK")) {
            return "Algún dato está fuera de los límites (por ejemplo, un precio, unas horas o un texto demasiado largo). "
                    + "Revísalo y vuelve a intentarlo.";
        }
        if (tecnico.contains("locked") || tecnico.contains("busy")) {
            return "La base de datos está ocupada. Cierra otros programas que la estén usando y vuelve a intentarlo.";
        }
        return "Ha habido un problema al acceder a tus datos. Lo que ya tenías guardado sigue a salvo. "
                + "Vuelve a intentarlo y, si continúa, reinicia la aplicación.";
    }

    /** Aviso informativo con un botón «Aceptar». */
    public static void info(String titulo, String mensaje) {
        mostrar(Alert.AlertType.INFORMATION, titulo, mensaje);
    }

    /**
     * Explicación (por ejemplo, la fórmula del valor de la hora): como todos los diálogos, sin icono y
     * con el texto en gris que baja de línea. Un solo botón, así se cierra también con Esc.
     */
    public static void explicar(String titulo, String texto) {
        Alert alerta = new Alert(Alert.AlertType.NONE, texto, new ButtonType("Entendido", ButtonBar.ButtonData.OK_DONE));
        alerta.setHeaderText(titulo);
        aplicarEstilo(alerta);
        Button aceptar = (Button) alerta.getDialogPane().lookupButton(alerta.getButtonTypes().get(0));
        aceptar.getStyleClass().add("boton-primario");
        alerta.showAndWait();
    }

    /**
     * Confirmación de algo que no se puede deshacer: el botón (rojo) solo se activa al escribir
     * {@code palabra} en el campo. Devuelve true si se ha confirmado.
     */
    public static boolean confirmarEscribiendo(String titulo, String mensaje, String palabra, String textoAceptar) {
        TextInputDialog dialogo = new TextInputDialog();
        dialogo.setHeaderText(titulo);
        dialogo.setGraphic(null);
        dialogo.setContentText(mensaje);
        dialogo.getEditor().setPromptText(palabra);
        dialogo.getEditor().setAccessibleText("Escribe " + palabra + " para confirmar");
        aplicarEstilo(dialogo);
        Button aceptar = (Button) dialogo.getDialogPane().lookupButton(ButtonType.OK);
        aceptar.setText(textoAceptar);
        aceptar.getStyleClass().add("boton-peligro");
        aceptar.setDefaultButton(false);                 // Enter no borra nada
        aceptar.disableProperty().bind(dialogo.getEditor().textProperty().isNotEqualTo(palabra));
        return dialogo.showAndWait().map(String::strip).filter(palabra::equals).isPresent();
    }

    /**
     * Confirmación con el texto del botón a medida. Si es peligrosa (eliminar),
     * el botón se pinta en rojo y el botón por defecto es «Cancelar».
     */
    public static boolean confirmar(String titulo, String mensaje, String textoAceptar, boolean peligrosa) {
        return confirmar(titulo, mensaje, textoAceptar, "Cancelar", peligrosa);
    }

    /** Igual, pero también con el texto del botón de cancelar a medida (p. ej. «Esperar») */
    public static boolean confirmar(String titulo, String mensaje, String textoAceptar,
                                    String textoCancelar, boolean peligrosa) {
        ButtonType aceptar = new ButtonType(textoAceptar, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType(textoCancelar, ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, mensaje, cancelar, aceptar);
        alerta.setHeaderText(titulo);
        aplicarEstilo(alerta);

        Button btnAceptar = (Button) alerta.getDialogPane().lookupButton(aceptar);
        Button btnCancelar = (Button) alerta.getDialogPane().lookupButton(cancelar);
        btnAceptar.getStyleClass().add(peligrosa ? "boton-peligro" : "boton-primario");
        if (peligrosa) {                       // evita borrar algo al pulsar Enter sin querer
            btnAceptar.setDefaultButton(false);
            btnCancelar.setDefaultButton(true);
            alerta.setOnShown(e -> btnCancelar.requestFocus());   // y el foco empieza en «Cancelar»
        }
        Optional<ButtonType> respuesta = alerta.showAndWait();
        return respuesta.isPresent() && respuesta.get() == aceptar;
    }

    /**
     * Pregunta con una opción tranquila por defecto (por ejemplo, «Esperar» frente a «Comprarlo ya»).
     * Los dos botones van juntos a la derecha, primero {@code textoEsperar} y luego {@code textoSeguir}.
     * {@code textoEsperar} va relleno de azul, con el foco al abrir, y es lo que valen Esc y la X de la
     * ventana. {@code textoSeguir} es un botón con borde, bien visible y a un clic, pero Intro nunca lo
     * pulsa: ni siendo el botón por defecto ni con el foco encima (se pulsa con el ratón o con Espacio).
     * Devuelve true solo si se ha elegido {@code textoSeguir}.
     */
    public static boolean preguntarConEspera(String titulo, String mensaje, String textoSeguir, String textoEsperar) {
        ButtonType seguir = new ButtonType(textoSeguir, ButtonBar.ButtonData.OTHER);
        ButtonType esperar = new ButtonType(textoEsperar, ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, mensaje, seguir, esperar);
        alerta.setHeaderText(titulo);
        aplicarEstilo(alerta);

        Button btnSeguir = (Button) alerta.getDialogPane().lookupButton(seguir);
        Button btnEsperar = (Button) alerta.getDialogPane().lookupButton(esperar);
        btnEsperar.getStyleClass().add("boton-primario");
        btnSeguir.setDefaultButton(false);
        btnEsperar.setDefaultButton(true);
        btnEsperar.setCancelButton(true);
        btnSeguir.addEventFilter(KeyEvent.KEY_PRESSED, tecla -> {
            if (tecla.getCode() == KeyCode.ENTER) tecla.consume();
        });
        alerta.setOnShown(e -> btnEsperar.requestFocus());
        Optional<ButtonType> respuesta = alerta.showAndWait();
        return respuesta.isPresent() && respuesta.get() == seguir;
    }

    /**
     * Pregunta con un desplegable (por ejemplo, a qué categoría pasan las compras de la que se borra). El
     * botón de la acción, {@code textoAceptar}, va en rojo (es peligrosa) y no es el de por defecto: Intro,
     * Esc y la X valen «Cancelar». Devuelve la opción elegida, o null si se cancela.
     *
     * @param opciones   lo que se puede elegir (no vacía)
     * @param elegida    la que sale marcada al abrir (null: la primera)
     */
    public static <E> E elegir(String titulo, String pregunta, List<E> opciones, E elegida, String textoAceptar) {
        ButtonType aceptar = new ButtonType(textoAceptar, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setHeaderText(titulo);
        dialogo.getDialogPane().getButtonTypes().addAll(aceptar, cancelar);
        aplicarEstilo(dialogo);

        Label texto = new Label(pregunta);
        texto.getStyleClass().add("dialogo-texto");
        texto.setWrapText(true);
        ComboBox<E> desplegable = new ComboBox<>(
                FXCollections.observableArrayList(opciones));
        desplegable.setValue(elegida != null ? elegida : opciones.get(0));
        desplegable.setMaxWidth(Double.MAX_VALUE);
        desplegable.setAccessibleText(pregunta);
        VBox contenido = new VBox(8, texto, desplegable);
        contenido.setPadding(new Insets(4, 16, 8, 16));
        dialogo.getDialogPane().setContent(contenido);

        Button btnAceptar = (Button) dialogo.getDialogPane().lookupButton(aceptar);
        Button btnCancelar = (Button) dialogo.getDialogPane().lookupButton(cancelar);
        btnAceptar.getStyleClass().add("boton-peligro");
        btnAceptar.setDefaultButton(false);
        btnCancelar.setDefaultButton(true);
        dialogo.setOnShown(e -> btnCancelar.requestFocus());
        Optional<ButtonType> respuesta = dialogo.showAndWait();
        return respuesta.isPresent() && respuesta.get() == aceptar ? desplegable.getValue() : null;
    }

    /**
     * Pide un texto (por ejemplo, el nombre de una categoría). «inicial» es lo que ya aparece
     * escrito y «textoAceptar», el verbo del botón («Crear», «Renombrar»). Devuelve null si cancela.
     */
    public static String pedirTexto(String titulo, String mensaje, String ayuda, String inicial, String textoAceptar) {
        TextInputDialog dialogo = new TextInputDialog(inicial);
        dialogo.setHeaderText(titulo);
        dialogo.setContentText(mensaje);
        dialogo.getEditor().setPromptText(ayuda);
        aplicarEstilo(dialogo);
        Button aceptar = (Button) dialogo.getDialogPane().lookupButton(ButtonType.OK);
        aceptar.setText(textoAceptar);
        aceptar.getStyleClass().add("boton-primario");
        return dialogo.showAndWait().map(String::trim).filter(t -> !t.isEmpty()).orElse(null);
    }

    private static void mostrar(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setHeaderText(titulo);
        alerta.setContentText(mensaje);
        aplicarEstilo(alerta);
        ((Button) alerta.getDialogPane().lookupButton(ButtonType.OK)).getStyleClass().add("boton-primario");
        alerta.showAndWait();
    }

    /**
     * El único sitio donde se prepara un diálogo, para todos los de la app: título, icono de la
     * ventana, ventana dueña, hojas de estilo y letra de la ventana principal (claro u oscuro), botones
     * con el estilo .boton y sin el icono «?», «i» o «!» de JavaFX. El texto va en una etiqueta que
     * baja de línea, con un ancho cómodo ({@value #ANCHO_DIALOGO} px) y el alto que pida: nunca se corta.
     */
    public static void aplicarEstilo(Dialog<?> dialogo) {
        dialogo.setTitle("Timpact");
        Window duena = ventanaDuena();
        DialogPane panel = dialogo.getDialogPane();
        if (duena != null && duena.getScene() != null) {
            dialogo.initOwner(duena);
            panel.getStylesheets().setAll(duena.getScene().getStylesheets());
        }
        if (panel.getScene().getWindow() instanceof Stage ventana) {
            LogoTimpact.ponerIcono(ventana);           // el mismo icono que la ventana principal
        }
        dialogo.setGraphic(null);                            // sin el icono de JavaFX
        panel.getStyleClass().add("dialogo");
        EscalaTexto.aplicar(panel);                    // misma letra que la ventana principal
        // cada botón por su tipo: antes de enseñarse, la barra aún no los tiene como hijos
        panel.getButtonTypes().forEach(tipo -> panel.lookupButton(tipo).getStyleClass().add("boton"));
        // todos juntos a la derecha (la separación entre ellos, en base.css)
        if (panel.lookup(".button-bar") instanceof ButtonBar barra) barra.setButtonOrder(ORDEN_BOTONES);

        double ancho = ANCHO_DIALOGO * EscalaTexto.factor();
        panel.setPrefWidth(ancho);
        panel.setMinHeight(Region.USE_PREF_SIZE);
        String texto = panel.getContentText();
        if (!(dialogo instanceof TextInputDialog) && texto != null && !texto.isBlank()) {
            Label etiqueta = new Label(texto);
            etiqueta.getStyleClass().add("dialogo-texto");
            etiqueta.setWrapText(true);
            panel.setContent(etiqueta);
            panel.applyCss();                          // para conocer la letra y los márgenes de verdad
            ajustarAlto(etiqueta, ancho - panel.snappedLeftInset() - panel.snappedRightInset());
        }
    }

    // Dueña del diálogo: la ventana activa (si hay otro diálogo abierto, el nuevo sale encima de él) o, si
    // ninguna está activa, la primera ventana abierta (la principal). Null si no hay ninguna abierta.
    private static Window ventanaDuena() {
        Window primera = null;
        for (Window ventana : Window.getWindows()) {
            if (!(ventana instanceof Stage) || !ventana.isShowing()) {
                continue;
            }
            if (ventana.isFocused()) {
                return ventana;
            }
            if (primera == null) {
                primera = ventana;
            }
        }
        return primera;
    }

    // Alto que necesita la etiqueta para enseñar su texto entero en ese ancho, medido con su letra
    private static void ajustarAlto(Label etiqueta, double ancho) {
        Insets margen = etiqueta.getPadding();
        Text medida = new Text(etiqueta.getText());
        medida.setFont(etiqueta.getFont());
        medida.setLineSpacing(etiqueta.getLineSpacing());
        medida.setWrappingWidth(ancho - margen.getLeft() - margen.getRight());
        double alto = Math.ceil(medida.getLayoutBounds().getHeight()) + margen.getTop() + margen.getBottom() + 2;
        etiqueta.setPrefWidth(ancho);
        etiqueta.setMinHeight(alto);
        etiqueta.setPrefHeight(alto);
    }
}
