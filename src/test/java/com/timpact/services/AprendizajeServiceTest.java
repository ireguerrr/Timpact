package com.timpact.services;

import com.timpact.model.PerfilLaboral;
import com.timpact.model.Valoraciones;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// «Lo que aprendes de tus compras»: umbrales de 3 datos, porcentajes y frases.
class AprendizajeServiceTest {

    private final AprendizajeService servicio = new AprendizajeService();

    @Test
    void conMenosDeTresDecisionesNoHayPorcentajeDeDescartes() {
        assertNull(servicio.porcentajeDescartados(1, 1));
        assertNull(servicio.porcentajeDescartados(0, 0));
        assertEquals(33, servicio.porcentajeDescartados(2, 1), "1 de 3 = 33 %");
        assertEquals(100, servicio.porcentajeDescartados(0, 3));
        assertEquals(0, servicio.porcentajeDescartados(5, 0));
    }

    @Test
    void laTarjetaDeMotivosNecesitaTresComprasConMotivo() {
        assertFalse(servicio.hayMotivosSuficientes(2));
        assertTrue(servicio.hayMotivosSuficientes(3));
    }

    @Test
    void elMotivoPrincipalEsElDeMasHoras() {
        Map<String, Long> minutos = new java.util.LinkedHashMap<>();
        minutos.put("Me apetece", 120L);
        minutos.put("Para animarme", 300L);
        minutos.put("Navidad", 300L);
        assertEquals("Para animarme", servicio.motivoPrincipal(minutos), "En un empate, el primero");
        assertNull(servicio.motivoPrincipal(Map.of()), "Sin motivos, ninguno");
    }

    // «¿Valió la pena?» en dos columnas: los dos porcentajes suman siempre 100 (método del mayor resto)
    @Test
    void elRepartoDeLasValoradasSumaSiempre100() {
        assertArrayEquals(new int[] {33, 67}, AprendizajeService.porcentajesMayorResto(1, 2), "1 de 3 y 2 de 3: 33 + 67, no 33 + 66");
        assertArrayEquals(new int[] {67, 33}, AprendizajeService.porcentajesMayorResto(2, 1));
        assertArrayEquals(new int[] {0, 100}, AprendizajeService.porcentajesMayorResto(0, 4), "0 %");
        assertArrayEquals(new int[] {100, 0}, AprendizajeService.porcentajesMayorResto(5, 0), "100 %");
        assertArrayEquals(new int[] {100, 0}, AprendizajeService.porcentajesMayorResto(1, 0), "Una sola valorada");
        assertArrayEquals(new int[] {0, 0}, AprendizajeService.porcentajesMayorResto(0, 0), "Ninguna: todo 0");
        assertArrayEquals(new int[] {34, 33, 33}, AprendizajeService.porcentajesMayorResto(1, 1, 1), "El punto que falta, al primero");
        assertArrayEquals(new int[] {14, 29, 57}, AprendizajeService.porcentajesMayorResto(1, 2, 4));   // 14,3 + 28,6 + 57,1
        for (int si = 0; si <= 20; si++) {
            for (int no = 0; no <= 20; no++) {
                if (si + no == 0) continue;
                int[] p = AprendizajeService.porcentajesMayorResto(si, no);
                assertEquals(100, p[0] + p[1], si + " sí y " + no + " no");
            }
        }
    }

    @Test
    void conMenosDeTresValoradasLaTarjetaEnsenaSuEstadoVacio() {
        assertNull(servicio.porcentajesValoradas(Valoraciones.NINGUNA), "Sin ninguna valorada");
        assertNull(servicio.porcentajesValoradas(new Valoraciones(1, 0, 0)), "Con una sola valorada, aún no");
        assertNull(servicio.porcentajesValoradas(new Valoraciones(1, 1, 60)));
        assertArrayEquals(new int[] {67, 33}, servicio.porcentajesValoradas(new Valoraciones(2, 1, 60)));
        assertArrayEquals(new int[] {0, 100}, servicio.porcentajesValoradas(new Valoraciones(0, 3, 60)));
    }

