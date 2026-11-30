package com.timpact.ui;

import com.timpact.model.Categoria;
import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import java.time.LocalDate;
import java.util.prefs.Preferences;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.ListView;
import javafx.scene.control.ToggleButton;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Toda compra tiene categoría: no hay filtro «Sin categoría», los desplegables proponen la última usada o
// «Otros», y al borrar una categoría con compras se elige a cuál pasan. El aviso de Compras solo habla de
// valorar (3 compras sin valorar de hace 40 días, fuera de la pregunta de los 7 a 30 días).
class CategoriasIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        PerfilLaboral perfil = crearPerfil();
        for (int i = 1; i <= 3; i++) {
            crear(perfil, "Antigua " + i, 15, "Ocio", EstadoCompra.COMPRADA, LocalDate.now().minusDays(40));
        }
    }

    @Test
    void noHayFiltroSinCategoriaYElAvisoSoloHablaDeValorar() {
        irA("btnCompras");
        assertTrue(lookup(".chip").queryAllAs(ToggleButton.class).stream()
                .noneMatch(c -> c.getText().toLowerCase().contains("sin categoría")));
        assertTrue(visible("cajaAviso"));
        assertEquals("Tienes 3 compras sin valorar. Si respondes «¿Volverías a comprarlo?», Estadísticas te enseña "
                   + "cuáles te compensaron.", texto("lblAviso"));
        assertEquals("Valorar ahora", texto("btnAviso"));
    }

    @Test
    void ahoraNoLaApartaYSeGuardaElDia() {
        irA("btnCompras");
        clickOn("#btnAvisoLuego");
        assertFalse(visible("cajaAviso"));
        assertNotNull(Preferences.userRoot().node(NODO_PREFERENCIAS).get("valorarAvisoOcultoEl", null));
        irA("btnCalculadora");
        irA("btnCompras");
        assertFalse(visible("cajaAviso"), "Sigue apartada al volver");
    }

    // Sin nada usado en la sesión, «Otros»; después de guardar con una, esa
    @Test
    void elDesplegableProponeOtrosYDespuesLaUltimaUsada() throws Exception {
        @SuppressWarnings("unchecked")
        ComboBox<Categoria> calculadora = lookup("#cbCategoria").queryAs(ComboBox.class);
        assertEquals("Otros", calculadora.getValue().getNombre());
        assertEquals("Otros", calculadora.getItems().get(calculadora.getItems().size() - 2).getNombre(),
                "«Otros», la última categoría (después solo «Añadir nueva…»)");

        escribirEn("txtProducto", "Libro");
        escribirEn("txtPrecio", "20");
        interact(() -> calculadora.getItems().stream().filter(c -> c.getNombre().equals("Ropa")).findFirst()
                .ifPresent(calculadora::setValue));
        clickOn("Calcular");
        desplazarHasta("btnComprar");
        clickOn("#btnComprar");
        irA("btnCompras");
        clickOn("#btnAnadir");
        @SuppressWarnings("unchecked")
        ComboBox<Categoria> compras = lookup("#cbCategoria").queryAs(ComboBox.class);
        assertEquals("Ropa", compras.getValue().getNombre(), "La última usada en la sesión");
    }

    // Borrar «Ocio», que tiene 3 compras: se elige a cuál pasan («Otros» de entrada) y se mueven
    @Test
    void alBorrarUnaCategoriaConComprasSeEligeAdondePasan() throws Exception {
        clickOn("#btnEditarCategorias");
        WaitForAsyncUtils.waitForFxEvents();
        @SuppressWarnings("unchecked")
        ListView<Categoria> lista = lookup(".lista-categorias").queryAs(ListView.class);
        interact(() -> lista.getItems().stream().filter(c -> c.getNombre().equals("Ocio")).findFirst()
                .ifPresent(c -> lista.getSelectionModel().select(c)));
        clickOn((Button b) -> "Eliminar".equals(b.getText()));
        WaitForAsyncUtils.waitForFxEvents();

        DialogPane pregunta = lookup((DialogPane d) -> d.getHeaderText() != null
                && d.getHeaderText().startsWith("¿Eliminar la categoría «Ocio»?")).queryAs(DialogPane.class);
        assertNotNull(from(pregunta).lookup((javafx.scene.control.Label l) ->
                "¿A qué categoría pasan sus 3 compras?".equals(l.getText())).query());
        @SuppressWarnings("unchecked")
        ComboBox<Categoria> destino = from(pregunta).lookup(".combo-box").queryAs(ComboBox.class);
        assertEquals("Otros", destino.getValue().getNombre(), "Se propone «Otros»");
        Button mover = from(pregunta).lookup((Button b) -> "Mover y eliminar".equals(b.getText())).queryAs(Button.class);
        Button cancelar = from(pregunta).lookup((Button b) -> "Cancelar".equals(b.getText())).queryAs(Button.class);
        assertTrue(mover.getStyleClass().contains("boton-peligro"), "En rojo");
        assertTrue(cancelar.isDefaultButton(), "«Cancelar», el de por defecto");
        clickOn(mover);
        WaitForAsyncUtils.waitForFxEvents();

        assertTrue(categoriaDAO.listar().stream().noneMatch(c -> c.getNombre().equals("Ocio")));
        assertEquals(3, compraDAO.buscar("Antigua", 0, EstadoCompra.COMPRADA).stream()
                .filter(c -> c.getNombreCategoria().equals("Otros")).count());
        clickOn((Button b) -> "Cerrar".equals(b.getText()));
    }
}
