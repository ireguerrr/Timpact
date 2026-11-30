package com.timpact.ui;

import javafx.scene.control.Button;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Perfil: una sola columna, el botón (i) abre la fórmula en un diálogo que se maneja con el teclado y
// «Borrar todos mis datos…» pide confirmación en dos pasos.
class PerfilIT extends PruebaInterfaz {

    @Override
    protected void prepararDatos() throws Exception {
        crearPerfil();                       // 1500 € / 40 h / 8 h -> 8,66 €/h
        crear(perfilDAO.obtener(), "Libro", 15, "Ocio", com.timpact.model.EstadoCompra.COMPRADA);
    }

    @Test
    void elBotonDeInformacionAbreLaFormulaSinIconoYSeCierraConEsc() {
        irA("btnPerfil");
        Button boton = lookup("#btnComoSeCalcula").queryAs(Button.class);
        assertTrue(boton.getText() == null || boton.getText().isEmpty(), "Solo el icono");
        assertEquals("¿Cómo se calcula el valor de tu hora?", boton.getAccessibleText());
        assertEquals("¿Cómo se calcula?", boton.getTooltip().getText());
        assertEquals("Solo lo usamos para calcular cuánto vale tu hora.", texto("lblUsoIngreso"));
        // el aviso de privacidad sale una sola vez en toda la ventana: en el menú lateral
        assertEquals(1, lookup((Label l) -> l.getText() != null
                && (l.getText().contains("ordenador") || l.getText().contains("internet"))).queryAll().size());
        assertEquals("Todo queda en este ordenador, sin cuentas ni conexión a internet.",
                lookup(".nota-lateral .label").queryAs(Label.class).getText());

        interact(boton::requestFocus);       // se llega con Tab; Espacio lo pulsa
        type(KeyCode.SPACE);

        DialogPane dialogo = lookup(".dialog-pane").queryAs(DialogPane.class);
        assertNull(dialogo.getGraphic(), "Sin el icono azul de JavaFX");
        String texto = ((Label) dialogo.getContent()).getText();
        assertTrue(texto.startsWith("Ingreso mensual ÷ (Horas semanales × 4,33)"), texto);
        assertTrue(texto.contains("= 8,66\u00A0€/h"), texto);
        assertTrue(((Label) dialogo.getContent()).isWrapText(), "El texto baja de línea");

        type(KeyCode.ESCAPE);
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(lookup(".dialog-pane").tryQuery().isEmpty(), "Esc cierra el diálogo");
    }

    @Test
    void borrarTodoPideEscribirBorrarYDejaLaAppComoElPrimerDia() throws Exception {
        irA("btnPerfil");
        desplazarHasta("btnBorrarDatos");
        clickOn("#btnBorrarDatos");
        DialogPane primero = lookup(".dialog-pane").queryAs(DialogPane.class);
        assertTrue(primero.getContentText().contains("No se puede deshacer"));
        assertTrue(primero.getContentText().contains("exporta antes una copia"));
        clickOn(from(primero).lookup((Button b) -> "Continuar".equals(b.getText())).queryAs(Button.class));

        DialogPane segundo = lookup(".dialog-pane").queryAs(DialogPane.class);
        Button borrar = from(segundo).lookup((Button b) -> "Borrar todo".equals(b.getText())).queryAs(Button.class);
        TextField campo = from(segundo).lookup(".text-field").queryAs(TextField.class);
        clickOn(campo).write("borrar");
        assertTrue(borrar.isDisabled(), "Solo con BORRAR en mayúsculas");
        interact(campo::clear);
        clickOn(campo).write("BORRAR");
        assertFalse(borrar.isDisabled());
        clickOn(borrar);
        WaitForAsyncUtils.waitForFxEvents();

        assertNull(perfilDAO.obtener(), "Sin perfil");
        assertTrue(compraDAO.buscar("", 0, com.timpact.model.EstadoCompra.COMPRADA).isEmpty(), "Sin compras");
        assertEquals("", lookup("#txtIngreso").queryAs(TextField.class).getText(), "Perfil vacío en pantalla");
    }
}
