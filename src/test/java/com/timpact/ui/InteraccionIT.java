package com.timpact.ui;

import com.timpact.model.Categoria;
import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import java.util.List;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Interacción de escritorio: atajos de teclado, orden de las tablas, botones de Deseos que
// dicen sobre qué actúan, «Añadir nueva…» en los desplegables, chips con «Más» y el pie fijo del formulario.
class InteraccionIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        PerfilLaboral perfil = crearPerfil();
        crear(perfil, "Auriculares", 89.99, "Tecnología", EstadoCompra.COMPRADA);
        crear(perfil, "Compra semanal", 64.75, "Alimentación", EstadoCompra.COMPRADA);
        crear(perfil, "Entradas de cine", 9.90, "Ocio", EstadoCompra.COMPRADA);
        crear(perfil, "Teclado mecánico", 119.00, "Tecnología", EstadoCompra.DESEADA);
        crear(perfil, "Lámpara", 30.00, "Hogar", EstadoCompra.DESEADA);
    }

    private boolean hayDialogo() {
        return lookup(".dialog-pane").tryQuery().isPresent();
    }

    private void cerrarDialogo(String boton) {
        DialogPane dialogo = lookup(".dialog-pane").queryAs(DialogPane.class);
        clickOn(from(dialogo).lookup((Button b) -> boton.equals(b.getText())).queryAs(Button.class));
        WaitForAsyncUtils.waitForFxEvents();
    }

    private String campo(String id) {
        return lookup("#" + id).queryAs(javafx.scene.control.TextField.class).getText();
    }

    // ---------- atajos ----------

    @Test
    void ctrlNEnDeseosLlevaALaCalculadoraParaAnadirUnDeseo() {
        irA("btnDeseos");
        press(KeyCode.CONTROL, KeyCode.N).release(KeyCode.N, KeyCode.CONTROL);
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(lookup("#btnCalculadora").query().getStyleClass().contains("activo"));
        assertTrue(lookup("#txtProducto").query().isFocused(), "El cursor, en el producto");
    }

    @Test
    void introYDobleClicEditanLaFilaDeCompras() {
        irA("btnCompras");
        clickOn("Compra semanal");
        type(KeyCode.ENTER);
        assertTrue(lookup("#txtNombre").query().isFocused(), "Intro edita: el cursor va al formulario");
        assertEquals("Compra semanal", campo("txtNombre"));

        doubleClickOn("Entradas de cine");
        assertTrue(lookup("#txtNombre").query().isFocused(), "Doble clic, igual");
        assertEquals("Entradas de cine", campo("txtNombre"));
    }

    @Test
    void suprEnLaTablaPideConfirmacion() {
        irA("btnCompras");
        clickOn("Auriculares");
        type(KeyCode.DELETE);
        assertTrue(hayDialogo(), "Supr pide confirmación (RN-09)");
        cerrarDialogo("Cancelar");
        assertEquals(3, tabla().getItems().size(), "Cancelado: no se borra nada");
    }

    @Test
    void escEnDeseosQuitaLaSeleccionYDesactivaLosBotones() {
        irA("btnDeseos");
        clickOn("Lámpara");
        assertFalse(lookup("#btnComprado").query().isDisabled());
        type(KeyCode.ESCAPE);
        assertTrue(tabla().getSelectionModel().isEmpty());
        assertTrue(lookup("#btnComprado").query().isDisabled());
        assertTrue(lookup("#btnDescartar").query().isDisabled());
    }

    @Test
    void escEnComprasDejaDeEditarLaFila() {
        irA("btnCompras");
        clickOn("Auriculares");
        type(KeyCode.ESCAPE);
        assertTrue(tabla().getSelectionModel().isEmpty());
        assertEquals("Nueva compra", texto("lblTituloDetalle"));
    }

    // ---------- acciones de las filas: botones y atajos (no hay menú contextual) ----------

    @Test
    void suprYConfirmarEliminaLaCompraElegida() {
        irA("btnCompras");
        clickOn("Auriculares");
        type(KeyCode.DELETE);
        assertTrue(hayDialogo(), "La misma confirmación que la «×»");
        cerrarDialogo("Eliminar");
        assertEquals(2, tabla().getItems().size());
        assertTrue(tabla().getItems().stream().noneMatch(c -> "Auriculares".equals(c.getNombre())));
    }

    @Test
    void elBotonDescartarActuaSobreElDeseoElegido() {
        irA("btnDeseos");
        clickOn("Lámpara");
        assertTrue(texto("btnDescartar").startsWith("Descartar: Lámpara · +"), texto("btnDescartar"));
        desplazarHasta("btnDescartar");
        clickOn("#btnDescartar");
        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(1, tabla().getItems().size());
        assertEquals("Teclado mecánico", tabla().getItems().get(0).getNombre(), "Se descarta la fila elegida, no otra");
        assertTrue(texto("avisoTexto").startsWith("Deseo descartado: +"), texto("avisoTexto"));
    }

    @Test
    void suprEnDeseosPideConfirmacionAntesDeEliminar() {
        irA("btnDeseos");
        clickOn("Lámpara");
        type(KeyCode.DELETE);
        assertTrue(hayDialogo(), "Supr pide confirmación también en Deseos");
        cerrarDialogo("Cancelar");
        assertEquals(2, tabla().getItems().size());
    }

    @SuppressWarnings("unchecked")
    @Test
    void lasFilasNoTienenMenuContextual() {
        irA("btnCompras");
        lookup(".table-row-cell").queryAll().stream().map(n -> (TableRow<Compra>) n)
                .forEach(f -> assertNull(f.getContextMenu(), "Las acciones están en los botones visibles"));
    }

    // ---------- Deseos: botones que dicen sobre qué actúan ----------

    @Test
    void losBotonesDeDeseosNombranElDeseoElegidoYLaPrimeraFilaSeEligeSola() {
        irA("btnDeseos");
        assertFalse(tabla().getSelectionModel().isEmpty(), "Al cargar, la primera fila ya está elegida");
        Compra primero = tabla().getItems().get(0);
        assertEquals("Lo compré: " + primero.getNombre(), texto("btnComprado"));
        assertTrue(texto("btnDescartar").startsWith("Descartar: " + primero.getNombre() + " · +"), texto("btnDescartar"));
    }

    // ---------- orden de las tablas ----------

    @Test
    void lasTablasSeAbrenOrdenadasYSeOrdenanPorElNumero() {
        irA("btnCompras");
        TableColumn<Compra, ?> fecha = tabla().getSortOrder().get(0);
        assertEquals("Fecha", fecha.getText());
        assertEquals(TableColumn.SortType.DESCENDING, fecha.getSortType());

        TableColumn<Compra, ?> precio = tabla().getColumns().stream().filter(c -> "Precio".equals(c.getText())).findFirst().orElseThrow();
        interact(() -> {
            precio.setSortType(TableColumn.SortType.ASCENDING);
            tabla().getSortOrder().setAll(List.of(precio));
        });
        List<Double> precios = tabla().getItems().stream().map(Compra::getPrecio).toList();
        assertEquals(List.of(9.90, 64.75, 89.99), precios, "Por el número, no por el texto («9,90» iría después de «64,75»)");

        irA("btnDeseos");
        assertEquals("Momento de decisión", tabla().getSortOrder().get(0).getText());
        assertEquals(TableColumn.SortType.ASCENDING, tabla().getSortOrder().get(0).getSortType());
    }

    // ---------- «Añadir nueva…» en los desplegables ----------

    @Test
    void anadirNuevaEnElDesplegableAbreElDialogoYAlCancelarVuelveALoDeAntes() {
        irA("btnCompras");
        clickOn("Auriculares");
        @SuppressWarnings("unchecked")
        ComboBox<Categoria> categorias = lookup("#cbCategoria").queryAs(ComboBox.class);
        Categoria antes = categorias.getValue();
        Categoria ultima = categorias.getItems().get(categorias.getItems().size() - 1);
        assertEquals("Añadir nueva…", ultima.getNombre(), "La última opción del desplegable");
        interact(() -> categorias.setValue(ultima));
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(hayDialogo(), "Abre el diálogo de siempre");
        type(KeyCode.ESCAPE);                              // Esc cierra el diálogo sin crear nada
        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(antes, categorias.getValue(), "Cancelado: vuelve la categoría que tenía");
    }
}
