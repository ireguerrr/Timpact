package com.timpact.services;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Pruebas de la regla de cambios sin guardar del formulario de Compras.
class EdicionCompraServiceTest {

    private final EdicionCompraService servicio = new EdicionCompraService();
    private final LocalDate dia = LocalDate.of(2026, 11, 1);
    private final Compra original = new Compra("Cojines", 34.5, dia, EstadoCompra.COMPRADA, 8.66, 239, null, 5, 1);

    @Test
    void sinTocarNadaNoHayCambios() {
        assertFalse(servicio.hayCambios(original, "Cojines", "34,5", dia, "", 5, null, null));
        assertFalse(servicio.hayCambios(original, " Cojines ", "34,50", dia, null, 5, null, null), "Espacios y ceros de más no cuentan");
    }

    @Test
    void cualquierCampoDistintoEsUnCambio() {
        assertTrue(servicio.hayCambios(original, "Cojín", "34,5", dia, "", 5, null, null));
        assertTrue(servicio.hayCambios(original, "Cojines", "35", dia, "", 5, null, null));
        assertTrue(servicio.hayCambios(original, "Cojines", "34,5", dia.plusDays(1), "", 5, null, null));
        assertTrue(servicio.hayCambios(original, "Cojines", "34,5", dia, "Para el sofá", 5, null, null));
        assertTrue(servicio.hayCambios(original, "Cojines", "34,5", dia, "", 2, null, null));
        assertTrue(servicio.hayCambios(original, "Cojines", "34,5x", dia, "", 5, null, null), "Un precio mal escrito también es un cambio");
        assertTrue(servicio.hayCambios(original, "Cojines", "34,5", dia, "", 5, 3, null), "Elegir un motivo es un cambio");
        assertTrue(servicio.hayCambios(original, "Cojines", "34,5", dia, "", 5, null, false), "Valorarla también");
        original.setIdMotivo(3);
        assertFalse(servicio.hayCambios(original, "Cojines", "34,5", dia, "", 5, 3, null), "El mismo motivo no es un cambio");
        assertTrue(servicio.hayCambios(original, "Cojines", "34,5", dia, "", 5, null, null), "Quitarlo sí");
        original.setIdMotivo(null);
    }

    @Test
    void unaCompraNuevaTieneCambiosEnCuantoSeEscribeAlgo() {
        assertFalse(servicio.hayCambios(null, "", "", LocalDate.now(), "", 1, null, null));
        assertTrue(servicio.hayCambios(null, "Libro", "", LocalDate.now(), "", 1, null, null));
        assertTrue(servicio.hayCambios(null, "", "", LocalDate.now(), "", 1, 1, null));
        assertTrue(servicio.hayCambios(null, "", "12", LocalDate.now(), "", 1, null, null));
    }
}
