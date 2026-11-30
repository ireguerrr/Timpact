package com.timpact.services;

import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import com.timpact.util.Validador;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Pruebas unitarias de las reglas de negocio de Timpact (RN-01, RN-02 y RN-05).
// No usan la base de datos ni la interfaz: solo comprueban las fórmulas.
class CalculadoraServiceTest {

    private final CalculadoraService calc = new CalculadoraService();

    // RN-01: valor de la hora
    @Test
    void valorHoraConSueldoYJornadaNormales() {
        // 1500 / (40 x 4,33) = 8,66 €/h
        assertEquals(8.66, calc.valorHora(1500, 40), 0.01);
    }

    @Test
    void valorHoraConDatosNoValidosLanzaError() {
        assertThrows(IllegalArgumentException.class, () -> calc.valorHora(0, 40));
        assertThrows(IllegalArgumentException.class, () -> calc.valorHora(1500, 0));
        assertThrows(IllegalArgumentException.class, () -> calc.valorHora(-100, 40));
    }

    // RN-02: minutos de trabajo
    @Test
    void unPrecioSeConvierteEnMinutosDeTrabajo() {
        double vh = calc.valorHora(1500, 40);
        assertEquals(623, calc.minutosDeTrabajo(89.99, vh));     // 10 h 23 min
        assertEquals(242, calc.minutosDeTrabajo(35.00, vh));     // 4 h 2 min
    }

    @Test
    void unPrecioMuyPequenoCuestaComoMinimoUnMinuto() {
        double vh = calc.valorHora(1500, 40);                    // 8,66 €/h
        assertEquals(1, calc.minutosDeTrabajo(0.01, vh));        // sin el mínimo saldría 0
        assertEquals(1, calc.minutosDeTrabajo(0.05, vh));
        assertEquals(1, calc.minutosDeTrabajo(100, calc.valorHora(Validador.INGRESO_MAX, 1)));   // hora muy cara
        assertEquals(7, calc.minutosDeTrabajo(0.99, vh));        // a partir de 1 min, redondeo normal
    }

    @Test
    void minutosDeTrabajoConPrecioNoValidoLanzaError() {
        assertThrows(IllegalArgumentException.class, () -> calc.minutosDeTrabajo(0, 8.66));
        assertThrows(IllegalArgumentException.class, () -> calc.minutosDeTrabajo(-5, 8.66));
    }

    @Test
    void unProductoDe623MinutosEsElSeisPorCientoDelMes() {
        // 623 min de un mes de 40 x 4,33 h = 6 %
        assertEquals(6.0, calc.porcentajeDelMes(623, 40), 0.1);
    }

    @Test
    void laEtiquetaDelPorcentajeNuncaDiceCeroYNoSeRecortaConCifrasEnormes() {
        assertEquals("Menos del 1 % de tu mes laboral", calc.textoPorcentajeDelMes(0.4));
        assertEquals("1 % de tu mes laboral", calc.textoPorcentajeDelMes(1));
        assertEquals("6 % de tu mes laboral", calc.textoPorcentajeDelMes(6.2));
        assertEquals("5.773 % de tu mes laboral", calc.textoPorcentajeDelMes(5773.4));
    }

    @Test
    void porcentajeDelMesPuedePasarDe100() {
        // 2 meses de trabajo = 200 %: no se corta en 100, para que cuadre con los días
        long dosMeses = Math.round(40 * PerfilLaboral.SEMANAS_POR_MES * 60 * 2);
        assertEquals(200, calc.porcentajeDelMes(dosMeses, 40), 0.1);
    }

    // RN-05: jornada coherente
    @Test
    void lasHorasDiariasTienenQueEncajarConLasSemanales() {
        assertNull(calc.errorJornada(40, 8));                // 5 días de 8 h
        assertNull(calc.errorJornada(56, 8));                // 7 días de 8 h: justo el límite
        assertNotNull(calc.errorJornada(10, 24));            // más horas en un día que en la semana
        assertNotNull(calc.errorJornada(80, 1));             // 7 x 1 h no llega a 80 h
    }

    @Test
    void elMotivoSeGuardaAlComprarOAlDesearYSeOlvidaAlDescartar() {
        assertEquals(3, calc.motivoAGuardar(EstadoCompra.COMPRADA, 3));
        assertEquals(3, calc.motivoAGuardar(EstadoCompra.DESEADA, 3));
        assertNull(calc.motivoAGuardar(EstadoCompra.DESCARTADA, 3));
        assertNull(calc.motivoAGuardar(EstadoCompra.COMPRADA, null), "Sin motivo elegido, ninguno");
    }

    @Test
    void elBotonDescartarEnsenaLaRecompensa() {
        assertEquals("Descartar · +10\u00A0h\u00A023\u00A0min", calc.textoDescartar(623L));
        assertEquals("Descartar · +45\u00A0min", calc.textoDescartar(45L));
        assertEquals("Descartar", calc.textoDescartar(null));
    }

    @Test
    void elDialogoDePerfilExplicaLaFormulaConLosDatosDelPerfil() {
        assertEquals("Ingreso mensual ÷ (Horas semanales × 4,33)\n"
                   + "1500\u00A0€ ÷ (40 × 4,33) = 8,66\u00A0€/h\n\n"
                   + "Usamos 4,33 porque es la media de semanas que tiene un mes.",
                calc.explicacionValorHora(new PerfilLaboral(1500, 40, 8)));
    }

    @Test
    void laFraseDelMesDiceLasHorasDelMesSinErratas() {
        // 40 h × 4,33 = 173,2 -> 173 horas
        assertEquals("Este producto supone 10\u00A0h\u00A023\u00A0min de tus 173 horas de trabajo al mes, aproximadamente.",
                calc.textoParteDelMes(623, 40));
    }

    @Test
    void conImportesMuyAltosLosMinutosSonExactosYCabenEnUnLong() {
        // 1500 € al mes y 40 h a la semana: 8,66 €/h
        double vh = calc.valorHora(1500, 40);
        assertEquals(Math.round(1_234_567.89 / vh * 60), calc.minutosDeTrabajo(1_234_567.89, vh));
        long maximo = calc.minutosDeTrabajo(99_999_999.99, vh);
        assertEquals(Math.round(99_999_999.99 / vh * 60), maximo);
        assertTrue(maximo > 690_000_000L, "Unos 693 millones de minutos: " + maximo);
        // el peor caso: 100 M € con la hora más barata posible (1 € al mes y 168 h a la semana)
        long peor = calc.minutosDeTrabajo(Validador.PRECIO_MAXIMO, calc.valorHora(Validador.INGRESO_MIN, Validador.HORAS_SEMANA_MAX));
        assertTrue(peor > Integer.MAX_VALUE, "Más de lo que cabe en un int: por eso los minutos son long");
        assertThrows(IllegalArgumentException.class, () -> calc.minutosDeTrabajo(100_000_000.01, vh));
    }

    @Test
    void conMasDeDiezMilEurosSeSugiereTomarseTiempo() {
        assertFalse(calc.esCompraGrande(10_000));
        assertTrue(calc.esCompraGrande(10_000.01));
        assertEquals("Es una compra grande: tómate tu tiempo para decidir.", CalculadoraService.TEXTO_COMPRA_GRANDE);
    }
}
