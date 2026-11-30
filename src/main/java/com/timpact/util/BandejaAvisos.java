package com.timpact.util;

import java.util.ArrayList;
import java.util.List;
import javafx.collections.ObservableList;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

/**
 * La bandeja de avisos: el único sitio de la app donde salen los avisos. Va en cada pantalla justo debajo
 * del título y el subtítulo (la {@code .cabecera}) y encima del primer contenido, y forma parte de la página:
 * al aparecer un aviso, empuja el contenido hacia abajo.
 * <p>
 * Tiene dos partes, una encima de otra:
 * <ul>
 *   <li><b>Avisos de acción</b> (arriba): confirmaciones, hitos y errores que no bloquean (los crea
 *       {@link Aviso}). El más reciente va arriba, uno nuevo del mismo {@link Aviso.Tipo} sustituye al
 *       anterior y se ven como mucho {@value #MAXIMO}. No se cierran solos: se quedan hasta que la
 *       persona los cierra con la «×» o cambia de pantalla.</li>
 *   <li><b>Banners</b> (debajo): los avisos propios de la página, como «Vuelven a llamar a tu puerta 3
 *       deseos.» o el de valorar de Compras. Cada pantalla decide cuándo se ven (con su visibilidad) y no
 *       cuentan para el máximo de {@value #MAXIMO}.</li>
 * </ul>
 * Hay una sola bandeja en la ventana: MainController la crea, la mueve a cada pantalla al cargarla
 * ({@link #colocarEn}) y la vacía al salir ({@link #vaciarPagina}). Si la pantalla está desplazada y la
 * bandeja ha quedado fuera de la vista, al salir un aviso la pantalla sube del todo, sin animación, para
 * que se vea. Sin nada visible, la bandeja no ocupa sitio.
 *
 * @author Irene Guerrero Recio
 */
public final class BandejaAvisos extends VBox {

    /** Avisos de acción que se ven a la vez, como mucho. */
    public static final int MAXIMO = 3;
    /** Clase CSS de la cabecera de cada pantalla (título y subtítulo): la bandeja va justo después. */
    public static final String CLASE_CABECERA = "cabecera";

    private final VBox acciones = new VBox();
    private final VBox banners = new VBox();
    private final List<Node> fijos = new ArrayList<>();     // banners de la ventana (no de una pantalla)

    /** Una bandeja vacía, todavía sin colocar en ninguna pantalla. */
    public BandejaAvisos() {
        getStyleClass().add("bandeja-avisos");
        acciones.getStyleClass().add("bandeja-acciones");
        banners.getStyleClass().add("bandeja-banners");
        setId("bandejaAvisos");
        getChildren().addAll(acciones, banners);
        actualizar();
    }

    /**
     * Pone la bandeja en una pantalla recién cargada: justo después de su cabecera (o arriba del todo si
     * no tiene). Sale de la pantalla en la que estuviera antes.
     */
    public void colocarEn(Parent pantalla) {
        if (getParent() instanceof Pane anterior) anterior.getChildren().remove(this);
        if (!(pantalla instanceof Pane pagina)) return;
        ObservableList<Node> hijos = pagina.getChildren();
        int sitio = 0;
        for (int i = 0; i < hijos.size(); i++) {
            if (hijos.get(i).getStyleClass().contains(CLASE_CABECERA)) {
                sitio = i + 1;
                break;
            }
        }
        hijos.add(sitio, this);
    }

    /**
     * Un aviso de acción nuevo, arriba del todo. Quita el anterior del mismo tipo y, si pasan de
     * {@value #MAXIMO}, el más antiguo. Si la bandeja no está a la vista, la pantalla sube.
     *
     * @param tipo  qué es (confirmación, hito o error): uno nuevo sustituye al del mismo tipo
     * @param aviso el aviso ya construido (Aviso)
     */
    public void mostrar(Aviso.Tipo tipo, Node aviso) {
        acciones.getChildren().removeIf(n -> n.getProperties().get(Aviso.Tipo.class) == tipo);
        aviso.getProperties().put(Aviso.Tipo.class, tipo);
        acciones.getChildren().add(0, aviso);
        while (acciones.getChildren().size() > MAXIMO) {
            acciones.getChildren().remove(MAXIMO);
        }
        actualizar();
        subirSiNoSeVe();
    }

