package com.timpact.ui;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import com.timpact.services.CalculadoraService;
import com.timpact.services.DeseosService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Pantalla de inicio cuando ya hay perfil y algún deseo ha terminado su pausa de 72 h:
// se abre la Calculadora y arriba aparece el aviso grande (no una ventana emergente)
// con cuántos deseos están listos y el botón «Ver mis deseos».
class InicioConDeseosListosIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        PerfilLaboral perfil = crearPerfil();
        LocalDateTime ahora = LocalDateTime.now();
        deseo(perfil, "Teclado mecánico", ahora.minusHours(DeseosService.HORAS_PAUSA + 1));   // listo
        deseo(perfil, "Zapatillas", ahora.minusDays(10));                                        // listo
        deseo(perfil, "Libro", ahora.minusHours(2));                                             // aún en pausa
    }

    private void deseo(PerfilLaboral perfil, String nombre, LocalDateTime creadoEn) throws Exception {
        CalculadoraService calc = new CalculadoraService();
        double vh = calc.valorHora(perfil.getIngresoMensual(), perfil.getHorasSemanales());
        Compra c = new Compra(nombre, 50, LocalDate.now(), EstadoCompra.DESEADA, vh, calc.minutosDeTrabajo(50, vh),
                              null, idCategoria("Ocio"), perfil.getId());
        c.setCreadoEn(creadoEn);
        compraDAO.insertar(c);
    }

    @Test
    void seAbreLaCalculadoraConElAvisoDeLosDeseosListos() {
        assertTrue(visible("txtProducto"), "Con perfil, debería abrirse la Calculadora");
        assertTrue(lookup("#btnCalculadora").query().getStyleClass().contains("activo"));

        assertTrue(visible("avisoDeseos"), "Debería verse el aviso de deseos listos");
        // una frase del repertorio que dice cuántos: la primera parte en negrita y el resto debajo
        assertTrue((texto("lblAvisoDeseosTitulo") + " " + texto("lblAvisoDeseos")).contains("2 deseos"),
                texto("lblAvisoDeseosTitulo") + " " + texto("lblAvisoDeseos"));
        assertEquals("Ver mis deseos", texto("btnVerDeseos"));
        assertEquals("2 listos", texto("lblDeseosListos"));
        assertTrue(visible("lblDeseosListos"), "El distintivo se ve junto a Deseos");
        javafx.scene.control.Button deseos = lookup("#btnDeseos").queryAs(javafx.scene.control.Button.class);
        assertEquals("2 deseos listos para decidir", deseos.getTooltip().getText(), "Su ayuda al pasar el ratón");
        assertEquals("Deseos, 2 deseos listos para decidir", deseos.getAccessibleText(), "Y para el lector de pantalla");
    }

    @Test
    void verMisDeseosLlevaALaListaYQuitaElAviso() {
        clickOn("#btnVerDeseos");
        WaitForAsyncUtils.waitForFxEvents();

        assertTrue(lookup("#btnDeseos").query().getStyleClass().contains("activo"), "Debería abrirse Deseos");
        assertEquals(3, tabla().getItems().size());
        assertFalse(visible("avisoDeseos"), "En Deseos el aviso ya no hace falta");
    }

    // El reloj del aviso es el de la nota de las 72 horas de Deseos: el mismo dibujo, el mismo tamaño y,
    // como allí, arriba, a la altura de la primera línea del texto. Solo cambia el color (violeta / azul)
    @Test
    void elRelojEsElMismoQueElDeLaNotaDeLaPausa() {
        javafx.scene.shape.SVGPath reloj = (javafx.scene.shape.SVGPath) lookup("#avisoDeseos").query().lookup(".icono");
        double arribaAviso = arriba(reloj) - arriba(lookup("#lblAvisoDeseosTitulo").query());
        javafx.geometry.Bounds tamanoAviso = reloj.getParent().getLayoutBounds();
        String dibujo = reloj.getContent();

        irA("btnDeseos");
        javafx.scene.shape.SVGPath nota = (javafx.scene.shape.SVGPath) lookup("#notaPausa").query().lookup(".icono");
        assertTrue(visible("notaPausa"), "La primera vez se ve la nota entera");
        assertEquals(nota.getContent(), dibujo, "El mismo SVG");
        assertEquals(nota.getParent().getLayoutBounds().getWidth(), tamanoAviso.getWidth(), 0.01, "El mismo ancho");
        assertEquals(nota.getParent().getLayoutBounds().getHeight(), tamanoAviso.getHeight(), 0.01, "El mismo alto");
        assertEquals(nota.getStrokeWidth(), reloj.getStrokeWidth(), 0.01, "El mismo grosor");
        double arribaNota = arriba(nota) - arriba(lookup("#lblPausaTitulo").query());
        assertEquals(arribaNota, arribaAviso, 3, "Alineado igual con la primera línea del texto");
    }

    private static double arriba(javafx.scene.Node n) {
        return n.getParent().localToScene(n.getParent().getBoundsInLocal()).getMinY();
    }

    @Test
    void elAvisoSePuedeCerrar() {
        clickOn("#btnCerrarAviso");
        WaitForAsyncUtils.waitForFxEvents();
        assertFalse(visible("avisoDeseos"));
        assertTrue(visible("txtProducto"), "Se sigue en la Calculadora");
    }
}
