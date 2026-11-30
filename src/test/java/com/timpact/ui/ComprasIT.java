package com.timpact.ui;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import com.timpact.util.Formato;
import com.timpact.util.Tablas;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Prueba de interfaz: historial de compras (tres compras de categorías distintas).
class ComprasIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        PerfilLaboral p = crearPerfil();
        crear(p, "Auriculares", 89.99, "Tecnología", EstadoCompra.COMPRADA);
        crear(p, "Compra semanal", 64.75, "Alimentación", EstadoCompra.COMPRADA);
        crear(p, "Camiseta", 19.90, "Ropa", EstadoCompra.COMPRADA);
    }

    private ToggleButton chip(String texto) {
        return lookup(".chip").queryAllAs(ToggleButton.class).stream()
                .filter(t -> texto.equals(t.getText())).findFirst()
                .orElseThrow(() -> new AssertionError("No hay chip «" + texto + "»"));
    }

    private List<String> nombresEnTabla() {
        return tabla().getItems().stream().map(Compra::getNombre).toList();
    }

    @Test
    void buscarFiltraLaTablaMientrasSeEscribe() {
        irA("btnCompras");
        assertEquals(3, tabla().getItems().size());

        escribirEn("txtBuscar", "auri");
        assertEquals(List.of("Auriculares"), nombresEnTabla());
        assertEquals("Total de 1 compra", texto("lblTotalTexto"));
        assertEquals("89,99\u00A0€", texto("lblTotalEuros"));
        assertEquals("3", texto("lblNumCompras"), "El resumen de arriba es de todo el historial, sin filtros");

        clickOn("Limpiar filtros");
        assertEquals(3, tabla().getItems().size());
    }

    @Test
    void elFiltroDeCategoriaMuestraSoloSusCompras() {
        irA("btnCompras");

        clickOn(chip("Ropa"));                          // chip de filtro (no la celda «Ropa» de la tabla)
        assertEquals(List.of("Camiseta"), nombresEnTabla());
        assertEquals("Total de 1 compra", texto("lblTotalTexto"));
        assertEquals("19,90\u00A0€", texto("lblTotalEuros"));

        clickOn(chip("Todas"));
        assertEquals(3, tabla().getItems().size());
    }

    @Test
    void eliminarPideConfirmacionYCancelarNoBorraNada() throws Exception {
        irA("btnCompras");

        clickOn(lookup("#tabla .boton-fila-eliminar").queryAs(Button.class));   // «×» de la primera fila

        // RN-09: sale la confirmación, con «Cancelar» como botón por defecto
        DialogPane dialogo = lookup(".dialog-pane").queryAs(DialogPane.class);
        assertTrue(dialogo.getHeaderText().startsWith("¿Eliminar «"), "Debería preguntar antes de eliminar");
        Button cancelar = lookup("Cancelar").queryAs(Button.class);
        assertTrue(cancelar.isDefaultButton(), "Cancelar debe ser el botón por defecto");

        clickOn(cancelar);
        assertEquals(3, tabla().getItems().size(), "Cancelar no debe borrar de la tabla");
        assertEquals(3, compraDAO.buscar("", 0, EstadoCompra.COMPRADA).size(), "Ni de la base de datos");
    }

    @Test
    void pulsarEnterEnLaConfirmacionTampocoBorra() throws Exception {
        irA("btnCompras");
        clickOn(lookup("#tabla .boton-fila-eliminar").queryAs(Button.class));
        lookup(".dialog-pane").queryAs(DialogPane.class);

        type(KeyCode.ENTER);                            // Enter = botón por defecto = Cancelar
        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(3, compraDAO.buscar("", 0, EstadoCompra.COMPRADA).size());
    }

    @Test
    void suprEnLaTablaEsElAtajoDeLaXYTambienPregunta() throws Exception {
        irA("btnCompras");
        clickOn(tabla().lookup(".table-row-cell"));     // elegir la primera fila con el ratón
        type(KeyCode.DELETE);

        DialogPane dialogo = lookup(".dialog-pane").queryAs(DialogPane.class);
        assertTrue(dialogo.getHeaderText().startsWith("¿Eliminar «"), "Supr pide confirmación, como la «×»");
        clickOn(lookup("Cancelar").queryAs(Button.class));
        assertEquals(3, compraDAO.buscar("", 0, EstadoCompra.COMPRADA).size());
    }

    @Test
    void confirmarEliminarSiBorraLaCompra() throws Exception {
        irA("btnCompras");
        String primera = tabla().getItems().get(0).getNombre();
        clickOn(lookup("#tabla .boton-fila-eliminar").queryAs(Button.class));

        clickOn(lookup(".dialog-pane .boton-peligro").queryAs(Button.class));   // «Eliminar» del diálogo
        assertEquals(2, tabla().getItems().size());
        assertTrue(compraDAO.buscar(primera, 0, EstadoCompra.COMPRADA).isEmpty(), "La compra ya no existe");
    }

    @Test
    void elResumenDeArribaSumaTodoElHistorialYElDeEsteMes() throws Exception {
        irA("btnCompras");
        assertEquals("3", texto("lblNumCompras"));
        assertEquals("compras registradas", texto("lblNumComprasTexto"));
        assertEquals("174,64\u00A0€", texto("lblEurosTotal"));                     // 89,99 + 64,75 + 19,90
        assertEquals(texto("lblHorasTotal"), texto("lblHorasMes"), "Las tres compras son de este mes");
        // 174,64 € son más de una jornada: la cifra va en horas y la equivalencia, en la explicación gris
        long minutos = tabla().getItems().stream().mapToLong(Compra::getMinutosTrabajo).sum();
        String equivalencia = Formato.tiempoGrande(minutos, perfilDAO.obtener());
        assertEquals(Formato.tiempo(minutos), texto("lblHorasTotal"));
        assertTrue(equivalencia.startsWith("≈ ") && equivalencia.endsWith(" días de trabajo"));
        assertEquals(equivalencia + " en total", texto("lblHorasTotalTexto"));
        assertEquals("de trabajo este mes · 174,64\u00A0€", texto("lblHorasMesTexto"),
                "Una sola línea de apoyo, como las otras tres: su nombre y los euros");
    }

    @Test
    void laFilaDeTotalesSumaLoQueSeVeYQuedaJustoDebajoDeLaUltimaFila() {
        irA("btnCompras");
        assertEquals("Total de 3 compras", texto("lblTotalTexto"));
        assertEquals("174,64\u00A0€", texto("lblTotalEuros"));
        long minutos = tabla().getItems().stream().mapToLong(Compra::getMinutosTrabajo).sum();
        assertEquals(Formato.tiempo(minutos), texto("lblTotalTiempo"), "El total va en horas");
        Label equivalencia = lookup("#lblTotalTiempo .tiempo-equivalencia").queryAs(Label.class);
        assertTrue(equivalencia.getText().matches("≈ [0-9,]+ días"), "y debajo, en gris, su equivalencia");

        // Con 3 compras la tabla mide 3 filas (sin hueco) y la fila de totales empieza donde acaba la tabla
        Node fila = lookup("#filaTotales").query();
        assertEquals(tabla().getBoundsInParent().getMaxY(), fila.getBoundsInParent().getMinY(), 1);
        assertEquals(Tablas.altoTabla(3), tabla().getHeight(), 1);

        // Los euros quedan debajo de la columna Precio
        double xPrecio = tabla().getColumns().get(0).getWidth() + tabla().getColumns().get(1).getWidth()
                + tabla().getColumns().get(2).getWidth();
        assertEquals(xPrecio, lookup("#lblTotalEuros").query().getBoundsInParent().getMinX(), 1);
    }
}
