package com.timpact.ui;

import com.timpact.util.Aviso;
import com.timpact.util.BandejaAvisos;
import com.timpact.util.EscalaTexto;
import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Labeled;
import javafx.scene.control.ScrollPane;
import javafx.scene.text.Text;
import javafx.stage.Window;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Con la letra que crece según la ventana, nada se corta: se abre cada pantalla (con datos)
// a cuatro tamaños de ventana y se comprueba que ningún texto acaba en «...» y que el
// contenido no es más ancho que la zona visible (no hay barra horizontal).
class TamanosVentanaIT extends PruebaInterfaz {

    private static final List<String> PANTALLAS =
            List.of("btnCalculadora", "btnCompras", "btnDeseos", "btnEstadisticas", "btnPerfil");

    // Los datos de prueba tienen de todo (deseos listos y en pausa, motivos y valoraciones),
    // así se ven también las tarjetas de «Lo que aprendes de tus compras» con sus barras y frases
    @Override
    protected void prepararDatos() throws Exception {
        new DatosDePrueba().cargar();
    }

    @ParameterizedTest(name = "{0} x {1}")
    // 911 x 485 y 1280 x 693: un portátil de 1366 x 768 y un monitor de 1920 x 1080 con el escalado de
    // Windows al 150 % (lo que queda en píxeles «lógicos» sin la barra de tareas); 1536 x 826, el monitor al 125 %
    @CsvSource({"911, 485", "1100, 700", "1280, 693", "1366, 768", "1536, 826", "1920, 1080", "2560, 1440"})
    void ningunTextoSeCortaEnNingunaPantalla(int ancho, int alto) {
        Window ventana = lookup("#contenido").query().getScene().getWindow();
        interact(() -> {
            ventana.setX(0);                                    // dentro de la pantalla virtual de Monocle
            ventana.setY(0);
            ventana.setWidth(ancho);
            ventana.setHeight(alto);
        });
        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(ancho, ventana.getScene().getWidth(), 1, "La ventana debería medir " + ancho + " de ancho");
        double esperado = new com.timpact.services.EscalaTextoService()
                .tamanoBase(ventana.getScene().getWidth());
        assertEquals(esperado, EscalaTexto.tamano(), "La letra debería seguir al tamaño de la ventana");

        List<String> problemas = new ArrayList<>();
        for (String pantalla : PANTALLAS) {
            irA(pantalla);
            if (pantalla.equals("btnCalculadora")) {             // con el resultado y la pausa a la vista
                escribirEn("txtProducto", "Auriculares inalámbricos");
                escribirEn("txtPrecio", "89,99");
                clickOn("Calcular");
            }
            if (pantalla.equals("btnCompras")) {                  // con el formulario relleno
                // seleccionada desde el código: con 485 px de alto la fila puede quedar fuera de la vista
                interact(() -> tabla().getItems().stream().filter(c -> c.getNombre().equals("Regalo de cumpleaños"))
                        .findFirst().ifPresent(c -> tabla().getSelectionModel().select(c)));
            }
            WaitForAsyncUtils.waitForFxEvents();
            buscarProblemas(pantalla, problemas);
        }
        assertTrue(problemas.isEmpty(), "A " + ancho + " x " + alto + ":\n" + String.join("\n", problemas));
    }

    // Avisos en las ventanas más pequeñas (1366 x 768 al 150 % y al 100 %): tres avisos largos en la
    // bandeja caben a lo ancho de la ventana, sin salirse por los lados, y bajan de línea sin «...»
    @ParameterizedTest(name = "avisos en {0} x {1}")
    @CsvSource({"911, 485", "1366, 768"})
    void tresAvisosLargosNoSeSalenDeLaVentana(int ancho, int alto) {
        Window ventana = lookup("#contenido").query().getScene().getWindow();
        interact(() -> { ventana.setWidth(ancho); ventana.setHeight(alto); });
        WaitForAsyncUtils.waitForFxEvents();
        String detalle = "Deseo descartado: +13 h 44 min recuperadas. Unas tardes libres que siguen siendo tuyas.";
        interact(() -> {
            Aviso.exito("Has recuperado tu primera jornada entera de trabajo.", detalle);
            Aviso.hito("Has recuperado tu primera jornada entera de trabajo.", detalle, true);
            Aviso.error("No se ha podido guardar la compra en tu historial de compras.", detalle);
        });
        WaitForAsyncUtils.waitForFxEvents();
        javafx.scene.Scene escena = ventana.getScene();
        List<Node> avisos = lookup(".aviso").queryAll().stream().toList();
        assertEquals(BandejaAvisos.MAXIMO, avisos.size());
        for (Node aviso : avisos) {
            Bounds b = aviso.localToScene(aviso.getBoundsInLocal());
            assertTrue(b.getMinX() >= 0 && b.getMaxX() <= escena.getWidth(),
                    ancho + " x " + alto + ": el aviso se sale de la ventana por un lado " + b);
            for (Node n : aviso.lookupAll(".label")) {
                Text t = (Text) n.lookup(".text");
                assertTrue(t == null || !t.getText().endsWith("..."), "Texto cortado: " + t);
            }
        }
    }

    private void buscarProblemas(String pantalla, List<String> problemas) {
        ScrollPane desplazamiento = lookup("#desplazamiento").queryAs(ScrollPane.class);
        Node envoltorio = lookup("#envoltorio").query();
        double visible = desplazamiento.getViewportBounds().getWidth();
        if (envoltorio.getLayoutBounds().getWidth() > visible + 1) {
            problemas.add(pantalla + ": el contenido mide " + envoltorio.getLayoutBounds().getWidth()
                    + " px y solo se ven " + visible + " px");
        }
        recorrer(lookup("#contenido").query().getScene().getRoot(), pantalla, problemas);
    }

    // Un Labeled está cortado cuando el texto que dibuja (su nodo Text) no es el texto completo
    private static void recorrer(Node nodo, String pantalla, List<String> problemas) {
        if (!nodo.isVisible()) return;
        if (nodo instanceof Labeled l && l.getText() != null && !l.getText().isBlank()) {
            for (Node hijo : l.getChildrenUnmodifiable()) {
                if (hijo instanceof Text t && !l.getText().equals(t.getText())) {
                    problemas.add(pantalla + ": «" + l.getText() + "» se ve como «" + t.getText() + "» ("
                            + l.getClass().getSimpleName() + " " + l.getStyleClass() + ")");
                }
            }
        }
        if (nodo instanceof Parent p) {
            for (Node hijo : p.getChildrenUnmodifiable()) {
                recorrer(hijo, pantalla, problemas);
            }
        }
    }
}
