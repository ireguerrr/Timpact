package com.timpact.services;

import com.timpact.services.CategoriasGraficoService.Porcion;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Gráfico de categorías: hasta 6 sectores, las más pequeñas juntas en «Otras», un color por orden y su %.
class CategoriasGraficoServiceTest {

    private final CategoriasGraficoService servicio = new CategoriasGraficoService();

    @Test
    void conSeisOMenosSeVenTodasConSuColorYSuPorcentaje() {
        Map<String, Double> horas = new LinkedHashMap<>();
        horas.put("Otros", 27.0);
        horas.put("Ropa", 13.5);
        horas.put("Ocio", 6.0);
        List<Porcion> porciones = servicio.porciones(horas);
        assertEquals(3, porciones.size());
        assertEquals(new Porcion("Otros", 27.0, 1, 58, false), porciones.get(0));
        assertEquals(2, porciones.get(1).serie());
        assertEquals("27 h · 58\u00A0%", servicio.cifraLeyenda(porciones.get(0), "27 h"));
    }

    // El gráfico suma todo el historial: la línea lo dice, con una compra y con varias (dato suelto, sin punto)
    @Test
    void elAlcanceDiceQueEsTodoElHistorial() {
        assertEquals("Incluye la única compra de tu historial", servicio.alcance(1));
        assertEquals("Incluye las 12 compras de todo tu historial", servicio.alcance(12));
        assertFalse(servicio.alcance(12).endsWith("."));
    }

    @Test
    void conMasDeSeisLasMasPequenasVanEnOtras() {
        Map<String, Double> horas = new LinkedHashMap<>();
        for (int i = 1; i <= 9; i++) horas.put("Categoría " + i, 10.0 - i);     // 9, 8, 7... 1
        List<Porcion> porciones = servicio.porciones(horas);
        assertEquals(CategoriasGraficoService.MAXIMO_PORCIONES, porciones.size());
        Porcion otras = porciones.get(5);
        assertTrue(otras.otras());
        assertEquals("Otras", otras.nombre());
        assertEquals(4 + 3 + 2 + 1, otras.horas(), 0.001);
        assertEquals(CategoriasGraficoService.SERIE_OTRAS, otras.serie());
        assertFalse(porciones.get(4).otras());
    }

    @Test
    void unaCategoriaMuyPequenaNoSaleConCeroPorCiento() {
        Map<String, Double> horas = new LinkedHashMap<>();
        horas.put("Casa", 1000.0);
        horas.put("Café", 0.5);
        assertEquals(1, servicio.porciones(horas).get(1).porcentaje());
    }
}
