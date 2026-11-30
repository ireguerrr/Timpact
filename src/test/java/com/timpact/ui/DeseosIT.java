package com.timpact.ui;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.util.Formato;
import com.timpact.util.Tablas;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Prueba de interfaz: lista de deseos (con un deseo recién añadido).
class DeseosIT extends PruebaInterfaz {

    private Compra deseo;

    @Override
    protected void prepararDatos() throws Exception {
        deseo = crear(crearPerfil(), "Teclado mecánico", 119.00, "Tecnología", EstadoCompra.DESEADA);
    }

    @Test
    void unDeseoRecienCreadoApareceEnPausa() {
        irA("btnDeseos");

        assertEquals(1, tabla().getItems().size());
        assertTrue(lookup(".estado-pausa").tryQuery().isPresent(), "El deseo debería mostrarse «En pausa»");
        assertTrue(lookup(n -> n instanceof javafx.scene.control.Label l
                               && l.getText() != null && l.getText().startsWith("En pausa, faltan"))
                   .tryQuery().isPresent(), "Debería verse cuánto falta de la pausa");
        assertTrue(lookup(".estado-listo").tryQuery().isEmpty(), "Aún no puede estar listo");
    }

    @Test
    void laNotaDeLaPausaSaleEnteraLaPrimeraVezYDespuesSeVuelveAVerConElEnlace() {
        irA("btnDeseos");
        assertTrue(visible("notaPausa"), "La primera vez, la explicación entera");
        assertFalse(visible("enlacePausa"));

        irA("btnCalculadora");
        irA("btnDeseos");
        assertFalse(visible("notaPausa"), "Después, solo el (i) y el enlace");
        assertTrue(visible("enlacePausa"));
        clickOn("#enlacePausa");
        assertTrue(visible("notaPausa"), "El enlace la vuelve a enseñar");
    }

    @Test
    void descartarSumaLasHorasRecuperadas() throws Exception {
        irA("btnDeseos");
        // Sin descartes: el estado vacío, en la misma tarjeta y del mismo alto que la de las horas, neutro
        assertTrue(visible("recuperadoVacio"));
        assertFalse(visible("cajaRecuperado"));
        javafx.scene.layout.Region vacio = lookup("#recuperadoVacio").queryAs(javafx.scene.layout.Region.class);
        javafx.scene.layout.Region caja = lookup("#cajaRecuperado").queryAs(javafx.scene.layout.Region.class);
        assertTrue(vacio.getStyleClass().contains("tarjeta"));
        assertEquals(caja.getHeight(), vacio.getHeight(), 0.5, "Las dos tarjetas miden lo mismo");
        javafx.scene.control.Label frase = (javafx.scene.control.Label) vacio.getChildrenUnmodifiable().get(0);
        assertEquals("Aún no has descartado ningún deseo.", frase.getText());
        // 20 px: .frase-destacada (1.43em) con la letra base de 14 px de las pruebas
        assertEquals(20, frase.getFont().getSize(), 0.5, "La frase, a 20 px");
        assertFalse(frase.getStyleClass().contains("tono-positivo"), "Sin el verde de un resultado");
        double alto = lookup("#zonaRecuperado").queryAs(javafx.scene.layout.Region.class).getHeight();

        clickOn("Teclado mecánico");
        clickOn("#btnDescartar");

        // 119 € a 8,66 €/h = 824 min = 13 h 44 min recuperadas (RN-08), en la caja informativa:
        // las horas, debajo su equivalencia (824 min / 480 por jornada = 1,72 días) y, a la derecha,
        // lo que da de sí ese tiempo
        assertTrue(visible("cajaRecuperado"));
        assertFalse(visible("recuperadoVacio"));
        // Solo puede crecer lo que crezca la frase de la equivalencia: sale al azar y, si es larga, baja a
        // una segunda línea de 20 px. El resto de la tarjeta ya tenía su sitio reservado
        double altoDespues = lookup("#zonaRecuperado").queryAs(javafx.scene.layout.Region.class).getHeight();
        javafx.scene.control.Label fraseRecuperado = lookup("#lblRecuperadoFrase").queryAs(javafx.scene.control.Label.class);
        javafx.scene.text.Text linea = new javafx.scene.text.Text("Ag");
        linea.setFont(fraseRecuperado.getFont());
        double lineasDeMas = Math.max(0, fraseRecuperado.getHeight() - linea.getLayoutBounds().getHeight());
        assertTrue(altoDespues - alto <= lineasDeMas + 1, "La página solo crece lo que baja la frase: " + alto + " → "
                + altoDespues + " (la frase crece " + lineasDeMas + ")");
        assertEquals(Formato.tiempo(deseo.getMinutosTrabajo()), texto("lblRecuperadas"));
        assertEquals("≈ 1,7 días de trabajo", texto("lblRecuperadasDias"));
        // a la derecha, en qué se convierte ese tiempo, en el verde de lo recuperado
        assertTrue(texto("lblRecuperadoFrase").endsWith("."), texto("lblRecuperadoFrase"));
        assertTrue(lookup("#lblRecuperadoFrase").query().getStyleClass().contains("tono-positivo"));
        // Más de 8\u00A0h recuperadas por primera vez: el aviso celebra el hito y, debajo, lo descartado
        assertEquals("Has recuperado tu primera jornada entera de trabajo.", texto("avisoTexto"));
        assertEquals("Deseo descartado: +13\u00A0h\u00A044\u00A0min recuperadas.", texto("avisoDetalle"), "Debajo, el aviso breve");
        assertEquals(824, compraDAO.minutosPorEstado(EstadoCompra.DESCARTADA));
        assertTrue(compraDAO.buscar("", 0, EstadoCompra.DESEADA).isEmpty(), "Ya no está en la lista");
        assertTrue(visible("panelVacio"), "La lista queda vacía");
    }

