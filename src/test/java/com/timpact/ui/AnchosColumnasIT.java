package com.timpact.ui;

import com.timpact.model.Compra;
import com.timpact.util.Tablas;
import java.util.List;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

// Reparto del ancho de una tabla entre sus columnas (Tablas.anchosColumnas):
// cada columna recibe su mínimo y lo que sobra se reparte con los porcentajes.
class AnchosColumnasIT extends PruebaInterfaz {

    private TableView<Compra> tabla;
    private TableColumn<Compra, String> a, b, c;

    @BeforeEach
    void crearTabla() {
        interact(() -> {
            tabla = new TableView<>();
            a = columna(100);
            b = columna(80);
            c = columna(60);
            TableColumn<Compra, Void> eliminar = new TableColumn<>();
            tabla.getColumns().addAll(List.of(a, b, c));
            tabla.getColumns().add(eliminar);
            Tablas.columnaEliminar(eliminar, x -> { });              // columna fija de 46 px
            Tablas.anchosColumnas(tabla, List.of(a, b, c), 0.5, 0.3, 0.2);
        });
    }

    private static TableColumn<Compra, String> columna(double minimo) {
        TableColumn<Compra, String> col = new TableColumn<>("");
        col.setMinWidth(minimo);
        return col;
    }

    private void anchoTabla(double ancho) {
        interact(() -> tabla.resize(ancho, 300));
    }

    @Test
    void cadaColumnaRecibeSuMinimoMasSuParteDeLoQueSobra() {
        anchoTabla(800);
        // sobra 800 - 14 (barra) - 46 (eliminar) - 240 (mínimos) = 500
        assertEquals(100 + 0.5 * 500, a.getPrefWidth(), 0.001);
        assertEquals(80 + 0.3 * 500, b.getPrefWidth(), 0.001);
        assertEquals(60 + 0.2 * 500, c.getPrefWidth(), 0.001);
    }

    @Test
    void unaColumnaOcultaDejaSuSitioALasDemas() {
        anchoTabla(800);
        interact(() -> b.setVisible(false));
        // sobra 800 - 14 - 46 - 160 = 580, repartido entre el 70 % visible
        assertEquals(100 + 580 * 0.5 / 0.7, a.getPrefWidth(), 0.001);
        assertEquals(60 + 580 * 0.2 / 0.7, c.getPrefWidth(), 0.001);
    }

    @Test
    void siNoCabenSeQuedanEnSuMinimo() {
        anchoTabla(200);
        assertEquals(100, a.getPrefWidth(), 0.001);
        assertEquals(80, b.getPrefWidth(), 0.001);
        assertEquals(60, c.getPrefWidth(), 0.001);
    }
}
