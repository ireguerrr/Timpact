package com.timpact.ui;

import com.timpact.dao.ConexionBD;
import com.timpact.util.Version;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.stage.Window;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// «Acerca de Timpact», al final de Perfil: versión del pom, autoría y la carpeta real de los datos
class AcercaDeIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        crearPerfil();
    }

    @Test
    void laTarjetaEnsenaLaVersionYLaAutora() {
        irA("btnPerfil");
        desplazarHasta("tarjetaAcercaDe");
        assertTrue(visible("tarjetaAcercaDe"));
        assertEquals("Timpact " + Version.numero(), texto("lblVersion"));
        assertEquals("Timpact 1.0.0", texto("lblVersion"));
        assertTrue(hayTexto("Acerca de Timpact"));
        assertTrue(hayTexto("Creada por Irene Guerrero Recio"));
        assertTrue(hayTexto("© 2026 Irene Guerrero Recio"));
        assertEquals("www.linkedin.com/in/ireneguerr", texto("lblContacto"));
    }

    @Test
    void laLineaGrisDiceLaCarpetaRealDeLosDatos() {
        irA("btnPerfil");
        String carpeta = ConexionBD.archivo().getAbsoluteFile().getParent();
        assertEquals("Tus datos se guardan solo en este equipo, en " + carpeta + ".", texto("lblCarpetaDatos"));
        assertTrue(carpeta.startsWith(carpetaBD.toString()), "En las pruebas, la carpeta temporal");
        assertTrue(lookup("#lblCarpetaDatos").query().getStyleClass().contains("explicacion"), "En el gris de apoyo");
    }

    // 1366 × 768 al 150 % deja 911 × 485 lógicos: la tarjeta cabe a lo ancho y sus textos no se cortan
    @Test
    void cabeEnUnPortatilAl150PorCiento() {
        Window ventana = lookup("#contenido").query().getScene().getWindow();
        interact(() -> { ventana.setWidth(911); ventana.setHeight(485); });
        WaitForAsyncUtils.waitForFxEvents();
        irA("btnPerfil");
        desplazarHasta("tarjetaAcercaDe");
        Node tarjeta = lookup("#tarjetaAcercaDe").query();
        Bounds enEscena = tarjeta.localToScene(tarjeta.getBoundsInLocal());
        assertTrue(enEscena.getMaxX() <= tarjeta.getScene().getWidth() + 0.5, "La tarjeta no se sale por la derecha");
        for (Node n : lookup("#tarjetaAcercaDe .label").queryAll()) {
            Label l = (Label) n;
            assertTrue(l.getWidth() + 0.5 >= l.prefWidth(l.getHeight()) || l.isWrapText(), "Cortado: " + l.getText());
            assertTrue(l.getHeight() + 0.5 >= l.prefHeight(l.getWidth()), "Cortado en alto: " + l.getText());
        }
    }

    private boolean hayTexto(String texto) {
        return lookup("#tarjetaAcercaDe .label").queryAll().stream()
                .anyMatch(n -> texto.equals(((Label) n).getText()));
    }
}
