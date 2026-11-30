package com.timpact.ui;

import com.timpact.model.Categoria;
import com.timpact.model.EstadoCompra;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Labeled;
import javafx.scene.control.MenuButton;
import javafx.scene.input.ScrollEvent;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Los desplegables se abren con el ratón y siguen abiertos aunque el ratón o el panel táctil envíe
// una rueda horizontal mínima (algunos de Windows lo hacen sin parar y JavaFX los cerraba al instante).
class DesplegablesIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        crear(crearPerfil(), "Auriculares", 89.99, "Tecnología", EstadoCompra.COMPRADA);
    }

    @Test
    void elDesplegableDeLaCalculadoraSeAbreYDejaElegirUnaCategoria() {
        ComboBox<Categoria> combo = combo();
        abrirConRuedaHorizontal(combo);
        assertTrue(combo.isShowing(), "Al pulsar el desplegable debería abrirse y seguir abierto");

        elegir("Ocio");
        assertEquals("Ocio", combo.getValue().getNombre());
    }

    @Test
    void enComprasSeAbrenElDesplegableDeCategoriaYElCalendario() {
        irA("btnCompras");
        clickOn("Auriculares");
        desplazarHasta("cbCategoria");

        ComboBox<Categoria> combo = combo();
        abrirConRuedaHorizontal(combo);
        assertTrue(combo.isShowing(), "El desplegable de Compras debería seguir abierto");
        elegir("Ropa");
        assertEquals("Ropa", combo.getValue().getNombre());

        DatePicker fecha = lookup("#dpFecha").queryAs(DatePicker.class);
        clickOn(fecha.lookup(".arrow-button"));
        ruedaHorizontal(fecha);
        assertTrue(fecha.isShowing(), "El calendario debería seguir abierto");
    }

    @Test
    void elMenuDelTemaSigueAbiertoConLaRuedaHorizontal() {
        MenuButton tema = lookup("#btnTema").queryAs(MenuButton.class);
        clickOn(tema);
        ruedaHorizontal(tema);
        assertTrue(tema.isShowing(), "El menú del tema debería seguir abierto");
    }

    // Abre el desplegable y, con el ratón aún encima, llega una rueda horizontal
    private void abrirConRuedaHorizontal(ComboBox<Categoria> combo) {
        clickOn(combo);
        ruedaHorizontal(combo);
    }

    // Rueda horizontal mínima sobre el control, como la que envían esos ratones (el robot de TestFX
    // solo sabe enviar rueda vertical)
    private void ruedaHorizontal(Node sobre) {
        interact(() -> Event.fireEvent(sobre, new ScrollEvent(ScrollEvent.SCROLL, 10, 10, 10, 10,
                false, false, false, false, false, false, 32, 0, 0, 0,
                ScrollEvent.HorizontalTextScrollUnits.CHARACTERS, 2.4, ScrollEvent.VerticalTextScrollUnits.NONE, 0, 0, null)));
        WaitForAsyncUtils.waitForFxEvents();
    }

    // Pulsa la opción de la lista abierta (en Compras hay también un filtro con el mismo nombre)
    private void elegir(String categoria) {
        clickOn(lookup(".combo-box-popup .list-cell").match((Labeled l) -> categoria.equals(l.getText())).queryAs(Labeled.class));
        WaitForAsyncUtils.waitForFxEvents();
    }

    @SuppressWarnings("unchecked")
    private ComboBox<Categoria> combo() {
        return lookup("#cbCategoria").queryAs(ComboBox.class);
    }
}
