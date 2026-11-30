package com.timpact.services;

import com.timpact.services.DescubrimientoService.Conclusion;
import com.timpact.services.DescubrimientoService.Tono;
import com.timpact.services.DescubrimientoService.Trozo;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Sección «Lo que destaca»: una sola frase, con prioridad: la categoría con nombre
// propio con más horas; si no, el motivo con más horas; si no, lo recuperado frente a lo gastado; y si no
// hay nada, la frase de sin datos. Una prueba por rama.
class DescubrimientoServiceTest {

    private final DescubrimientoService servicio = new DescubrimientoService();

    private static Map<String, Double> categorias(Object... nombreYHoras) {
        Map<String, Double> horas = new LinkedHashMap<>();          // de más a menos horas, como la base de datos
        for (int i = 0; i < nombreYHoras.length; i += 2) horas.put((String) nombreYHoras[i], (Double) nombreYHoras[i + 1]);
        return horas;
    }

    private static final Map<String, Long> MOTIVOS = Map.of("Para animarme", 400L, "Lo necesito", 600L);

    // Rama 1: la categoría con más horas, con su parte de todas las horas de compras. Ninguna se excluye:
    // «Otros» es una categoría como las demás
    @Test
    void primeroLaCategoriaConNombrePropioConMasHoras() {
        Conclusion c = servicio.destacada(categorias("Ropa", 30.0, "Hogar", 15.0, "Ocio", 5.0), MOTIVOS, 600, 3000, null);
        assertEquals("Tu categoría con más horas es Ropa: el 60 %.", c.texto());
        assertEquals(Tono.GASTO, c.tono());
        assertEquals(List.of("Ropa"), c.nombres());

        Conclusion otros = servicio.destacada(categorias("Otros", 40.0, "Hogar", 10.0), MOTIVOS, 0, 3000, null);
        assertEquals("Tu categoría con más horas es Otros: el 80 %.", otros.texto(), "«Otros» también cuenta");
    }

    // Rama 2: sin horas por categoría, el motivo con más horas (con la base de datos real no pasa, porque
    // toda compra tiene categoría, pero el servicio no lo da por hecho)
    @Test
    void siNoHayCategoriasElMotivoConMasHoras() {
        Conclusion c = servicio.destacada(Map.of(), MOTIVOS, 600, 1200, null);
        assertEquals("El motivo con más horas es «Lo necesito»: el 60 %.", c.texto());
        assertEquals(Tono.GASTO, c.tono());
        assertEquals(List.of("Lo necesito"), c.nombres());
    }

    // Rama 3: ni categorías ni motivos; lo recuperado frente a lo gastado, en verde
    @Test
    void siTampocoHayMotivosLoRecuperadoFrenteALoGastado() {
        Map<String, Double> soloSin = Map.of();
        Conclusion c = servicio.destacada(soloSin, Map.of(), 90, 300, null);
        assertEquals("Has recuperado 1 h 30 min; en compras has gastado 5 h.", c.texto());
        assertEquals(Tono.RECUPERADO, c.tono());
        assertEquals("Has recuperado 6 h, más de lo que has gastado en compras: 5 h.",
                servicio.destacada(soloSin, Map.of(), 360, 300, null).texto());
        assertEquals("Has recuperado 5 h, lo mismo que has gastado en compras.",
                servicio.destacada(soloSin, Map.of(), 300, 300, null).texto());
        assertEquals("Has recuperado 2 h y aún no has gastado horas en compras.",
                servicio.destacada(Map.of(), Map.of(), 120, 0, null).texto(), "Solo deseos descartados");
    }

    // Con perfil, los tiempos van en la unidad de su tamaño: 12 h con jornadas de 8 h son 1,5 días
    @Test
    void conPerfilLoRecuperadoVaEnDias() {
        com.timpact.model.PerfilLaboral perfil = new com.timpact.model.PerfilLaboral(1500, 40, 8);
        assertEquals("Has recuperado ≈ 1,5 días; en compras has gastado ≈ 1 semana.",
                servicio.balance(720, 2400, perfil).texto());
        assertEquals("Has recuperado 7\u00A0h\u00A059\u00A0min y aún no has gastado horas en compras.",
                servicio.balance(479, 0, perfil).texto(), "Por debajo de una jornada, en horas");
    }

    // Rama 4: sin nada que contar
    @Test
    void sinDatosLaFraseDeEspera() {
        assertEquals(DescubrimientoService.SIN_DATOS, servicio.destacada(Map.of(), Map.of(), 0, 300, null));
        assertEquals("Cuando registres compras, aquí verás lo que más destaca.", DescubrimientoService.SIN_DATOS.texto());
    }

    @Test
    void elPorcentajeNuncaEsCero() {
        // la mayor nunca tiene menos del 1 %; con 1 h de 1000 en una sola categoría saldría «0 %»
        Conclusion c = servicio.categoria(categorias("Ropa", 1.0));
        assertEquals("Tu categoría con más horas es Ropa: el 100 %.", c.texto());
        assertTrue(servicio.categoria(categorias("Hogar", 0.001, "Ropa", 0.001)).texto().endsWith("el 50 %."));
    }

    @Test
    void seDestacanLosNombresYLasCifras() {
        Conclusion frase = servicio.destacada(categorias("Ropa", 11.0, "Ocio", 9.0), Map.of(), 0, 0, null);
        assertEquals(List.of(new Trozo("Tu categoría con más horas es ", false), new Trozo("Ropa", true),
                        new Trozo(": el ", false), new Trozo("55 %", true), new Trozo(".", false)),
                servicio.trozos(frase));
        List<Trozo> tiempo = servicio.trozos(servicio.balance(750, 0, null));
        assertEquals(new Trozo("12 h 30 min", true), tiempo.get(1));
        assertFalse(servicio.trozos(DescubrimientoService.SIN_DATOS).stream().anyMatch(Trozo::destacado));
    }
}
