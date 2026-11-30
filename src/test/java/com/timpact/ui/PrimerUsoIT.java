package com.timpact.ui;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Prueba de interfaz: primer uso de la aplicación (base de datos vacía, sin perfil).
class PrimerUsoIT extends PruebaInterfaz {

    @Test
    void sinPerfilSeAbrePerfilYAlGuardarSeVeElValorDeLaHora() throws Exception {
        // RN-04: sin perfil, la aplicación abre directamente la pantalla Perfil
        assertNull(perfilDAO.obtener());
        assertTrue(visible("txtIngreso"), "Debería verse el formulario de Perfil");
        assertTrue(lookup("#btnPerfil").query().getStyleClass().contains("activo"),
                   "En el menú debería estar marcada la pantalla Perfil");

        // Sin perfil, «¿Cómo se calcula?» aún no se puede usar
        assertTrue(lookup("#btnComoSeCalcula").query().isDisabled());

        // Rellenar 1500 / 40 / 8 y guardar
        escribirEn("txtIngreso", "1500");
        escribirEn("txtHorasSemana", "40");
        escribirEn("txtHorasDia", "8");
        clickOn("Guardar perfil");

        // Valor de la hora: 1500 / (40 x 4,33) = 8,66 €/h
        assertEquals("8,66\u00A0€", texto("lblValorHora"));
        assertFalse(lookup("#btnComoSeCalcula").query().isDisabled(), "Con perfil ya se puede ver la fórmula");
        assertTrue(visible("avisoTexto"), "Debería verse el aviso «Perfil guardado.»");
        assertEquals("Perfil guardado.", texto("avisoTexto"));

        // Y queda guardado en la base de datos
        assertNotNull(perfilDAO.obtener());
        assertEquals(1500, perfilDAO.obtener().getIngresoMensual(), 0.001);
    }
}
