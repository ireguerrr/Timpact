package com.timpact.services;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

// Letra base por escalones según el ancho de la ventana: 14, 15, 16 o 17 px.
class EscalaTextoServiceTest {

    private final EscalaTextoService escala = new EscalaTextoService();

    @ParameterizedTest(name = "{0} px de ancho -> {1} px")
    @CsvSource({"800, 14", "1366, 14", "1439, 14", "1440, 15", "1536, 15", "1799, 15",
                "1800, 16", "1920, 16", "2299, 16", "2300, 17", "2560, 17", "3840, 17"})
    void cadaAnchoUsaSuEscalon(double ancho, double esperado) {
        assertEquals(esperado, escala.tamanoBase(ancho));
    }

    @Test
    void elFactorEsRespectoAlTamanoDelDiseno() {
        assertEquals(1.0, escala.factor(14), 1e-9);
        assertEquals(1.5, escala.factor(21), 1e-9);
    }
}