    @Test
    void alElegirUnDeseoElBotonDescartarEnsenaLasHorasQueRecuperas() {
        irA("btnDeseos");
        clickOn("Teclado mecánico");

        // La recompensa a la vista en el momento de decidir: 119 € = 13 h 44 min
        assertEquals("Descartar: Teclado mecánico · +13\u00A0h\u00A044\u00A0min", lookup("#btnDescartar").queryAs(Button.class).getText());
        // Recién creado: la barra de la pausa enseña su mínimo (4 %) para que se vea desde el principio,
        // mide 6 px de alto y ocupa todo el ancho de la celda (la columna menos 8 px a cada lado)
        ProgressBar barra = lookup(".barra-pausa").queryAs(ProgressBar.class);
        assertEquals(0.04, barra.getProgress(), 0.01);
        assertEquals(6, barra.getHeight(), 0.5);                // .barra-pausa en base.css (px fijos)
        double columna = tabla().getColumns().stream().filter(c -> "Momento de decisión".equals(c.getText()))
                .findFirst().orElseThrow().getWidth();
        assertEquals(columna - 16, barra.getWidth(), 2);
    }

    @Test
    void laFilaDeTotalesVaJustoDebajoDelUnicoDeseo() {
        irA("btnDeseos");
        assertEquals("Total de 1 deseo", texto("lblTotalTexto"));
        assertEquals("119,00\u00A0€", texto("lblTotalEuros"));
        assertEquals("13\u00A0h\u00A044\u00A0min", texto("lblTotalTiempo"));
        assertEquals("≈ 1,7 días", texto("lblTotalTiempo .tiempo-equivalencia"));

        // Con un deseo la tabla mide una fila (sin hueco vacío) y los totales empiezan donde acaba
        assertEquals(Tablas.altoTabla(1), tabla().getHeight(), 1);
        Node fila = lookup("#filaTotales").query();
        assertEquals(tabla().getBoundsInParent().getMaxY(), fila.getBoundsInParent().getMinY(), 1);
    }

    @Test
    void conPocosDeseosNoQuedaHuecoDebajoDeLaTabla() {
        irA("btnDeseos");
        // panelContenido (tabla + tarjetas de decisión) mide justo lo que necesita: no se estira
        // hasta el borde de la ventana, así que lo de debajo sube hasta las tarjetas
        Region contenido = lookup("#panelContenido").queryAs(Region.class);
        assertEquals(contenido.prefHeight(contenido.getWidth()), contenido.getHeight(), 1);
        Region tarjetaTabla = lookup(".tarjeta-tabla").queryAs(Region.class);
        Region acciones = lookup(".decisiones").queryAs(Region.class);
        assertEquals(tarjetaTabla.getBoundsInParent().getMaxY() + 16, acciones.getBoundsInParent().getMinY(), 1,
                "Las tarjetas de decisión van justo debajo de la tabla");
    }
}
