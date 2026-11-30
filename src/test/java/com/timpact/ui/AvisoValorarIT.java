package com.timpact.ui;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import java.time.LocalDate;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Compras: con 5 compras sin valorar (y todas con categoría), el aviso invita a valorarlas y
// «Valorar ahora» deja en la tabla solo esas, sin ningún chip de categoría marcado.
class AvisoValorarIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        PerfilLaboral perfil = crearPerfil();
        for (int i = 1; i <= 5; i++) {
            // de hace 40 días: fuera de la pregunta de los 7 a 30 días, que si no iría primero
            crear(perfil, "Antigua " + i, 15, "Ocio", EstadoCompra.COMPRADA, LocalDate.now().minusDays(40));
        }
        crear(perfil, "Reciente", 20, "Ocio", EstadoCompra.COMPRADA);   // de hoy: aún no cuenta
    }

    @Test
    void valorarAhoraEnsenaSoloLasComprasSinValorar() {
        irA("btnCompras");
        assertTrue(visible("cajaAviso"));
        assertEquals("Tienes 5 compras sin valorar. Si respondes «¿Volverías a comprarlo?», "
                   + "Estadísticas te enseña cuáles te compensaron.", texto("lblAviso"));
        assertEquals("Valorar ahora", texto("btnAviso"));

        clickOn("#btnAviso");

        @SuppressWarnings("unchecked")
        TableView<Compra> tabla = lookup("#tabla").queryAs(TableView.class);
        assertEquals(5, tabla.getItems().size(), "Solo las sin valorar de 7 días o más");
        assertTrue(tabla.getItems().stream().allMatch(c -> c.getNombre().startsWith("Antigua")));
        assertTrue(lookup(".chip").queryAllAs(ToggleButton.class).stream().noneMatch(ToggleButton::isSelected),
                "No es un filtro de categoría: ningún chip marcado");

        clickOn("Todas");
        assertEquals(6, tabla.getItems().size(), "«Todas» vuelve a la vista normal");
    }
}
