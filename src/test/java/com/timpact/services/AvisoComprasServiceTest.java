package com.timpact.services;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Aviso de Compras para valorar: sale con 3 compras sin valorar o más, se aparta 7 días con «Ahora no»
// y nunca a la vez que la pregunta de una compra concreta. No habla de categorías: toda compra tiene una.
class AvisoComprasServiceTest {

    private final AvisoComprasService aviso = new AvisoComprasService();
    private final LocalDate hoy = LocalDate.of(2026, 11, 27);

    @Test
    void saleATresComprasSinValorarNoAntes() {
        assertNull(aviso.aviso(2, null, hoy, false), "2 sin valorar, aún no");
        assertNotNull(aviso.aviso(3, null, hoy, false), "3 sin valorar ya avisan");
    }

    @Test
    void laFraseYSuBoton() {
        assertEquals("Tienes 7 compras sin valorar. Si respondes «¿Volverías a comprarlo?», "
                   + "Estadísticas te enseña cuáles te compensaron.", aviso.aviso(7, null, hoy, false));
        assertEquals("Valorar ahora", AvisoComprasService.BOTON);
        assertFalse(aviso.aviso(7, null, hoy, false).toLowerCase().contains("categoría"), "No habla de categorías");
    }

    @Test
    void conAhoraNoSeApartaSieteDias() {
        assertNull(aviso.aviso(8, hoy, hoy, false), "El mismo día, no");
        assertNull(aviso.aviso(8, hoy.minusDays(6), hoy, false), "A los 6 días, tampoco");
        assertNotNull(aviso.aviso(8, hoy.minusDays(7), hoy, false), "A los 7 días vuelve");
    }

    @Test
    void laPreguntaDeValorarVaPrimero() {
        assertNull(aviso.aviso(9, null, hoy, true), "Una sola caja a la vez");
    }

    @Test
    void elTextoConcuerdaEnSingularYPlural() {
        assertTrue(aviso.texto(1).startsWith("Tienes 1 compra sin valorar."));
        assertTrue(aviso.texto(3).startsWith("Tienes 3 compras sin valorar."));
    }

    @Test
    void soloCuentanLasComprasSinValorarDeSieteDiasOMas() {
        assertEquals(hoy.minusDays(7), aviso.valorablesHasta(hoy));
        Compra vieja = compra(hoy.minusDays(10), null);
        Compra justa = compra(hoy.minusDays(7), null);
        Compra reciente = compra(hoy.minusDays(2), null);
        Compra valorada = compra(hoy.minusDays(20), true);
        assertEquals(List.of(vieja, justa), aviso.sinValorar(List.of(vieja, justa, reciente, valorada), hoy));
    }

    private static Compra compra(LocalDate fecha, Boolean volveria) {
        Compra c = new Compra("Compra", 10, fecha, EstadoCompra.COMPRADA, 10, 60, null, 1, 1);
        c.setVolveria(volveria);
        return c;
    }
}
