package com.timpact.ui;

import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import javafx.scene.Node;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.FlowPane;
import javafx.stage.Window;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Compras con 25 categorías: los chips de filtro caben en una sola fila, el resto va en «Más» y la
// categoría elegida desde ese menú pasa a verse en la fila. Y el formulario, en una ventana de portátil al
// 150 %, deja «Guardar cambios» a la vista.
class MuchasCategoriasIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        PerfilLaboral perfil = crearPerfil();
        for (int i = 1; i <= 25; i++) categoriaDAO.insertar(String.format("Categoría %02d", i));
        crear(perfil, "Compra de la última", 20, "Categoría 25", EstadoCompra.COMPRADA);
        crear(perfil, "Otra compra", 15, "Ocio", EstadoCompra.COMPRADA);
    }

    @Test
    void losChipsCabenEnUnaFilaYElRestoVaEnMas() {
        irA("btnCompras");
        FlowPane filtros = lookup("#filtros").queryAs(FlowPane.class);
        double fila = filtros.getChildren().get(0).getLayoutY();
        for (Node chip : filtros.getChildren()) {
            assertEquals(fila, chip.getLayoutY(), 1, "Una sola fila de chips");
        }
        MenuButton mas = lookup("#btnMasCategorias").queryAs(MenuButton.class);
        assertTrue(mas.isVisible() && filtros.getChildren().contains(mas));
        long visibles = filtros.getChildren().stream().filter(n -> n instanceof ToggleButton).count();
        // «Todas», las 6 de partida (con «Otros») y las 25 nuevas: 32 en total entre la fila y el menú
        assertEquals(32, visibles + mas.getItems().size());

        // Elegir la última desde «Más» filtra la tabla y la pone a la vista en la fila
        MenuItem ultima = mas.getItems().stream().filter(m -> "Categoría 25".equals(m.getText())).findFirst().orElseThrow();
        interact(ultima::fire);
        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(1, tabla().getItems().size());
        assertEquals("Compra de la última", tabla().getItems().get(0).getNombre());
        assertTrue(filtros.getChildren().stream().anyMatch(n -> n instanceof ToggleButton t
                && "Categoría 25".equals(t.getText()) && t.isSelected()), "La elegida, a la vista y marcada");
    }

    @Test
    void enUnPortatilAl150ElFormularioDejaGuardarALaVista() {
        Window ventana = lookup("#contenido").query().getScene().getWindow();
        interact(() -> { ventana.setWidth(911); ventana.setHeight(485); });       // 1366 × 768 al 150 %
        WaitForAsyncUtils.waitForFxEvents();
        irA("btnCompras");
        WaitForAsyncUtils.waitForFxEvents();
        Node formulario = lookup("#formulario").query();
        double visible = lookup("#desplazamiento").query().getLayoutBounds().getHeight();
        assertTrue(formulario.getLayoutBounds().getHeight() <= visible,
                "El panel cabe en la parte visible: " + formulario.getLayoutBounds().getHeight() + " de " + visible);
        Node guardar = lookup("#btnGuardar").query();
        assertTrue(formulario.sceneToLocal(guardar.localToScene(guardar.getLayoutBounds())).getMaxY()
                <= formulario.getLayoutBounds().getHeight() + 1, "«Guardar cambios», dentro del panel, en su pie");
    }
}