    /** Quita un aviso de acción (al pulsar su «×»). */
    public void quitar(Node aviso) {
        acciones.getChildren().remove(aviso);
        actualizar();
    }

    /** Los avisos de acción que se ven ahora, el más reciente primero. */
    public List<Node> avisos() {
        return List.copyOf(acciones.getChildren());
    }

    /**
     * Un banner de la ventana, que no es de ninguna pantalla (el de los deseos listos): se queda en la
     * bandeja al cambiar de pantalla. Se ve o no según su propia visibilidad.
     */
    public void ponerFijo(Node banner) {
        fijos.add(banner);
        ponerBanner(banner);
    }

    /**
     * Banners de la pantalla que se está cargando (por ejemplo, los de valorar de Compras). Se ven o no
     * según su propia visibilidad y se quitan al salir de la pantalla.
     */
    public void ponerDePagina(Node... nuevos) {
        for (Node banner : nuevos) ponerBanner(banner);
    }

    /** Al salir de una pantalla: fuera sus avisos de acción y sus banners; los fijos se quedan. */
    public void vaciarPagina() {
        acciones.getChildren().clear();
        banners.getChildren().retainAll(fijos);
        actualizar();
    }

    // Lo saca de donde estuviera en su FXML (si estaba) y sigue su visibilidad: si se enseña o se oculta,
    // la bandeja se vuelve a medir, y si aparece con la pantalla desplazada, la pantalla sube
    private void ponerBanner(Node banner) {
        if (banner.getParent() instanceof Pane origen) origen.getChildren().remove(banner);
        banner.visibleProperty().addListener((obs, antes, ahora) -> {
            actualizar();
            if (ahora) subirSiNoSeVe();
        });
        banners.getChildren().add(banner);
        actualizar();
    }

    // Sin nada que enseñar, ni la bandeja ni sus partes ocupan sitio (tampoco el espacio entre ellas)
    private void actualizar() {
        boolean hayAcciones = !acciones.getChildren().isEmpty();
        boolean hayBanners = banners.getChildren().stream().anyMatch(Node::isVisible);
        Pantalla.mostrar(acciones, hayAcciones);
        Pantalla.mostrar(banners, hayBanners);
        Pantalla.mostrar(this, hayAcciones || hayBanners);
    }

    // Si la pantalla está desplazada y el principio de la bandeja queda por encima de lo que se ve, sube
    // del todo, al momento. La bandeja puede estar recién enseñada (sin su sitio aún), así que se mira el
    // final de lo que tiene encima, la cabecera, que no se mueve
    private void subirSiNoSeVe() {
        ScrollPane desplazamiento = desplazamientoDe(this);
        if (desplazamiento == null || desplazamiento.getVvalue() <= 0 || getParent() == null) return;
        Bounds vista = desplazamiento.localToScene(desplazamiento.getLayoutBounds());
        int sitio = getParent().getChildrenUnmodifiable().indexOf(this);
        double principio;
        if (sitio > 0) {
            Node encima = getParent().getChildrenUnmodifiable().get(sitio - 1);
            principio = encima.localToScene(encima.getBoundsInLocal()).getMaxY();
        } else {
            principio = getParent().localToScene(getParent().getBoundsInLocal()).getMinY();
        }
        if (principio < vista.getMinY()) desplazamiento.setVvalue(0);
    }

    private static ScrollPane desplazamientoDe(Node nodo) {
        for (Node padre = nodo.getParent(); padre != null; padre = padre.getParent()) {
            if (padre instanceof ScrollPane desplazamiento) return desplazamiento;
        }
        return null;
    }
}
