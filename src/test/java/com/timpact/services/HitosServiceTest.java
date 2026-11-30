package com.timpact.services;

import com.timpact.model.PerfilLaboral;
import com.timpact.services.HitosService.Hito;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Hitos de horas recuperadas: 8 h, 40 h y las horas de un mes del perfil, cada uno una sola vez.
class HitosServiceTest {

    private final HitosService servicio = new HitosService();
    private final PerfilLaboral perfil = new PerfilLaboral(1500, 40, 8);   // un mes = 40 × 4,33 = 173,2 h

    @Test
    void cadaHitoLlegaConSusHoras() {
        assertTrue(servicio.nuevos(479, perfil, Set.of()).isEmpty(), "Aún no hay una jornada");
        assertEquals(List.of(Hito.JORNADA), servicio.nuevos(480, perfil, Set.of()));
        assertEquals(List.of(Hito.SEMANA), servicio.nuevos(40 * 60, perfil, EnumSet.of(Hito.JORNADA)));
        assertEquals(List.of(Hito.MES), servicio.nuevos(10392, perfil, EnumSet.of(Hito.JORNADA, Hito.SEMANA)));
    }

    @Test
    void unHitoYaMostradoNoSeRepite() {
        Set<Hito> mostrados = EnumSet.of(Hito.JORNADA);
        assertTrue(servicio.nuevos(600, perfil, mostrados).isEmpty());
    }

    @Test
    void siSeAlcanzanVariosALaVezSalenDeMenorAMayor() {
        assertEquals(List.of(Hito.JORNADA, Hito.SEMANA), servicio.nuevos(3000, perfil, Set.of()));
    }

    @Test
    void sinPerfilNoHayHitoDelMes() {
        assertEquals(List.of(Hito.JORNADA, Hito.SEMANA), servicio.nuevos(20000, null, Set.of()));
    }

    @Test
    void losTextosSonLosDeLaGuia() {
        assertEquals("Has recuperado tu primera jornada entera de trabajo.", Hito.JORNADA.getTexto());
        assertEquals("Has recuperado una semana entera de trabajo.", Hito.SEMANA.getTexto());
        assertEquals("Has recuperado un mes entero de trabajo.", Hito.MES.getTexto());
    }
}
