package com.timpact.util;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Avisos de la aplicación que no bloquean: las confirmaciones después de guardar, comprar, descartar o
 * borrar («Compra guardada.», «Descartado: +2 h 53 min recuperadas.»), los hitos y los errores al guardar
 * o leer datos. Las pantallas solo llaman a {@link #exito}, {@link #recuperado}, {@link #hito} o
 * {@link #error}; esta clase construye el aviso y lo deja en la {@link BandejaAvisos} de la pantalla, debajo
 * del título y el subtítulo.
 * <p>
 * No se cierran solos ni se animan: se quedan hasta que la persona pulsa su «×» («Cerrar aviso», o Esc con
 * el foco en ella) o cambia de pantalla. Estilo en base.css ({@code .aviso}): el azul suave de los avisos
 * con su icono (verde si es tiempo recuperado) o el rojo suave de los errores, con su exclamación.
 * <p>
 * El aviso más reciente lleva los id {@code zonaAviso}, {@code avisoTexto}, {@code avisoDetalle} y
 * {@code btnCerrarAvisoAccion}, para encontrarlo en las pruebas.
 *
 * @author Irene Guerrero Recio
 */
public final class Aviso {

    /** Qué es un aviso: uno nuevo sustituye al que ya se veía del mismo tipo. */
    public enum Tipo {
        /** Lo que se acaba de hacer: «Compra guardada.». */
        CONFIRMACION,
        /** Un hito de horas recuperadas, con lo que se acaba de hacer debajo. */
        HITO,
        /** Algo ha fallado, pero se puede seguir usando la app. */
        ERROR
    }

    private static final String ICONO_CHECK = "M3.5 8.2l3 3 6-6.4";
    private static final String ICONO_EXCLAMACION = "M8 3.5v5.5M8 12v.6";
    private static final double LADO_ICONO = 16;          // caja del icono de estado

    private static BandejaAvisos bandeja;

    private Aviso() {
    }

    /** La ventana principal indica la bandeja donde van los avisos (la que mueve a cada pantalla). */
    public static void registrar(BandejaAvisos bandeja) {
        Aviso.bandeja = bandeja;
    }

    /** Confirmación de una línea: «Compra guardada.». */
    public static void exito(String mensaje) {
        mostrar(Tipo.CONFIRMACION, "aviso-exito", ICONO_CHECK, mensaje, null);
    }

    /** Confirmación con una segunda línea debajo (por ejemplo, en qué se convierte ese tiempo). */
    public static void exito(String mensaje, String detalle) {
        mostrar(Tipo.CONFIRMACION, "aviso-exito", ICONO_CHECK, mensaje, detalle);
    }

    /**
     * Confirmación de tiempo recuperado (al descartar): como {@link #exito(String, String)}, con el icono en
     * el verde de lo recuperado. {@code detalle} puede ser null.
     */
    public static void recuperado(String mensaje, String detalle) {
        mostrar(Tipo.CONFIRMACION, "aviso-exito aviso-recuperado", ICONO_CHECK, mensaje, detalle);
    }

    /**
     * Un hito de horas recuperadas: el hito como título y, debajo, lo que se acaba de hacer.
     *
     * @param hito       el texto del hito (Hitos)
     * @param hecho      la confirmación de lo que se acaba de hacer
     * @param recuperado true si lo que se acaba de hacer es descartar (icono verde)
     */
    public static void hito(String hito, String hecho, boolean recuperado) {
        mostrar(Tipo.HITO, recuperado ? "aviso-exito aviso-recuperado" : "aviso-exito", ICONO_CHECK, hito, hecho);
    }

    /**
     * Error en rojo con una exclamación: el título en seminegrita y la explicación debajo.
     *
     * @return false si aún no hay bandeja (por ejemplo, antes de abrir la ventana):
     *         entonces quien llama debe avisar de otra forma
     */
    public static boolean error(String titulo, String mensaje) {
        if (bandeja == null) return false;
        mostrar(Tipo.ERROR, "aviso-error", ICONO_EXCLAMACION, titulo, mensaje);
        return true;
    }

    /**
     * Los banners de la pantalla que se está cargando (en su initialize): pasan de su sitio en el FXML a la
     * bandeja, debajo de los avisos de acción. Se ven o no según su visibilidad y se quitan al salir.
     */
    public static void bannersDePagina(Node... banners) {
        if (bandeja != null) bandeja.ponerDePagina(banners);
    }

    private static void mostrar(Tipo tipo, String clases, String trazo, String titulo, String explicacion) {
        if (bandeja == null) return;
        bandeja.avisos().forEach(Aviso::quitarIds);
        bandeja.mostrar(tipo, crear(clases, trazo, titulo, explicacion));
    }

    // Icono de estado, el título en seminegrita (y la explicación debajo, si la hay) y la «×» para cerrarlo
    private static HBox crear(String clases, String trazo, String titulo, String explicacion) {
        StackPane caja = new StackPane(Iconos.enCaja(trazo, LADO_ICONO, "icono"));
        caja.getStyleClass().add("aviso-icono");
        caja.setMinWidth(Region.USE_PREF_SIZE);

        Label texto = new Label(titulo);
        texto.getStyleClass().add("aviso-texto");
        texto.setId("avisoTexto");
        Label detalle = new Label(explicacion == null ? "" : explicacion);
        detalle.getStyleClass().add("aviso-detalle");
        detalle.setId("avisoDetalle");
        for (Label etiqueta : new Label[] {texto, detalle}) {
            etiqueta.setWrapText(true);
            etiqueta.setMinHeight(Region.USE_PREF_SIZE);
        }
        Pantalla.mostrar(detalle, explicacion != null);
        VBox textos = new VBox(texto, detalle);
        textos.getStyleClass().add("aviso-textos");
        textos.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(textos, Priority.ALWAYS);

        Button cerrar = new Button();
        cerrar.setGraphic(Iconos.aspa());
        cerrar.getStyleClass().add("boton-fila-eliminar");
        cerrar.setMinWidth(Region.USE_PREF_SIZE);
        cerrar.setTooltip(new Tooltip("Cerrar aviso"));
        cerrar.setAccessibleText("Cerrar aviso");
        cerrar.setId("btnCerrarAvisoAccion");

        HBox aviso = new HBox(caja, textos, cerrar);
        aviso.getStyleClass().add("aviso");
        aviso.getStyleClass().addAll(clases.split(" "));
        aviso.setId("zonaAviso");
        cerrar.setOnAction(e -> quitar(aviso));
        // Esc con el foco en el aviso (en su «×»): también lo cierra
        aviso.addEventHandler(KeyEvent.KEY_PRESSED, tecla -> {
            if (tecla.getCode() == KeyCode.ESCAPE) {
                quitar(aviso);
                tecla.consume();
            }
        });
        return aviso;
    }

    // Al cerrarlo, el que queda arriba pasa a ser «el último» (con los id)
    private static void quitar(HBox aviso) {
        bandeja.quitar(aviso);
        if (!bandeja.avisos().isEmpty()) ponerIds(bandeja.avisos().get(0));
    }

    private static void quitarIds(Node aviso) {
        aviso.setId(null);
        aviso.lookupAll(".label").forEach(n -> n.setId(null));
        aviso.lookupAll(".button").forEach(n -> n.setId(null));
    }

    private static void ponerIds(Node aviso) {
        aviso.setId("zonaAviso");
        aviso.lookup(".aviso-texto").setId("avisoTexto");
        aviso.lookup(".aviso-detalle").setId("avisoDetalle");
        aviso.lookup(".button").setId("btnCerrarAvisoAccion");
    }
}
