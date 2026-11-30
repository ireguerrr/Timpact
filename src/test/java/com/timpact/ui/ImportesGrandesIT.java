package com.timpact.ui;

import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import com.timpact.services.CalculadoraService;
import java.util.List;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// RN-05 en pantalla: con importes de 7 y 9 cifras (una casa, un edificio) los textos clave no se cortan
// ni se recortan con «…», en la ventana más pequeña (1366 × 768 al 150 %).
class ImportesGrandesIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        PerfilLaboral perfil = crearPerfil();
        crear(perfil, "Piso en el centro", 12_345_678.90, "Hogar", EstadoCompra.COMPRADA);
        crear(perfil, "Edificio", 99_999_999.99, "Hogar", EstadoCompra.COMPRADA);
        crear(perfil, "Café", 3.50, "Alimentación", EstadoCompra.COMPRADA);
        crear(perfil, "Casa en el pueblo", 1_234_567.89, "Hogar", EstadoCompra.DESEADA);
    }

    private void ventanaDePortatil() {
        Window ventana = lookup("#contenido").query().getScene().getWindow();
        interact(() -> { ventana.setWidth(911); ventana.setHeight(485); });
        WaitForAsyncUtils.waitForFxEvents();
    }

    // El texto entero cabe: la etiqueta mide al menos lo que necesita y no sale con «…»
    private void sinRecortar(String id) {
        Labeled l = lookup("#" + id).queryAs(Labeled.class);
        assertFalse(l.getText().contains("…"), id + ": «" + l.getText() + "»");
        assertTrue(l.getWidth() + 0.5 >= l.prefWidth(-1), id + " no cabe: «" + l.getText() + "»");
    }

    @Test
    void laCalculadoraEnsenaUnPrecioDeNueveCifrasSinCortarNada() {
        ventanaDePortatil();
        escribirEn("txtProducto", "Edificio");
        escribirEn("txtPrecio", "99999999,99");
        clickOn("Calcular");
        WaitForAsyncUtils.waitForFxEvents();
        for (String id : List.of("lblTiempo", "lblDias", "lblPorcentajeMes")) sinRecortar(id);
        assertTrue(texto("lblTiempo").contains("."), "Las horas, con punto de miles: " + texto("lblTiempo"));
        assertTrue(texto("lblDias").contains("años de trabajo"), texto("lblDias"));
        assertTrue(texto("lblPorcentajeMes").matches("[0-9.]+ % de tu mes laboral"), texto("lblPorcentajeMes"));
        assertTrue(visible("avisoCompraGrande"), "Más de 10.000 €: la sugerencia de tomarse tiempo");
        assertEquals(CalculadoraService.TEXTO_COMPRA_GRANDE, texto("lblCompraGrande"));
    }

    @Test
    void unPrecioDeSieteCifrasYUnoPequenoNoEnsenanLaSugerenciaIgual() {
        escribirEn("txtProducto", "Café");
        escribirEn("txtPrecio", "3,50");
        clickOn("Calcular");
        assertFalse(visible("avisoCompraGrande"), "Con 3,50 € no hace falta");
        escribirEn("txtProducto", "Casa");
        escribirEn("txtPrecio", "1234567,89");
        clickOn("Calcular");
        assertTrue(visible("avisoCompraGrande"));
        sinRecortar("lblTiempo");
    }

    @Test
    void unPrecioPegadoConPuntosDeMilesSeExplica() {
        escribirEn("txtProducto", "Casa");
        escribirEn("txtPrecio", "1.500.000,50");
        clickOn("Calcular");
        assertEquals("Escribe el precio sin puntos de miles, por ejemplo 1500000,50.", texto("lblErrorPrecio"));
        // el campo no se borra: se ve entero lo que se escribió
        TextField precio = lookup("#txtPrecio").queryAs(TextField.class);
        assertEquals("1.500.000,50", precio.getText());
        escribirEn("txtPrecio", "100000000,01");
        clickOn("Calcular");
        assertEquals("El precio debe estar entre 0,01\u00A0€ y 100.000.000\u00A0€.", texto("lblErrorPrecio"));
    }

    @Test
    void enComprasLasCifrasDelResumenYLosTotalesSeVenEnteros() {
        ventanaDePortatil();
        irA("btnCompras");
        for (String id : List.of("lblNumCompras", "lblHorasTotal", "lblEurosTotal", "lblHorasMes", "lblTotalEuros")) sinRecortar(id);
        assertEquals("112.345.682,39\u00A0€", texto("lblEurosTotal"), "La suma exacta, con sus céntimos");
        // en la tabla, si el precio no cabe en la columna, su ayuda lo enseña entero
        assertTrue(tabla().getItems().stream().anyMatch(c -> c.getPrecio() == 99_999_999.99));
    }

    // Las cuatro cifras del resumen tienen la misma forma (cifra + UNA línea de apoyo): en cada fila del
    // resumen, las cifras empiezan a la misma altura (misma letra, así que misma línea base), las líneas de
    // apoyo también, y todas las tarjetas miden lo mismo de alto. Con la ventana normal y con la de portátil
    @Test
    void lasCuatroCifrasDelResumenQuedanAlineadasConCifrasLargas() {
        irA("btnCompras");
        comprobarResumenAlineado();
        assertTrue(texto("lblHorasMesTexto").endsWith("este mes · 112.345.682,39\u00A0€"), texto("lblHorasMesTexto"));
        ventanaDePortatil();
        comprobarResumenAlineado();
        String apoyo = texto("lblHorasMesTexto");
        assertTrue(apoyo.startsWith("de trabajo este mes · ") || apoyo.startsWith("este mes · "), apoyo);
        sinRecortar("lblHorasMesTexto");
    }

    private void comprobarResumenAlineado() {
        javafx.scene.layout.FlowPane resumen = lookup("#resumenCompras").queryAs(javafx.scene.layout.FlowPane.class);
        List<javafx.scene.layout.VBox> tarjetas = resumen.getChildren().stream()
                .map(n -> (javafx.scene.layout.VBox) n).toList();
        assertEquals(4, tarjetas.size());
        double alto = tarjetas.get(0).getHeight();
        for (javafx.scene.layout.VBox t : tarjetas) {
            assertEquals(2, t.getChildren().size(), "Cifra y una sola línea de apoyo");
            assertEquals(alto, t.getHeight(), 0.5, "Las cuatro, del mismo alto");
            for (javafx.scene.layout.VBox otra : tarjetas) {
                if (Math.abs(otra.getLayoutY() - t.getLayoutY()) > 0.5) continue;      // en otra fila
                for (int i = 0; i < 2; i++) {
                    double y1 = t.getChildren().get(i).localToScene(0, 0).getY();
                    double y2 = otra.getChildren().get(i).localToScene(0, 0).getY();
                    assertEquals(y1, y2, 0.5, (i == 0 ? "Cifras" : "Líneas de apoyo") + " a la misma altura");
                }
            }
        }
    }

    @Test
    void enDeseosElBotonYLasCifrasNoSeCortan() {
        ventanaDePortatil();
        irA("btnDeseos");
        assertTrue(texto("btnDescartar").startsWith("Descartar: Casa en el pueblo · +"), texto("btnDescartar"));
        assertTrue(texto("btnDescartar").contains("."), "Las horas, con punto de miles: " + texto("btnDescartar"));
        sinRecortar("lblTotalEuros");
    }
}
