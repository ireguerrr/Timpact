package com.timpact.services;

import com.timpact.model.PerfilLaboral;

import com.timpact.services.HorasPorMesService.Mes;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Gráfica «Horas de trabajo en compras por mes»: los tres meses, la diferencia entre meses cerrados
// (nunca con el mes en curso) y la frase de debajo.
class HorasPorMesServiceTest {

    private final HorasPorMesService servicio = new HorasPorMesService();
    private static final YearMonth NOVIEMBRE = YearMonth.of(2026, 11);

    @Test
    void sonLosTresUltimosMesesYSoloElActualEstaEnCurso() {
        List<Mes> meses = servicio.ultimosMeses(Map.of("2026-10", 30.0), NOVIEMBRE);
        assertEquals(List.of(YearMonth.of(2026, 9), YearMonth.of(2026, 10), NOVIEMBRE),
                meses.stream().map(Mes::mes).toList());
        assertEquals(0.0, meses.get(0).horas(), "Un mes sin compras sale con 0\u00A0h");
        assertEquals(30.0, meses.get(1).horas());
        assertFalse(meses.get(1).enCurso());
        assertTrue(meses.get(2).enCurso());
    }

    @Test
    void entreMesesCerradosLaDiferenciaLlevaSuSigno() {
        Mes septiembre = new Mes(YearMonth.of(2026, 9), 20, false);
        assertEquals("+10\u00A0h respecto a Sep", servicio.diferencia(septiembre, new Mes(YearMonth.of(2026, 10), 30, false)).texto());
        assertEquals(1, servicio.diferencia(septiembre, new Mes(YearMonth.of(2026, 10), 30, false)).signo());
        assertEquals("−3\u00A0h respecto a Sep", servicio.diferencia(septiembre, new Mes(YearMonth.of(2026, 10), 17, false)).texto());
        assertEquals("+2,5\u00A0h respecto a Sep", servicio.diferencia(septiembre, new Mes(YearMonth.of(2026, 10), 22.5, false)).texto());
        assertEquals(-1, servicio.diferencia(septiembre, new Mes(YearMonth.of(2026, 10), 17, false)).signo());
        assertNull(servicio.diferencia(septiembre, new Mes(YearMonth.of(2026, 10), 20, false)), "Iguales: no se enseña");
    }

    // Sin compras en uno de los dos meses no hay nada que comparar
    @Test
    void sinComprasEnUnoDeLosDosNoHayDiferencia() {
        Mes vacio = new Mes(YearMonth.of(2026, 9), 0, false);
        Mes octubre = new Mes(YearMonth.of(2026, 10), 12, false);
        assertNull(servicio.diferencia(vacio, octubre), "El anterior, sin compras");
        assertNull(servicio.diferencia(octubre, new Mes(YearMonth.of(2026, 11), 0, false)), "Este, sin compras");
    }

    // La tarjeta del mes: más gasto es desfavorable (naranja); más horas recuperadas, favorable (verde)
    @Test
    void laTendenciaDiceSiElCambioEsFavorable() {
        HorasPorMesService.Tendencia masGasto = servicio.tendencia(150, 100, false, "sin datos");
        assertEquals("50 % más que en los mismos días del mes anterior", masGasto.texto());
        assertEquals(1, masGasto.signo());
        assertFalse(masGasto.favorable());
        assertTrue(servicio.tendencia(50, 100, false, "sin datos").favorable(), "Menos gasto: favorable");
        assertTrue(servicio.tendencia(150, 100, true, null).favorable(), "Más recuperado: favorable");
        assertFalse(servicio.tendencia(50, 100, true, null).favorable(), "Menos recuperado: desfavorable");
        assertEquals(0, servicio.tendencia(100, 100, false, "sin datos").signo(), "Igual: en gris");
        assertEquals("Sin compras", servicio.tendencia(100, 0, false, "Sin compras").texto(), "Sin nada con qué comparar");
    }

    @Test
    void elTopEsLaCategoriaConMasHorasConSuPorcentajeDelMes() {
        // 20 h en el mes: 9 de Ropa, 5 de Ocio y 6 de otras compras que no vienen en el mapa
        assertEquals("Top: Ropa · 45\u00A0%", servicio.top(Map.of("Ropa", 9.0, "Ocio", 5.0), 20));
    }

    @Test
    void conUnaSolaCategoriaTambienSeEnsena() {
        assertEquals("Top: Hogar · 100\u00A0%", servicio.top(Map.of("Hogar", 7.5), 7.5));
    }