    // «Por qué compras»: como mucho 5 motivos, de más a menos horas, y el resto juntos en «Otros»
    @Test
    void porQueComprasEnsenaCincoMotivosYElRestoEnOtros() {
        Map<String, Long> minutos = new java.util.LinkedHashMap<>();
        minutos.put("Me apetece", 100L);
        minutos.put("Lo necesito", 600L);
        minutos.put("Es un regalo", 300L);
        minutos.put("Para animarme", 200L);
        minutos.put("Por aburrimiento", 150L);
        minutos.put("Navidad", 50L);
        minutos.put("Cumpleaños", 25L);
        List<AprendizajeService.FilaMotivo> filas = servicio.filasMotivo(minutos);
        assertEquals(List.of("Lo necesito", "Es un regalo", "Para animarme", "Por aburrimiento", "Me apetece", "Otros"),
                filas.stream().map(AprendizajeService.FilaMotivo::nombre).toList());
        assertEquals(75, filas.get(5).minutos(), "Otros = Navidad + Cumpleaños");
        assertEquals(100, filas.stream().mapToInt(AprendizajeService.FilaMotivo::porcentaje).sum());

        List<AprendizajeService.FilaMotivo> pocas = servicio.filasMotivo(Map.of("Lo necesito", 1280L));
        assertEquals(List.of(new AprendizajeService.FilaMotivo("Lo necesito", 1280, 100)), pocas, "Sin «Otros» si caben todos");
    }

    @Test
    void elTotalSumaTodosLosMotivosTambienLasComprasSinMotivo() {
        Map<String, Valoraciones> porMotivo = new HashMap<>();
        porMotivo.put("Es un regalo", new Valoraciones(2, 0, 0));
        porMotivo.put(null, new Valoraciones(1, 1, 45));
        assertEquals(new Valoraciones(3, 1, 45), servicio.total(porMotivo));
    }

    @Test
    void hayCincuentaFrasesDePorQueYTodasRellenanSusHuecos() {
        assertEquals(50, servicio.todas().size());
        for (int i = 0; i < 20; i++) {
            String porque = servicio.frasePorQue("Para animarme", 720, 40, new PerfilLaboral(1500, 40, 8), new Random(i));
            assertFalse(porque.contains("{") || porque.contains("}"), "Quedan huecos sin rellenar: " + porque);
            assertTrue(porque.contains("Para animarme") || porque.contains("≈ 1,5 días") || porque.contains("40 %"), porque);
            assertFalse(porque.contains("12\u00A0h"), "12 h son 1,5 jornadas: en días, no en horas: " + porque);
        }
    }

    // Por debajo de una jornada, la frase sigue en horas y minutos; desde una semana, nunca en horas
    @Test
    void laFraseDeMotivosUsaLaUnidadDeSuTamano() {
        PerfilLaboral perfil = new PerfilLaboral(1500, 40, 8);
        for (int i = 0; i < 60; i++) {
            String corta = servicio.frasePorQue("Me apetece", 479, 30, perfil, new Random(i));
            assertFalse(corta.contains("≈"), corta);
            String semanas = servicio.frasePorQue("Me apetece", 2400 * 2, 30, perfil, new Random(i));
            assertFalse(java.util.regex.Pattern.compile("\\d\u00A0h\\b").matcher(semanas).find(), semanas);
        }
    }

    // «¿Valió la pena?»: la conclusión dice el tiempo de lo que no volverías a comprar en días, semanas,
    // meses o años, nunca en horas, igual que su columna
    @Test
    void laConclusionDeValioLaPenaDiceElTiempoSinHoras() {
        PerfilLaboral perfil = new PerfilLaboral(1500, 40, 8);
        assertEquals("Según lo que has respondido, hay ≈ 0,3 días de trabajo en compras que no te convencieron del todo.",
                servicio.fraseValio(new Valoraciones(3, 1, 125), perfil), "2 h 5 min con jornadas de 8 h");
        assertEquals("Según lo que has respondido, hay ≈ 1,5 semanas de trabajo en compras que no te convencieron del todo.",
                servicio.fraseValio(new Valoraciones(3, 2, 60 * 60), perfil));
        assertEquals("Según lo que has respondido, todas las compras que has valorado te convencieron.",
                servicio.fraseValio(new Valoraciones(4, 0, 0), perfil));
        for (long minutos : new long[] {10, 125, 480, 2400, 12000, 200000}) {
            String f = servicio.fraseValio(new Valoraciones(1, 1, minutos), perfil);
            assertFalse(f.contains(" h") || f.contains("hora"), "Nunca en horas: " + f);
        }
    }

