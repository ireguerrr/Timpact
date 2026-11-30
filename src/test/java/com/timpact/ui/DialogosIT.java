package com.timpact.ui;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import com.timpact.services.CalculadoraService;
import com.timpact.util.Alertas;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Labeled;
import javafx.scene.input.KeyCode;
import javafx.scene.text.Text;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Todos los diálogos de la app: sin el icono de JavaFX, con los botones de la app y el texto entero,
// sin «…» ni líneas cortadas. Se abre cada uno, se comprueba y se cierra.
class DialogosIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        PerfilLaboral perfil = crearPerfil();
        crear(perfil, "Auriculares", 89.99, "Tecnología", EstadoCompra.COMPRADA);
        // Un deseo añadido hace 5 h 10 min: a su pausa de 72 h le quedan 66 h 50 min (2 días y 18 h)
        CalculadoraService calc = new CalculadoraService();
        double vh = calc.valorHora(perfil.getIngresoMensual(), perfil.getHorasSemanales());
        Compra lampara = new Compra("Lámpara", 30.00, LocalDate.now(), EstadoCompra.DESEADA, vh,
                calc.minutosDeTrabajo(30.00, vh), null, idCategoria("Hogar"), perfil.getId());
        lampara.setCreadoEn(LocalDateTime.now().minusHours(5).minusMinutes(10));
        compraDAO.insertar(lampara);
    }

    // Comprar un deseo antes de que acabe su pausa: «Esperar» es lo de por defecto (relleno, con el foco,
    // y lo que valen Intro, Esc y la X); «Comprarlo ya» se ve y está a un clic, pero Intro nunca lo pulsa
    @Test
    void elDialogoDeComprarAntesDeTiempoTieneEsperarPorDefecto() throws Exception {
        irA("btnDeseos");
        abrirCompraAntesDeTiempo();
        comprobar("«Lámpara» lleva 5\u00A0h en tu lista");
        assertEquals("Aún quedan 2 días y 18\u00A0h de pausa. Esperar te da tiempo para decidir con calma; "
                + "si lo tienes claro, puedes comprarlo ya.", texto());
        Button esperar = boton("Esperar");
        Button comprarYa = boton("Comprarlo ya");
        assertTrue(esperar.getStyleClass().contains("boton-primario") && esperar.isDefaultButton());
        assertTrue(esperar.isFocused(), "El foco empieza en «Esperar»");
        assertFalse(comprarYa.getStyleClass().contains("boton-primario"), "«Comprarlo ya» va con borde");
        assertFalse(comprarYa.isDefaultButton());
        assertTrue(comprarYa.isVisible() && !comprarYa.isDisabled());
        assertTrue(limites(esperar).getMaxX() < limites(comprarYa).getMinX(), "Primero «Esperar», luego «Comprarlo ya»");

        type(KeyCode.ENTER);                                          // Intro = Esperar
        sigueEnLaLista();

        abrirCompraAntesDeTiempo();
        type(KeyCode.ESCAPE);                                         // Esc = Esperar
        sigueEnLaLista();

        abrirCompraAntesDeTiempo();                                   // la X de la ventana = Esperar
        javafx.stage.Window ventana = lookup(".dialog-pane").query().getScene().getWindow();
        interact(() -> javafx.event.Event.fireEvent(ventana,
                new javafx.stage.WindowEvent(ventana, javafx.stage.WindowEvent.WINDOW_CLOSE_REQUEST)));
        sigueEnLaLista();

        abrirCompraAntesDeTiempo();                                   // con el foco en «Comprarlo ya», Intro tampoco
        Button enDialogo = boton("Comprarlo ya");
        interact(enDialogo::requestFocus);
        type(KeyCode.ENTER);
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(lookup(".dialog-pane").tryQuery().isPresent(), "Intro no compra: el diálogo sigue abierto");
        clickOn(enDialogo);                                           // a un clic
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(compraDAO.listarDeseos().isEmpty(), "Con un clic en «Comprarlo ya», comprado");
    }

    private void abrirCompraAntesDeTiempo() {
        clickOn("Lámpara");
        desplazarHasta("btnComprado");
        clickOn("#btnComprado");
        WaitForAsyncUtils.waitForFxEvents();
    }

    private void sigueEnLaLista() throws Exception {
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(lookup(".dialog-pane").tryQuery().isEmpty(), "El diálogo se ha cerrado");
        assertEquals(1, compraDAO.listarDeseos().size(), "Esperar no compra nada");
    }

    private Button boton(String texto) {
        DialogPane dialogo = lookup(".dialog-pane").queryAs(DialogPane.class);
        return from(dialogo).lookup((Button b) -> texto.equals(b.getText())).queryAs(Button.class);
    }

    @Test
    void losDialogosDePerfilSeLeenEnteros() {
        irA("btnPerfil");
        clickOn("#btnComoSeCalcula");
        comprobarYCerrar("¿Cómo se calcula el valor de tu hora?");

        desplazarHasta("btnBorrarDatos");
        clickOn("#btnBorrarDatos");
        comprobar("¿Borrar todos tus datos?");
        assertTrue(texto().endsWith("exporta antes una copia de seguridad."), "La última frase se ve entera");
        pulsar("Continuar");
        comprobar("Escribe BORRAR para confirmar");
        pulsar("Cancel");
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(lookup(".dialog-pane").tryQuery().isEmpty());
    }

    @Test
    void losDialogosDeCategoriasYMotivosSeLeenEnteros() {
        // «Añadir nueva…», la última opción del desplegable de categorías
        ComboBox<?> categorias = lookup("#cbCategoria").queryAs(ComboBox.class);
        interact(() -> categorias.getSelectionModel().selectLast());
        WaitForAsyncUtils.waitForFxEvents();
        comprobarYCerrar("Nueva categoría");
        escribirEn("txtProducto", "Libro");             // los motivos salen con el resultado
        escribirEn("txtPrecio", "20");
        clickOn("Calcular");
        desplazarHasta("btnNuevoMotivo");
        clickOn("#btnNuevoMotivo");
        comprobarYCerrar("Nuevo motivo");
        clickOn("#btnEditarMotivos");
        comprobarYCerrar("Modificar motivos");
    }

    @Test
    void laConfirmacionDeEliminarYUnErrorSeLeenEnteros() {
        irA("btnCompras");
        clickOn(lookup("#tabla .boton-fila-eliminar").queryAs(Button.class));
        comprobar("¿Eliminar «Auriculares»?");
        pulsar("Cancelar");

        Platform.runLater(() -> Alertas.error("No se ha podido guardar la copia",
                "Comprueba que puedes escribir en esa carpeta y vuelve a intentarlo. Tus datos siguen como estaban, "
                + "y puedes probar con otra carpeta o con un nombre de archivo distinto."));
        WaitForAsyncUtils.waitForFxEvents();
        comprobarYCerrar("No se ha podido guardar la copia");
    }

    // El diálogo abierto: su título, sin icono, botones de la app y ningún texto cortado
    private void comprobar(String titulo) {
        WaitForAsyncUtils.waitForFxEvents();
        DialogPane dialogo = lookup(".dialog-pane").queryAs(DialogPane.class);
        assertTrue(dialogo.getHeaderText().startsWith(titulo), dialogo.getHeaderText());
        assertNull(dialogo.getGraphic(), titulo + ": sin el icono de JavaFX");
        assertTrue(dialogo.getStyleClass().contains("dialogo"), titulo + ": con los estilos de la app");
        from(dialogo).lookup(".button").queryAll()
                .forEach(b -> assertTrue(b.getStyleClass().contains("boton"), titulo + ": botón sin el estilo .boton"));
        botonesJuntosALaDerecha(dialogo, titulo);
        List<String> cortados = new ArrayList<>();
        buscarCortados(dialogo, cortados);
        assertEquals(List.of(), cortados, titulo + ": hay texto cortado");
    }

    // Los botones, agrupados a la derecha: uno al lado del otro con 8–12 px entre ellos, y el último
    // pegado al margen derecho del diálogo (no repartidos entre los dos extremos)
    private void botonesJuntosALaDerecha(DialogPane dialogo, String titulo) {
        List<Bounds> botones = from(dialogo).lookup(".button-bar .button").queryAll().stream()
                .filter(Node::isVisible).map(DialogosIT::limites)
                .sorted(java.util.Comparator.comparingDouble(Bounds::getMinX)).toList();
        for (int i = 1; i < botones.size(); i++) {
            double hueco = botones.get(i).getMinX() - botones.get(i - 1).getMaxX();
            assertTrue(hueco >= 8 - 0.5 && hueco <= 12 + 0.5, titulo + ": " + hueco + " px entre botones");
        }
        Bounds panel = limites(dialogo);
        double derecha = panel.getMaxX() - botones.get(botones.size() - 1).getMaxX();
        assertTrue(derecha <= 32, titulo + ": los botones van a la derecha (" + derecha + " px del borde)");
    }

    private static Bounds limites(Node n) {
        return n.localToScene(n.getBoundsInLocal());
    }

    private void comprobarYCerrar(String titulo) {
        comprobar(titulo);
        type(KeyCode.ESCAPE);
        WaitForAsyncUtils.waitForFxEvents();
    }

    private String texto() {
        DialogPane dialogo = lookup(".dialog-pane").queryAs(DialogPane.class);
        return ((Labeled) dialogo.getContent()).getText();
    }

    private void pulsar(String boton) {
        DialogPane dialogo = lookup(".dialog-pane").queryAs(DialogPane.class);
        clickOn(from(dialogo).lookup((Button b) -> b.getText().startsWith(boton)).queryAs(Button.class));
        WaitForAsyncUtils.waitForFxEvents();
    }

    // Un texto está cortado si lo que se dibuja (sus nodos Text) no es el texto completo de la etiqueta
    private static void buscarCortados(Node nodo, List<String> cortados) {
        if (!nodo.isVisible()) return;
        if (nodo instanceof Labeled l && l.getText() != null && !l.getText().isBlank()) {
            StringBuilder dibujado = new StringBuilder();
            l.getChildrenUnmodifiable().stream().filter(h -> h instanceof Text)
             .forEach(h -> dibujado.append(((Text) h).getText()));
            if (!dibujado.toString().replaceAll("\\s+", " ").strip().equals(l.getText().replaceAll("\\s+", " ").strip())) {
                cortados.add("«" + l.getText() + "» se ve como «" + dibujado + "»");
            }
        }
        if (nodo instanceof Parent p) {
            for (Node hijo : p.getChildrenUnmodifiable()) buscarCortados(hijo, cortados);
        }
    }
}
