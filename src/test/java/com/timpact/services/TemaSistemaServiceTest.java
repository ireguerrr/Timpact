package com.timpact.services;

import com.timpact.model.ModoTema;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Pruebas de la lectura del tema de Windows. No leen el registro real:
// se comprueba cómo se interpreta la salida de «reg query» y cómo se decide el tema.
class TemaSistemaServiceTest {

    private final TemaSistemaService tema = new TemaSistemaService();

    private static String salida(String valor) {
        return "\r\nHKEY_CURRENT_USER\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize\r\n"
             + "    AppsUseLightTheme    REG_DWORD    " + valor + "\r\n\r\n";
    }

    @Test
    void ceroEsModoOscuro() {
        assertTrue(tema.interpretar(salida("0x0")));
    }

    @Test
    void unoEsModoClaro() {
        assertFalse(tema.interpretar(salida("0x1")));
    }

    @Test
    void sinPoderLeerloSeUsaElClaro() {
        assertFalse(tema.interpretar(null));
        assertFalse(tema.interpretar(""));
        assertFalse(tema.interpretar("ERROR: El sistema no pudo encontrar la clave o el valor del Registro especificado."));
        assertFalse(tema.interpretar("    OtroValor    REG_DWORD    0x0"));       // otro valor del registro
    }

    @Test
    void enAutomaticoMandaWindows() {
        assertTrue(tema.decidirOscuro(ModoTema.AUTOMATICO, true));
        assertFalse(tema.decidirOscuro(ModoTema.AUTOMATICO, false));
    }

    @Test
    void claroUOscuroMandanSobreWindows() {
        assertFalse(tema.decidirOscuro(ModoTema.CLARO, true));      // eligió claro aunque Windows esté en oscuro
        assertTrue(tema.decidirOscuro(ModoTema.OSCURO, false));     // eligió oscuro aunque Windows esté en claro
    }

    @Test
    void sinNadaGuardadoElModoEsAutomatico() {
        assertEquals(ModoTema.AUTOMATICO, tema.leerModo(null));
    }

    @Test
    void seLeeElModoGuardado() {
        assertEquals(ModoTema.CLARO, tema.leerModo("CLARO"));
        assertEquals(ModoTema.OSCURO, tema.leerModo("OSCURO"));
        assertEquals(ModoTema.AUTOMATICO, tema.leerModo("AUTOMATICO"));
    }

    @Test
    void unValorDesconocidoVuelveAAutomatico() {
        assertEquals(ModoTema.AUTOMATICO, tema.leerModo("true"));    // un valor que no es ningún modo
        assertEquals(ModoTema.AUTOMATICO, tema.leerModo(""));
    }
}
