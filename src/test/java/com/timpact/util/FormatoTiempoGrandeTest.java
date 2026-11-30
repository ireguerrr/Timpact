package com.timpact.util;

import com.timpact.model.PerfilLaboral;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Pruebas de Formato.tiempoGrande, la equivalencia que va debajo de las horas: cada tramo (h/min,
// días, semanas, meses y años), sus límites exactos, el singular, el «,0» que no se escribe y el caso sin perfil.
// Perfil de 40 h por semana y 8 h por día: jornada = 480 min, semana = 2400 min,
// mes = 2400 × 4,33 = 10 392 min y año = 12 meses = 124 704 min.
class FormatoTiempoGrandeTest {

    private final PerfilLaboral perfil = new PerfilLaboral(1500, 40, 8);

    @ParameterizedTest(name = "{0} min -> {1}")
    @CsvSource(delimiter = '|', value = {
        // menos de una jornada: horas y minutos
        "0      | 0\u00A0min",
        "479    | 7\u00A0h\u00A059\u00A0min",
        // desde una jornada: días
        "480    | ≈ 1 día de trabajo",
        "720    | ≈ 1,5 días de trabajo",
        "2399   | ≈ 5 días de trabajo",
        // desde una semana
        "2400   | ≈ 1 semana de trabajo",
        "3600   | ≈ 1,5 semanas de trabajo",
        "10391  | ≈ 4,3 semanas de trabajo",
        // desde un mes (unas 173 horas)
        "10392  | ≈ 1 mes de trabajo",
        "20784  | ≈ 2 meses de trabajo",
        "124703 | ≈ 12 meses de trabajo",
        // desde 12 meses
        "124704 | ≈ 1 año de trabajo",
        "187056 | ≈ 1,5 años de trabajo",
        "249408 | ≈ 2 años de trabajo"
    })
    void cadaTramoUsaSuUnidad(long minutos, String esperado) {
        assertEquals(esperado, Formato.tiempoGrande(minutos, perfil));
    }

    @Test
    void redondeaAUnDecimalSinEscribirElCero() {
        assertEquals("≈ 1,1 días de trabajo", Formato.tiempoGrande(504, perfil));   // 1,05 días: se redondea hacia arriba
        assertEquals("≈ 3 días de trabajo", Formato.tiempoGrande(1440, perfil));    // 3,0 -> «3», sin «,0»
    }

    @Test
    void siRedondeadoSale1VaEnSingular() {
        assertEquals("≈ 1 día de trabajo", Formato.tiempoGrande(500, perfil));      // 1,04 días -> «1 día»
        assertEquals("≈ 1 semana de trabajo", Formato.tiempoGrande(2460, perfil));  // 1,03 semanas
    }

    @Test
    void sinPerfilSiempreEnHorasYMinutos() {
        assertEquals("83\u00A0h\u00A020\u00A0min", Formato.tiempoGrande(5000, null));
        assertFalse(Formato.esTiempoGrande(5000, null));
    }

    // Los límites de cada unidad en la versión de filas y frases: un minuto antes, la unidad de abajo;
    // justo en el límite, «≈ 1» de la siguiente. Nunca «≈ 0»
    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "479; 7\u00A0h\u00A059\u00A0min",
        "480; ≈ 1 día",
        "2399; ≈ 5 días",
        "2400; ≈ 1 semana",
        "10391; ≈ 4,3 semanas",
        "10392; ≈ 1 mes",
        "124703; ≈ 12 meses",
        "124704; ≈ 1 año"})
    void laVersionCortaCambiaDeUnidadJustoEnCadaLimite(long minutos, String esperado) {
        assertEquals(esperado, Formato.tiempoGrandeCorto(minutos, perfil));
        assertFalse(Formato.tiempoGrandeCorto(minutos, perfil).startsWith("≈ 0"));
    }

    @Test
    void laVersionCortaNoDiceDeTrabajo() {
        assertEquals("≈ 1,5 días", Formato.tiempoGrandeCorto(720, perfil));
        assertEquals("7\u00A0h\u00A059\u00A0min", Formato.tiempoGrandeCorto(479, perfil));
    }

    @Test
    void esTiempoGrandeEmpiezaJustoEnLaJornada() {
        assertFalse(Formato.esTiempoGrande(479, perfil));
        assertTrue(Formato.esTiempoGrande(480, perfil));
    }

    // La equivalencia de la Calculadora, Deseos y Estadísticas: la unidad según el tamaño del tiempo
    @ParameterizedTest(name = "{0} min -> {1}")
    @CsvSource(delimiter = '|', value = {
        "1      | menos de 1 hora de trabajo",
        "21     | menos de 1 hora de trabajo",
        "59     | menos de 1 hora de trabajo",
        "60     | ≈ 1 hora de trabajo",
        "90     | ≈ 1,5 horas de trabajo",
        "240    | ≈ 4 horas de trabajo",
        "479    | ≈ 8 horas de trabajo",          // 7,98 h: aún no es una jornada
        "480    | ≈ 1 día de trabajo",            // una jornada
        "960    | ≈ 2 días de trabajo",
        "2399   | ≈ 5 días de trabajo",
        "2400   | ≈ 1 semana de trabajo",         // una semana
        "2880   | ≈ 1,2 semanas de trabajo",      // 6 jornadas, con semanas de 5
        "10392  | ≈ 1 mes de trabajo",
        "124704 | ≈ 1 año de trabajo"
    })
    void laEquivalenciaUsaLaUnidadDeSuTamano(long minutos, String esperado) {
        assertEquals(esperado, Formato.enTrabajo(minutos, perfil));
    }

    @Test
    void seisDiasConUnaSemanaDeSeisSonDiasYNoSemanas() {
        PerfilLaboral seisDias = new PerfilLaboral(1500, 48, 8);         // semana = 2880 min
        assertEquals("≈ 5,5 días de trabajo", Formato.enTrabajo(2640, seisDias));
        assertEquals("≈ 6 días de trabajo", Formato.enTrabajo(2879, seisDias));       // 5,998: aún son días
        assertEquals("≈ 1 semana de trabajo", Formato.enTrabajo(2880, seisDias));
    }

    @Test
    void laEquivalenciaNuncaDiceCero() {
        PerfilLaboral[] perfiles = {perfil, new PerfilLaboral(800, 20, 4), new PerfilLaboral(3000, 60, 12)};
        for (PerfilLaboral p : perfiles) {
            for (long minutos = 1; minutos <= 300_000; minutos += minutos < 3000 ? 1 : 97) {
                String texto = Formato.enTrabajo(minutos, p);
                assertFalse(texto.matches(".*(^|\\s)0([,\\s]|$).*"), minutos + " min: «" + texto + "»");
            }
        }
        assertNull(Formato.enTrabajo(480, null), "Sin perfil no se puede calcular");
    }

    @Test
    void laVersionCortaDeLaGraficaNoDiceDeTrabajo() {
        assertEquals("menos de 1 hora", Formato.enTrabajoCorto(30, perfil));
        assertEquals("≈ 4,5 días", Formato.enTrabajoCorto(2160, perfil));
        assertEquals("≈ 1,3 semanas", Formato.enTrabajoCorto(3744, new PerfilLaboral(1500, 48, 8)));
    }

    @Test
    void lasHorasLlevanPuntoDeMiles() {
        assertEquals("57.737\u00A0h\u00A012\u00A0min", Formato.tiempo(57_737 * 60 + 12));
        assertEquals("10\u00A0h\u00A023\u00A0min", Formato.tiempo(623));
    }

    @Test
    void usaLasHorasDelPerfil() {
        PerfilLaboral mediaJornada = new PerfilLaboral(800, 20, 4);   // jornada de 240 min
        assertEquals("≈ 1 día de trabajo", Formato.tiempoGrande(240, mediaJornada));
        assertEquals("≈ 1 semana de trabajo", Formato.tiempoGrande(1200, mediaJornada));
    }
}