    @Test
    void conUnEmpateGanaLaPrimeraPorOrdenAlfabetico() {
        // siempre la misma, aunque el mapa venga en otro orden: así no cambia al volver a la pantalla
        assertEquals("Top: Ocio · 40\u00A0%", servicio.top(Map.of("Tecnología", 4d, "Ocio", 4d, "Ropa", 2d), 10));
        assertEquals("Top: Ámbar · 50\u00A0%", servicio.top(Map.of("Bici", 2d, "Ámbar", 2d), 4),
                "Orden alfabético del español: la «Á» va con la «A», no después de la «Z»");
    }

    @Test
    void unMesSinComprasNoTieneTop() {
        assertNull(servicio.top(null, 0), "Mes sin compras: sin Top");
        assertNull(servicio.top(Map.of(), 0), "Mes sin compras: sin Top");
    }

    @Test
    void elTopEsCortoParaQueQuepaBajoSuColumna() {
        String top = servicio.top(Map.of("Alimentación", 3.0), 9);
        assertEquals("Top: Alimentación · 33\u00A0%", top);
        assertTrue(top.length() <= 30, "Debe caber en la columna a 1366 × 768 con el 150 %: " + top);
    }

    @Test
    void elMesEnCursoNoSeComparaPorqueEstaAMedias() {
        Mes octubre = new Mes(YearMonth.of(2026, 10), 30, false);
        assertNull(servicio.diferencia(octubre, new Mes(NOVIEMBRE, 2, true)));
    }

    // jornadas de 8 h y semanas de 40 h
    private static final PerfilLaboral PERFIL = new PerfilLaboral(1500, 40, 8);

    @Test
    void laFraseNombraElMesConMasHorasSinJuzgar() {
        List<Mes> meses = servicio.ultimosMeses(Map.of("2026-09", 16.0, "2026-10", 30.4, "2026-11", 5.0), NOVIEMBRE);
        Random azar = new Random(4);
        String anterior = null;
        for (int i = 0; i < 100; i++) {
            String frase = servicio.frase(meses, PERFIL, azar);
            assertTrue(frase.contains("octubre") || frase.startsWith("Octubre"), frase);
            // 30,4 h son 3,8 jornadas: la frase lo dice en días, no en horas
            assertTrue(frase.contains("≈ 3,8 días"), frase);
            // la primera letra, sin contar los signos de apertura («¿Recuerdas…?»)
            char primera = frase.chars().filter(Character::isLetterOrDigit).mapToObj(c -> (char) c).findFirst().orElseThrow();
            assertTrue(Character.isUpperCase(primera) || Character.isDigit(primera), "Empieza en mayúscula: " + frase);
            assertNotEquals(anterior, frase, "La misma frase dos veces seguidas");
            anterior = frase;
        }
        assertEquals("Oct", meses.get(1).nombreCorto());
    }

    @Test
    void losMesesVanSiempreEnTresLetrasSinPunto() {
        String[] esperados = {"Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"};
        for (int m = 1; m <= 12; m++) {
            assertEquals(esperados[m - 1], new Mes(YearMonth.of(2026, m), 0, false).nombreCorto());
        }
    }

    @Test
    void siElMesConMasHorasEsElActualSeDiceQueAunEstaEnCurso() {
        List<Mes> meses = servicio.ultimosMeses(Map.of("2026-11", 12.0), NOVIEMBRE);
        String frase = servicio.frase(meses, PERFIL, new Random(1));
        assertTrue(frase.contains("≈ 1,5 días") && frase.toLowerCase().contains("mes"), frase);
        assertFalse(frase.contains("noviembre"), "No se nombra como si hubiera terminado: " + frase);
    }

    // Por debajo de una jornada, horas y minutos; 40 h son una semana de 40 h
    @Test
    void laFraseUsaLaUnidadDeSuTamano() {
        String corta = servicio.frase(servicio.ultimosMeses(Map.of("2026-10", 7.5), NOVIEMBRE), PERFIL, new Random(2));
        assertTrue(corta.contains("7\u00A0h\u00A030\u00A0min"), corta);
        String semana = servicio.frase(servicio.ultimosMeses(Map.of("2026-11", 40.0), NOVIEMBRE), PERFIL, new Random(2));
        assertTrue(semana.contains("≈ 1 semana"), semana);
        assertFalse(semana.contains("40\u00A0h"), semana);
    }

    @Test
    void sinComprasLaFraseLoDice() {
        assertEquals("Aún no hay compras en estos meses.", servicio.frase(servicio.ultimosMeses(Map.of(), NOVIEMBRE), PERFIL, new Random(1)));
    }
}
