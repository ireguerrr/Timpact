package com.timpact.ui;

import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import com.timpact.util.Aviso;
import com.timpact.util.BandejaAvisos;
import com.timpact.util.Pantalla;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.stage.Window;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// La bandeja de avisos (util.BandejaAvisos): en cada pantalla, justo debajo del título y el subtítulo y
// antes del primer contenido. Los avisos se quedan hasta cerrarlos o cambiar de pantalla, uno nuevo del
// mismo tipo sustituye al anterior, hay 3 como mucho, y con la pantalla desplazada se ven igualmente.
// A 911 × 485 (1366 × 768 al 150 %) y a 1920 × 1080.
class BandejaAvisosIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        PerfilLaboral perfil = crearPerfil();
        crear(perfil, "Teclado mecánico", 119, "Tecnología", EstadoCompra.DESEADA);
        // la taza es barata: sus 1 h 23 min no llegan a ningún hito
        crear(perfil, "Taza de café", 12, "Hogar", EstadoCompra.DESEADA);
        crear(perfil, "Libro de cocina", 24, "Ocio", EstadoCompra.COMPRADA);
    }

    @Test
    void alArrancarNoHayAvisoNiOcupaSitio() {
        Node bandeja = lookup("#bandejaAvisos").query();
        assertFalse(bandeja.isVisible());
        assertFalse(bandeja.isManaged(), "Vacía, no deja hueco");
    }

    // Después de calcular, la pantalla baja hasta «Lo pienso»: el aviso sale arriba y la pantalla sube
    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"911, 485", "1920, 1080"})
    void enLaCalculadoraSaleDebajoDelSubtituloYSeVe(int ancho, int alto) {
        ventana(ancho, alto);
        escribirEn("txtProducto", "Auriculares");
        escribirEn("txtPrecio", "89,99");
        clickOn("Calcular");
        desplazarHasta("btnDesear");
        clickOn("#btnDesear");
        comprobarEnLaBandeja();
        assertEquals("Añadido a tu lista de deseos, con 72 horas de pausa.", texto("avisoTexto"));
    }

    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"911, 485", "1920, 1080"})
    void enDeseosSaleDebajoDelSubtituloYSeVe(int ancho, int alto) {
        ventana(ancho, alto);
        irA("btnDeseos");
        clickOn("Taza de café");
        desplazarHasta("btnDescartar");
        clickOn("#btnDescartar");
        comprobarEnLaBandeja();
        assertTrue(texto("avisoTexto").startsWith("Deseo descartado"));
    }

    @ParameterizedTest(name = "{0} x {1}")
    @CsvSource({"911, 485", "1920, 1080"})
    void enComprasSaleDebajoDelSubtituloYSeVe(int ancho, int alto) {
        ventana(ancho, alto);
        irA("btnCompras");
        interact(() -> tabla().getSelectionModel().select(0));
        desplazarHasta("btnGuardar");
        clickOn("#btnGuardar");
        comprobarEnLaBandeja();
        assertEquals("Cambios guardados.", texto("avisoTexto"));
    }

    // No se cierra solo: a los 10 s sigue ahí. La «×» (con su nombre y su ayuda) lo cierra, también Esc con
    // el foco en el aviso, y al cambiar de pantalla se descarta
    @Test
    void seQuedaHastaCerrarloOCambiarDePantalla() {
        interact(() -> Aviso.exito("Compra guardada."));
        // Espera real de 10 s a propósito: es lo que se prueba, que el aviso no se cierra solo con el tiempo
        WaitForAsyncUtils.sleep(10, TimeUnit.SECONDS);
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(visible("zonaAviso"), "A los 10 s sigue ahí");

        Button equis = lookup("#btnCerrarAvisoAccion").queryAs(Button.class);
        assertEquals("Cerrar aviso", equis.getAccessibleText());
        assertEquals("Cerrar aviso", equis.getTooltip().getText());
        clickOn(equis);
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(avisos().isEmpty(), "Con la «×» se cierra");

        interact(() -> Aviso.exito("Otra vez."));
        interact(() -> lookup("#btnCerrarAvisoAccion").query().requestFocus());
        type(KeyCode.ESCAPE);
        assertTrue(avisos().isEmpty(), "Con Esc también");

        interact(() -> Aviso.exito("Y otra."));
        irA("btnCompras");
        assertTrue(avisos().isEmpty(), "Al cambiar de pantalla se descarta");
        assertFalse(lookup("#bandejaAvisos").query().isVisible());
    }

    // Uno nuevo del mismo tipo sustituye al anterior; de tipos distintos se apilan, el más reciente arriba
    @Test
    void unoDelMismoTipoSustituyeAlAnteriorYHayTresComoMucho() {
        interact(() -> {
            Aviso.exito("Compra guardada.");
            Aviso.error("No se ha podido guardar", "Vuelve a intentarlo.");
            Aviso.hito("Ya llevas 10 horas recuperadas.", "Descartado: +1 h recuperadas.", true);
            Aviso.exito("Cambios guardados.");
        });
        assertEquals(List.of("Cambios guardados.", "Ya llevas 10 horas recuperadas.", "No se ha podido guardar"),
                titulos(), "La confirmación nueva sustituye a la anterior y va arriba");
        assertEquals(BandejaAvisos.MAXIMO, avisos().size());
        assertEquals("Cambios guardados.", texto("avisoTexto"));

        clickOn("#btnCerrarAvisoAccion");                       // se cierra solo el de arriba
        assertEquals(2, avisos().size());
        assertEquals("Ya llevas 10 horas recuperadas.", texto("avisoTexto"));
    }

    @Test
    void elErrorSaleEnRojoConSuExplicacionYElExitoEnAzul() {
        interact(() -> Aviso.error("No se ha podido guardar", "Vuelve a intentarlo."));
        Node zona = lookup("#zonaAviso").query();
        assertTrue(zona.getStyleClass().contains("aviso-error"));
        assertFalse(zona.getStyleClass().contains("aviso-exito"));
        assertTrue(visible("avisoDetalle"), "El error lleva su explicación debajo");

        interact(() -> Aviso.exito("Guardado."));
        assertTrue(lookup("#zonaAviso").query().getStyleClass().contains("aviso-exito"));
        assertFalse(visible("avisoDetalle"));
    }

    // El aviso de deseos listos va en la bandeja, debajo de los avisos de acción, y no cuenta para el máximo
    @Test
    void elBannerDeDeseosListosVaEnLaBandejaYNoCuentaParaElMaximo() {
        Node deseos = lookup("#avisoDeseos").query();
        interact(() -> Pantalla.mostrar(deseos, true));
        WaitForAsyncUtils.waitForFxEvents();
        Node bandeja = lookup("#bandejaAvisos").query();
        assertTrue(esDe(deseos, bandeja), "En la bandeja, no encima del título");
        assertTrue(limites(deseos).getMinY() >= limites(cabecera()).getMaxY(), "Debajo del subtítulo");

        interact(() -> {
            Aviso.exito("Uno.");
            Aviso.error("Dos.", "b");
            Aviso.hito("Tres.", "c", false);
        });
        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(BandejaAvisos.MAXIMO, avisos().size());
        assertTrue(visible("avisoDeseos"), "El banner sigue ahí");
        assertTrue(limites(deseos).getMinY() >= limites(avisos().get(BandejaAvisos.MAXIMO - 1)).getMaxY(),
                "Debajo de los avisos de acción");
    }

    // El aviso más reciente: debajo de la cabecera (título y subtítulo), antes del primer contenido de la
    // pantalla y a la vista, aunque la pantalla estuviera desplazada
    private void comprobarEnLaBandeja() {
        WaitForAsyncUtils.waitForFxEvents();
        Node zona = lookup("#zonaAviso").query();
        Node bandeja = lookup("#bandejaAvisos").query();
        assertTrue(esDe(zona, bandeja), "Va en la bandeja");

        Parent pantalla = bandeja.getParent();
        int sitio = pantalla.getChildrenUnmodifiable().indexOf(bandeja);
        Node encima = pantalla.getChildrenUnmodifiable().get(sitio - 1);
        assertTrue(encima.getStyleClass().contains(BandejaAvisos.CLASE_CABECERA), "Justo después de la cabecera");
        Node primero = pantalla.getChildrenUnmodifiable().stream().skip(sitio + 1L)
                .filter(Node::isManaged).findFirst().orElseThrow();

        Bounds aviso = limites(zona);
        assertTrue(aviso.getMinY() >= limites(encima).getMaxY() - 0.5, "Debajo del subtítulo");
        assertTrue(aviso.getMaxY() <= limites(primero).getMinY() + 0.5, "Antes del primer contenido");

        ScrollPane desplazamiento = lookup("#desplazamiento").queryAs(ScrollPane.class);
        Bounds vista = limites(desplazamiento);
        assertTrue(aviso.getMinY() >= vista.getMinY() - 0.5 && aviso.getMaxY() <= vista.getMaxY() + 0.5,
                "A la vista: aviso " + aviso + ", vista " + vista);
    }

    private Node cabecera() {
        return lookup(".cabecera").query();
    }

    private List<Node> avisos() {
        return lookup(".aviso").queryAll().stream().filter(Node::isVisible).toList();
    }

    private List<String> titulos() {
        return avisos().stream().map(n -> ((Label) n.lookup(".aviso-texto")).getText()).toList();
    }

    private static boolean esDe(Node nodo, Node contenedor) {
        for (Node n = nodo; n != null; n = n.getParent()) {
            if (n == contenedor) return true;
        }
        return false;
    }

    private void ventana(int ancho, int alto) {
        Window ventana = lookup("#contenido").query().getScene().getWindow();
        interact(() -> {
            ventana.setX(0);
            ventana.setY(0);
            ventana.setWidth(ancho);
            ventana.setHeight(alto);
        });
        WaitForAsyncUtils.waitForFxEvents();
    }

    private static Bounds limites(Node n) {
        return n.localToScene(n.getBoundsInLocal());
    }
}
