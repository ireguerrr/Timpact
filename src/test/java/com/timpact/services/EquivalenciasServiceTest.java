package com.timpact.services;

import com.timpact.model.PerfilLaboral;
import com.timpact.services.EquivalenciasService.Equivalencia;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Equivalencias: n = minutos / duración, hacia abajo; solo las que dan de 1 a 12 unidades; singular
// con 1 y «n + plural» con más; frases cortas por debajo de 30 min; las de jornada, semana y mes
// dependen del perfil.
class EquivalenciasServiceTest {

    private final EquivalenciasService servicio = new EquivalenciasService();
    private final PerfilLaboral perfil = new PerfilLaboral(1500, 40, 8);

    private List<String> actividades(long minutos) {
        return servicio.posibles(minutos, perfil).stream().map(Equivalencia::actividad).toList();
    }

    @Test
    void hayAlMenos50ActividadesY50FrasesCortas() {
        assertTrue(servicio.cuantasActividades() >= 50, "Actividades: " + servicio.cuantasActividades());
        assertTrue(Repertorio.frases("equivalencia.corta").size() >= 50);
    }

    @Test
    void lasUnidadesSeCuentanHaciaAbajoYVanEnSingularOEnPlural() {
        // 12 h = 720 min: tardes de 4 h -> 3; películas de 2 h -> 6; un día de playa de 8 h -> 1 (singular)
        assertTrue(actividades(720).contains("3 tardes libres enteras"));
        assertTrue(actividades(720).contains("6 películas con palomitas"));
        assertTrue(actividades(720).contains("un día de playa"));
        // 7 h 59 min no llega a un día de playa
        assertTrue(actividades(479).stream().noneMatch(a -> a.contains("playa")));
    }

    @Test
    void soloSeOfrecenLasQueDanDeUnaADoceUnidades() {
        // 10 h: los cafés de 15 min darían 40 y no salen; una película de 2 h sí (5)
        assertTrue(actividades(600).stream().noneMatch(a -> a.contains("cafés de máquina")));
        assertTrue(actividades(600).contains("5 películas con palomitas"));
        for (Equivalencia e : servicio.posibles(600, perfil)) {
            String numero = e.actividad().split(" ")[0];
            if (numero.chars().allMatch(Character::isDigit)) {
                int n = Integer.parseInt(numero);
                assertTrue(n >= 2 && n <= EquivalenciasService.MAXIMO_UNIDADES, e.actividad());
            }
        }
    }

    @Test
    void porDebajoDeTreintaMinutosSaleUnaFraseCorta() {
        List<Equivalencia> cortas = servicio.posibles(20, perfil);
        assertTrue(cortas.stream().allMatch(Equivalencia::esCorta));
        assertTrue(cortas.stream().anyMatch(e -> e.frase().equals("Menos de lo que dura un café con\u00A0alguien.")),
                "Con el último espacio que no parte, para que «alguien.» no quede solo en una línea");
        assertFalse(servicio.posibles(30, perfil).get(0).esCorta());
    }

    @Test
    void laJornadaLaSemanaYElMesSalenDelPerfil() {
        // Jornada de 8 h = 480 min, semana de 40 h = 2400 min
        assertTrue(actividades(480).contains("una jornada de trabajo"));
        assertTrue(actividades(4800).contains("2 semanas enteras de trabajo"));
        // Sin perfil, esas no se pueden calcular y no salen
        assertTrue(servicio.posibles(480, null).stream().noneMatch(e -> e.actividad().contains("jornada")));
    }

    @Test
    void unTiempoEnormeSinPerfilUsaLaActividadMasLarga() {
        // Sin perfil no se sabe cuánto es un mes de trabajo: ninguna actividad cabe en 12 unidades y sale
        // la más larga con su número (con perfil, una frase de años: ver la prueba de meses y años)
        List<String> enormes = servicio.posibles(20 * 10392, null).stream().map(Equivalencia::actividad).toList();
        assertEquals(1, enormes.size());
        assertEquals("43 viajes de diez días", enormes.get(0));
    }

    @Test
    void laFraseEsLaActividadConMayusculaYSuExplicacion() {
        Equivalencia tardes = servicio.posibles(720, perfil).stream()
                .filter(e -> e.actividad().equals("3 tardes libres enteras")).findFirst().orElseThrow();
        assertEquals("3 tardes libres enteras. De esas sin planes en las que por fin descansas.", tardes.frase());
        assertEquals("3 tardes libres enteras", tardes.titulo());
    }

    @Test
    void nuncaSaleLaMismaEquivalenciaDosVecesSeguidas() {
        Random azar = new Random(7);
        Equivalencia anterior = servicio.elegir(720, perfil, azar);
        for (int i = 0; i < 200; i++) {
            Equivalencia nueva = servicio.elegir(720, perfil, azar);
            assertNotEquals(anterior, nueva);
            anterior = nueva;
        }
    }

    @Test
    void cadaActividadTieneTodosSusTextosYNoSeRepite() {
        Set<String> singulares = new HashSet<>();
        for (int i = 1; i <= servicio.cuantasActividades(); i++) {
            String base = "equivalencia." + i + ".";
            String singular = Repertorio.texto(base + "singular");
            assertTrue(singular.startsWith("un ") || singular.startsWith("una "), "Artículo del singular: " + singular);
            assertFalse(Repertorio.texto(base + "plural").isBlank());
            assertTrue(Repertorio.texto(base + "explicacion").endsWith("."), base + "explicacion termina en punto");
            assertTrue(singulares.add(singular), "Repetida: " + singular);
        }
        assertEquals(Repertorio.frases("equivalencia.corta").size(), new HashSet<>(Repertorio.frases("equivalencia.corta")).size(),
                "Frases cortas repetidas");
    }

    @Test
    void elAvisoAlDescartarConcuerdaEnGeneroYNumero() {
        assertEquals("3 tardes libres enteras que siguen siendo tuyas.",
                servicio.queSigueSiendoTuyaFrase(new Equivalencia("3 tardes libres enteras", "x", true, true)));
        assertEquals("Un día de playa que sigue siendo tuyo.",
                servicio.queSigueSiendoTuyaFrase(new Equivalencia("un día de playa", "x", false, false)));
        assertEquals("Una clase de baile que sigue siendo tuya.",
                servicio.queSigueSiendoTuyaFrase(new Equivalencia("una clase de baile", "x", true, false)));
        assertEquals("Lo que dura una sobremesa corta.",
                servicio.queSigueSiendoTuyaFrase(new Equivalencia("Lo que dura una sobremesa corta.", "", null, false)));
    }

    @Test
    void desdeUnMesYDesdeUnAnoDeTrabajoSaleUnaFraseDeEseTamano() {
        // 40 h a la semana: un mes = 40 × 4,33 h = 10 392 min y un año, 12 meses
        long mes = Math.round(40 * 4.33 * 60);
        assertTrue(servicio.posibles(mes - 1, perfil).stream().noneMatch(e -> Repertorio.frases("equivalencia.meses").contains(e.actividad())));
        List<Equivalencia> deMeses = servicio.posibles(mes, perfil);
        assertTrue(deMeses.stream().allMatch(Equivalencia::esCorta), "Frases completas, sin cantidad");
        assertTrue(Repertorio.frases("equivalencia.meses").contains(deMeses.get(0).actividad()));
        List<Equivalencia> deAnios = servicio.posibles(mes * 12 * 29, perfil);   // 500.000 € ≈ 29 años
        assertTrue(Repertorio.frases("equivalencia.anios").contains(deAnios.get(0).actividad()));
    }
}
