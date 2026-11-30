package com.timpact.services;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

// Pruebas de los totales en euros y horas de los resúmenes (Compras, Deseos).
// No usan la base de datos: las compras se crean en memoria.
class ResumenServiceTest {

    private final ResumenService resumen = new ResumenService();
    private static final YearMonth NOVIEMBRE = YearMonth.of(2026, 11);

    private static Compra compra(double precio, long minutos, LocalDate fecha) {
        return new Compra("Producto", precio, fecha, EstadoCompra.COMPRADA, 10, minutos, null, 1, 1);
    }

    @Test
    void totalMinutosSumaTodaLaLista() {
        List<Compra> lista = List.of(compra(10, 60, NOVIEMBRE.atDay(1)), compra(5, 30, NOVIEMBRE.atDay(2)));
        assertEquals(90, resumen.totalMinutos(lista));
    }

    @Test
    void totalMinutosDeListaVaciaEsCero() {
        assertEquals(0, resumen.totalMinutos(List.of()));
    }

    @Test
    void totalEurosSumaLosPrecios() {
        List<Compra> lista = List.of(compra(89.99, 1, NOVIEMBRE.atDay(1)), compra(35.00, 1, NOVIEMBRE.atDay(2)));
        assertEquals(124.99, resumen.totalEuros(lista), 0.0001);
    }

    @Test
    void totalEurosNoArrastraErroresDeDecimales() {
        // Con double: 0,1 + 0,2 = 0,30000000000000004
        List<Compra> lista = List.of(compra(0.10, 1, NOVIEMBRE.atDay(1)), compra(0.20, 1, NOVIEMBRE.atDay(1)));
        assertEquals(0.30, resumen.totalEuros(lista));
        // 10 x 0,01 € = 0,10 € exactos
        List<Compra> centimos = Collections.nCopies(10, compra(0.01, 1, NOVIEMBRE.atDay(1)));
        assertEquals(0.10, resumen.totalEuros(centimos));
    }

    @Test
    void totalEurosDeListaVaciaEsCero() {
        assertEquals(0, resumen.totalEuros(List.of()));
    }
}
