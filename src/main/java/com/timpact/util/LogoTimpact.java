package com.timpact.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.Image;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;
import javafx.stage.Stage;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * Logo de Timpact dibujado a partir de un único SVG (img/timpact-logo.svg).
 * Cada {@code <path>} del SVG se convierte en un {@link SVGPath} de JavaFX con su clase CSS,
 * y el conjunto se escala al tamaño del componente: es vectorial, así que se ve nítido con
 * cualquier tamaño y con cualquier escalado de Windows (125 %, 150 %...).
 * Se puede usar en FXML: {@code <LogoTimpact styleClass="..."/>}; mide lo que le diga el CSS.
 * Los iconos de la ventana (img/icono-N.png, {@link #ponerIcono}) y Timpact.ico salen del mismo SVG:
 * los dibuja GeneradorIcono con {@link #imagen(int)}.
 *
 * @author Irene Guerrero Recio
 */
public final class LogoTimpact extends Region {

    /** Lado del cuadro del SVG (viewBox 0 0 256 256). */
    public static final double LADO_SVG = 256;
    private static final String RUTA_SVG = "/com/timpact/img/timpact-logo.svg";
    private static final String RUTA_SVG_SIMPLE = "/com/timpact/img/timpact-logo-simple.svg";
    /** Hasta este lado (en px) el icono usa la variante simple, con el anillo y la T más gruesos. */
    public static final int LADO_MAXIMO_SIMPLE = 24;
    /** Tamaños de los PNG de la ventana (JavaFX y Windows eligen el que necesitan). */
    public static final int[] TAMANOS_ICONO = {16, 24, 32, 48, 64, 128, 256};
    /** Tamaños que van dentro de Timpact.ico: los habituales de Windows (sin 128). */
    public static final int[] TAMANOS_ICO = {16, 24, 32, 48, 64, 256};
    private static final double TAMANO_POR_DEFECTO = 42;
    // [clase, d] de cada <path> de cada SVG; cada archivo se lee una sola vez
    private static final Map<String, List<String[]>> TRAZOS = new HashMap<>();
    private static List<Image> iconos;             // los PNG de los iconos de la ventana; se leen una sola vez

    private final Group dibujo = new Group();
    private final Scale escala = new Scale(1, 1, 0, 0);

    /** Crea el logo completo (el del menú lateral). */
    public LogoTimpact() {
        this(false);
    }

    /** Crea el logo normal o el simple, con el anillo y la T más gruesos (iconos de 16 y 24 px). */
    public LogoTimpact(boolean simple) {
        for (String[] trazo : trazos(simple)) {
            SVGPath pieza = new SVGPath();
            pieza.getStyleClass().add(trazo[0]);
            pieza.setContent(trazo[1]);
            dibujo.getChildren().add(pieza);
        }
        dibujo.getTransforms().add(escala);
        dibujo.setManaged(false);                  // lo coloca layoutChildren, no el Region
        getChildren().add(dibujo);
        getStyleClass().add("logo");
        if (simple) getStyleClass().add("logo-simple");   // base.css le da el trazo más grueso
    }

    // El SVG mide 256: se escala para ocupar el lado menor del componente y se centra
    @Override
    protected void layoutChildren() {
        double lado = Math.min(getWidth() - snappedLeftInset() - snappedRightInset(),
                               getHeight() - snappedTopInset() - snappedBottomInset());
        double factor = Math.max(0, lado) / LADO_SVG;
        escala.setX(factor);
        escala.setY(factor);
        // setLayoutX/Y y no relocate: relocate restaría dónde empieza el dibujo sin escalar, y el anillo
        // no empieza en 0 (el lienzo del SVG tiene margen), así que el logo se saldría por arriba a la izquierda
        dibujo.setLayoutX(snappedLeftInset() + (getWidth() - snappedLeftInset() - snappedRightInset() - lado) / 2);
        dibujo.setLayoutY(snappedTopInset() + (getHeight() - snappedTopInset() - snappedBottomInset() - lado) / 2);
    }

    @Override protected double computePrefWidth(double alto)  { return TAMANO_POR_DEFECTO; }
    @Override protected double computePrefHeight(double ancho) { return TAMANO_POR_DEFECTO; }

    /** Nombre del PNG del icono de ese tamaño, dentro de img/: «icono-32.png». */
    public static String archivoIcono(int lado) {
        return "icono-" + lado + ".png";
    }

    /**
     * Pone el logo de Timpact como icono de la ventana (barra de título, barra de tareas y Alt+Tab)
     * en todos sus tamaños: Windows elige el que necesita. Es el único sitio que asigna iconos: lo
     * usan la ventana principal (App) y todos los diálogos (Alertas.aplicarEstilo).
     */
    public static void ponerIcono(Stage ventana) {
        ventana.getIcons().setAll(iconos());
    }

    private static synchronized List<Image> iconos() {
        if (iconos == null) {
            List<Image> leidos = new ArrayList<>();
            for (int lado : TAMANOS_ICONO) {
                String ruta = "/com/timpact/img/" + archivoIcono(lado);
                try (InputStream png = LogoTimpact.class.getResourceAsStream(ruta)) {
                    if (png == null) {
                        throw new IllegalStateException("No se encuentra el icono " + ruta + " dentro de la aplicación. "
                                + "Se genera con: mvnw compile javafx:run@generar-icono");
                    }
                    leidos.add(new Image(png));
                } catch (IOException e) {
                    throw new UncheckedIOException("No se ha podido leer el icono " + ruta, e);
                }
            }
            iconos = List.copyOf(leidos);
        }
        return iconos;
    }

    /**
     * Imagen del logo de lado x lado píxeles con fondo transparente, para los iconos de la
     * ventana y del .ico. Se dibuja con los mismos colores de base.css. Llamar en el hilo de JavaFX.
     */
    public static Image imagen(int lado) {
        LogoTimpact logo = new LogoTimpact(lado <= LADO_MAXIMO_SIMPLE);
        logo.setMinSize(lado, lado);
        logo.setPrefSize(lado, lado);
        logo.setMaxSize(lado, lado);
        StackPane raiz = new StackPane(logo);
        raiz.setStyle("-fx-background-color: transparent;");
        Scene escena = new Scene(raiz, lado, lado, Color.TRANSPARENT);
        escena.getStylesheets().add(LogoTimpact.class.getResource("/com/timpact/css/base.css").toExternalForm());
        raiz.applyCss();
        raiz.layout();
        SnapshotParameters parametros = new SnapshotParameters();
        parametros.setFill(Color.TRANSPARENT);
        return logo.snapshot(parametros, null);
    }

    /**
     * Lee del SVG la clase y el trazado («d») de cada {@code <path>}.
     * Es público para las pruebas: así se comprueba que el SVG tiene todas las piezas del logo.
     */
    public static List<String[]> trazos() {
        return trazos(false);
    }

    /** Los trazos de la variante normal o de la simple (más gruesa). */
    public static synchronized List<String[]> trazos(boolean simple) {
        String ruta = simple ? RUTA_SVG_SIMPLE : RUTA_SVG;
        List<String[]> leidos = TRAZOS.get(ruta);
        if (leidos == null) {
            try (InputStream in = LogoTimpact.class.getResourceAsStream(ruta)) {
                if (in == null) throw new IOException("No se encuentra " + ruta);
                DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
                fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);  // XML seguro
                NodeList paths = fabrica.newDocumentBuilder().parse(in).getElementsByTagName("path");
                List<String[]> lista = new ArrayList<>();
                for (int i = 0; i < paths.getLength(); i++) {
                    Element elemento = (Element) paths.item(i);
                    lista.add(new String[]{elemento.getAttribute("class"), elemento.getAttribute("d")});
                }
                leidos = List.copyOf(lista);
                TRAZOS.put(ruta, leidos);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            } catch (ParserConfigurationException | SAXException e) {
                throw new IllegalStateException("El logo SVG está mal escrito: " + ruta, e);
            }
        }
        return leidos;
    }
}
