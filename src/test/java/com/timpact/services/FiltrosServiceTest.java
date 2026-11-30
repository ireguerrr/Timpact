package com.timpact.services;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Chips de filtro de Compras: los que caben en una fila, el resto en «Más», y «Todas» y la elegida siempre a la vista.
class FiltrosServiceTest {

    private final FiltrosService servicio = new FiltrosService();

    @Test
    void siCabenTodosSeVenTodos() {
        assertEquals(List.of(0, 1, 2), servicio.visibles(new double[]{60, 80, 70}, 8, 70, 400, -1));
    }

    @Test
    void conVeinticincoCategoriasSeVenLasQueCabenYElRestoVaEnMas() {
        double[] anchos = new double[26];                  // «Todas» y 25 categorías de 90 px
        java.util.Arrays.fill(anchos, 90);
        List<Integer> visibles = servicio.visibles(anchos, 8, 70, 800, -1);
        // 7 chips: 7 × 90 + 6 × 8 = 678, más 8 + 70 de «Más» = 756 ≤ 800; con 8 serían 854
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6), visibles);
    }

    @Test
    void laCategoriaElegidaSeVeSiempre() {
        double[] anchos = new double[26];
        java.util.Arrays.fill(anchos, 90);
        List<Integer> visibles = servicio.visibles(anchos, 8, 70, 800, 20);
        assertTrue(visibles.contains(20), "La elegida, a la vista: " + visibles);
        assertEquals(0, visibles.get(0), "«Todas», siempre la primera");
        assertEquals(7, visibles.size(), "Ocupa el sitio de otra, no se añade una más");
    }
}
