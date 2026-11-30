package com.timpact.services;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// «¿Valió la pena?»: se pregunta por compras de entre 7 y 30 días y «Ahora no» dura hasta mañana.
class ValoracionServiceTest {

    private final ValoracionService servicio = new ValoracionService();
    private final LocalDate hoy = LocalDate.of(2026, 11, 27);

    @Test
    void sePreguntaPorLasComprasDeEntre7Y30Dias() {
        assertEquals(LocalDate.of(2026, 10, 28), servicio.desde(hoy));
        assertEquals(LocalDate.of(2026, 11, 20), servicio.hasta(hoy));
    }

    @Test
    void ahoraNoEsperaHastaElDiaSiguiente() {
        assertTrue(servicio.sePuedePreguntar(null, hoy), "Si nunca se ha dicho «Ahora no», se pregunta");
        assertFalse(servicio.sePuedePreguntar(hoy, hoy), "El mismo día, no");
        assertTrue(servicio.sePuedePreguntar(hoy.minusDays(1), hoy), "Al día siguiente, sí");
    }

    @Test
    void laPreguntaLlevaElNombreDelProducto() {
        assertEquals("¿Volverías a comprar «Auriculares»?", servicio.pregunta("Auriculares"));
    }
}