    // «Deseos que descartas»: cuatro tramos (0–24, 25–49, 50–74 y 75–100 %), cada uno con su bolsa de frases
    @Test
    void laFraseDeDescartesSaleDeSuTramo() {
        assertEquals(1, servicio.tramoDescartes(0));
        assertEquals(1, servicio.tramoDescartes(24));
        assertEquals(2, servicio.tramoDescartes(25));
        assertEquals(2, servicio.tramoDescartes(49));
        assertEquals(3, servicio.tramoDescartes(50));
        assertEquals(3, servicio.tramoDescartes(74));
        assertEquals(4, servicio.tramoDescartes(75));
        assertEquals(4, servicio.tramoDescartes(100));
        Random azar = new Random(3);
        for (int porcentaje : new int[] {0, 30, 60, 90}) {
            List<String> suyas = AprendizajeService.frasesDescartes(servicio.tramoDescartes(porcentaje));
            assertTrue(suyas.contains(servicio.fraseDescartes(porcentaje, azar)), porcentaje + " %");
        }
    }

    @Test
    void laFraseDeEjemploQuedaComoSeEspera() {
        assertEquals("Las compras «Para animarme» suman 12\u00A0h. No es malo: solo es útil saberlo.",
                AprendizajeService.formatear("Las compras «{0}» suman {1}. No es malo: solo es útil saberlo.",
                        "Para animarme", 720, 40));
    }

    @Test
    void unaFraseQueEmpiezaPorElMotivoEmpiezaEnMayuscula() {
        // El motivo va tal como se escribió; si abre la frase, con la primera letra en mayúscula
        assertEquals("«Gimnasio» es el motivo que más horas se lleva: 12\u00A0h de trabajo.",
                AprendizajeService.formatear("«{0}» es el motivo que más horas se lleva: {1} de trabajo.",
                        "gimnasio", 720, 40));
        // Si empieza por una cifra, se queda como está («12 h», no «12 H»)
        assertTrue(AprendizajeService.formatear("{1} de tu trabajo han ido a compras «{0}».", "Para animarme", 720, 40)
                .startsWith("12\u00A0h de tu trabajo"));
        // Un motivo propio se nombra igual que los de partida
        assertEquals("Las compras «Navidad» suman 12\u00A0h.",
                AprendizajeService.formatear("Las compras «{0}» suman {1}.", "Navidad", 720, 40));
    }

    @Test
    void elBalanceSeDiceEnPositivo() {
        assertEquals("Has recuperado el 40 % de lo que has gastado.", servicio.fraseBalance(400, 1000));
        assertEquals("Has recuperado menos del 1 % de lo que has gastado.", servicio.fraseBalance(4_000, 583_000_000L),
                "Frente a una compra de millones, lo recuperado no se queda en «0 %»");
        assertEquals("Has recuperado el 100 % de lo que has gastado.", servicio.fraseBalance(600, 600));
        assertEquals("Has recuperado más horas de las que has gastado.", servicio.fraseBalance(700, 600));
        assertEquals("Has recuperado más horas de las que has gastado.", servicio.fraseBalance(30, 0),
                "Sin compras, lo recuperado ya es más");
        assertNull(servicio.fraseBalance(0, 0), "Sin datos no hay frase");
    }


    @Test
    void elEstadoVacioDiceCuantoFaltaEnSingularOPlural() {
        assertEquals("Te faltan 2 compras con motivo para ver esto.", servicio.textoFaltan(1, "compra con motivo", "compras con motivo"));
        assertEquals("Te falta 1 compra valorada para ver esto.", servicio.textoFaltan(2, "compra valorada", "compras valoradas"));
        assertEquals("Te faltan 3 decisiones para ver esto.", servicio.textoFaltan(0, "decisión", "decisiones"));
        assertEquals(0.0, servicio.progresoHastaElMinimo(0), 0.001);
        assertEquals(2 / 3.0, servicio.progresoHastaElMinimo(2), 0.001);
        assertEquals(1.0, servicio.progresoHastaElMinimo(9), 0.001);
    }
}
