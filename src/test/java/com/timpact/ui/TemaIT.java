package com.timpact.ui;

import com.timpact.model.ModoTema;
import com.timpact.services.TemaSistemaService;
import com.timpact.util.Tema;
import java.util.concurrent.TimeUnit;
import java.util.prefs.Preferences;
import javafx.scene.Scene;
import javafx.scene.control.MenuButton;
import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Botón de tema: Automático (por defecto), Claro u Oscuro. La elección se guarda con Preferences
// (en un nodo de pruebas, nunca en el real: ver PruebaInterfaz).
class TemaIT extends PruebaInterfaz {

    @Test
    void porDefectoElTemaEsAutomatico() {
        assertEquals("Automático", boton().getText());
        assertEquals(ModoTema.AUTOMATICO, Tema.modo());
    }

    @Test
    void elegirOscuroCambiaElCssYSeGuarda() {
        elegir("Oscuro");

        assertTrue(hoja().endsWith("tema-oscuro.css"), "Debería estar puesto el tema oscuro");
        assertEquals("Oscuro", boton().getText());
        assertEquals("OSCURO", Preferences.userRoot().node(NODO_PREFERENCIAS).get("modoTema", null));

        elegir("Claro");
        assertTrue(hoja().endsWith("tema-claro.css"), "Debería volver al tema claro");
        assertEquals(ModoTema.CLARO, Tema.modo());
    }

    @Test
    void volverAAutomaticoSigueAlTemaDeWindows() throws Exception {
        elegir("Oscuro");
        elegir("Automático (como Windows)");

        // El registro se lee en otro hilo: se espera a que se aplique el tema de Windows
        String esperado = new TemaSistemaService().windowsEnOscuro() ? "tema-oscuro.css" : "tema-claro.css";
        WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> hoja().endsWith(esperado));
        assertEquals("Automático", boton().getText());
        assertEquals(ModoTema.AUTOMATICO, Tema.modo());
    }

    private void elegir(String opcion) {
        clickOn("#btnTema");
        clickOn(opcion);
        WaitForAsyncUtils.waitForFxEvents();
    }

    private MenuButton boton() {
        return lookup("#btnTema").queryAs(MenuButton.class);
    }

    // Segunda hoja de estilos de la escena: la del tema (la primera es base.css)
    private String hoja() {
        Scene escena = boton().getScene();
        return escena.getStylesheets().get(1);
    }
}
