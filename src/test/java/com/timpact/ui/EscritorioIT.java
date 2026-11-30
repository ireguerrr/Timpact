package com.timpact.ui;

import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import com.timpact.util.EstadoVentana;
import com.timpact.util.Tema;
import java.util.prefs.Preferences;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Arc;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Detalles de app de escritorio: atajos de teclado, aviso de cambios sin guardar, Esc en los
// diálogos, formularios que conservan lo escrito tras un error, el gráfico que lleva a Compras
// filtrada y la ventana que recuerda su tamaño.
class EscritorioIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        PerfilLaboral perfil = crearPerfil();
        crear(perfil, "Auriculares", 89.99, "Tecnología", EstadoCompra.COMPRADA);
        crear(perfil, "Compra semanal", 64.75, "Alimentación", EstadoCompra.COMPRADA);
        crear(perfil, "Entradas de cine", 19.90, "Ocio", EstadoCompra.COMPRADA);
    }

    private boolean hayDialogo() {
        return lookup(".dialog-pane").tryQuery().isPresent();
    }

    private void pulsarEnDialogo(String texto) {
        DialogPane dialogo = lookup(".dialog-pane").queryAs(DialogPane.class);
        clickOn(from(dialogo).lookup((Button b) -> texto.equals(b.getText())).queryAs(Button.class));
        WaitForAsyncUtils.waitForFxEvents();
    }

    @Test
    void ctrlNAbreComprasConElFormularioDeCompraNueva() {
        press(KeyCode.CONTROL, KeyCode.N).release(KeyCode.N, KeyCode.CONTROL);
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(lookup("#btnCompras").query().getStyleClass().contains("activo"));
        assertEquals("Nueva compra", texto("lblTituloDetalle"));
        assertTrue(lookup("#txtNombre").query().isFocused(), "El cursor, en el nombre");
    }

    @Test
    void ctrlFLlevaAlBuscadorDeCompras() {
        press(KeyCode.CONTROL, KeyCode.F).release(KeyCode.F, KeyCode.CONTROL);
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(lookup("#txtBuscar").query().isFocused());
    }

    @Test
    void enterEnElFormularioGuardaLaCompra() throws Exception {
        irA("btnCompras");
        clickOn("#btnAnadir");
        escribirEn("txtNombre", "Libro");
        escribirEn("txtPrecio", "12");
        type(KeyCode.ENTER);
        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(1, compraDAO.buscar("Libro", 0, EstadoCompra.COMPRADA).size());
    }

    @Test
    void alCambiarDeFilaConCambiosPreguntaYSePuedeSeguirEditando() {
        irA("btnCompras");
        String editada = tabla().getSelectionModel().getSelectedItem().getNombre();   // la primera fila
        escribirEn("txtNombre", "Nombre cambiado");
        String otra = tabla().getItems().get(1).getNombre();

        clickOn(otra);
        assertTrue(hayDialogo(), "Debería preguntar si se descartan los cambios");
        pulsarEnDialogo("Seguir editando");
        assertEquals(editada, tabla().getSelectionModel().getSelectedItem().getNombre(), "Vuelve a la fila de antes");
        assertEquals("Nombre cambiado", lookup("#txtNombre").queryAs(TextField.class).getText(), "Lo escrito sigue ahí");

        clickOn(otra);
        pulsarEnDialogo("Descartar cambios");
        assertEquals(otra, tabla().getSelectionModel().getSelectedItem().getNombre());
    }

    @Test
    void alCambiarDePantallaConCambiosPregunta() {
        irA("btnCompras");
        escribirEn("txtPrecio", "1");
        irA("btnDeseos");
        assertTrue(hayDialogo());
        pulsarEnDialogo("Seguir editando");
        assertTrue(lookup("#btnCompras").query().getStyleClass().contains("activo"), "Se queda en Compras");

        irA("btnDeseos");
        pulsarEnDialogo("Descartar cambios");
        assertTrue(lookup("#btnDeseos").query().getStyleClass().contains("activo"));
    }

    @Test
    void sinCambiosNoPreguntaNada() {
        irA("btnCompras");
        clickOn(tabla().getItems().get(1).getNombre());
        irA("btnDeseos");
        assertFalse(hayDialogo());
    }

    @Test
    void escCierraLosDialogosSinHacerNada() throws Exception {
        irA("btnCompras");
        desplazarHasta("btnEliminar");
        clickOn("#btnEliminar");
        assertTrue(hayDialogo());
        type(KeyCode.ESCAPE);
        WaitForAsyncUtils.waitForFxEvents();
        assertFalse(hayDialogo());
        assertEquals(3, compraDAO.buscar("", 0, EstadoCompra.COMPRADA).size(), "No se ha borrado nada");
    }

    @Test
    void laCalculadoraConservaLoEscritoSiHayUnError() {
        escribirEn("txtProducto", "Chicle");
        escribirEn("txtPrecio", "abc");
        clickOn("Calcular");
        assertTrue(visible("lblErrorPrecio"));
        assertEquals("Chicle", lookup("#txtProducto").queryAs(TextField.class).getText());
        assertEquals("abc", lookup("#txtPrecio").queryAs(TextField.class).getText());
    }

    @Test
    void elFormularioDeComprasConservaLoEscritoSiHayUnError() {
        irA("btnCompras");
        clickOn("#btnAnadir");
        escribirEn("txtNombre", "Libro");
        escribirEn("txtPrecio", "-3");
        desplazarHasta("btnGuardar");
        clickOn("#btnGuardar");
        assertTrue(visible("lblError"));
        assertEquals("Libro", lookup("#txtNombre").queryAs(TextField.class).getText());
        assertEquals("-3", lookup("#txtPrecio").queryAs(TextField.class).getText());
    }

    @Test
    void elPerfilConservaLoEscritoSiHayUnError() {
        irA("btnPerfil");
        escribirEn("txtHorasSemana", "200");
        clickOn("Guardar perfil");
        assertTrue(visible("lblErrorHorasSemana"));
        assertEquals("200", lookup("#txtHorasSemana").queryAs(TextField.class).getText());
    }

    @Test
    void pulsarUnaCategoriaDelGraficoAbreComprasFiltrada() {
        irA("btnEstadisticas");
        desplazarHasta("zonaDonut");
        Node ocio = lookup(".leyenda .label").match(n -> "Ocio".equals(((javafx.scene.control.Label) n).getText())).query();
        clickOn(ocio);
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(lookup("#btnCompras").query().getStyleClass().contains("activo"));
        assertEquals(1, tabla().getItems().size());
        assertEquals("Entradas de cine", tabla().getItems().get(0).getNombre());
        ToggleButton chip = lookup(".chip").match(n -> ((ToggleButton) n).isSelected()).queryAs(ToggleButton.class);
        assertEquals("Ocio", chip.getText(), "El filtro marcado es el de la categoría");
        assertTrue(lookup(".categoria-pulsable").queryAll().stream().noneMatch(n -> n instanceof Arc a && a.getOnMouseClicked() == null));
    }

    @Test
    void laVentanaRecuerdaSuTamanoYSuPosicion() throws Exception {
        interact(() -> {
            Stage s = new Stage();
            s.setScene(new Scene(new Pane()));
            s.setMinWidth(400);
            s.setMinHeight(300);
            EstadoVentana.restaurar(s, 800, 600);
            s.show();
            s.setX(120);
            s.setY(90);
            s.setWidth(1111);
            s.setHeight(666);
            s.hide();                       // al cerrarla se guarda
        });
        Preferences prefs = Preferences.userRoot().node(System.getProperty(Tema.PROPIEDAD_PREFERENCIAS));
        assertEquals(1111, prefs.getDouble("ventanaAncho", 0), 0.5);
        assertEquals(666, prefs.getDouble("ventanaAlto", 0), 0.5);

        double[] medidas = new double[4];
        interact(() -> {
            Stage otra = new Stage();
            otra.setScene(new Scene(new Pane()));
            EstadoVentana.restaurar(otra, 800, 600);
            medidas[0] = otra.getX(); medidas[1] = otra.getY();
            medidas[2] = otra.getWidth(); medidas[3] = otra.getHeight();
        });
        assertEquals(120, medidas[0], 0.5);
        assertEquals(90, medidas[1], 0.5);
        assertEquals(1111, medidas[2], 0.5);
        assertEquals(666, medidas[3], 0.5);
    }
}
