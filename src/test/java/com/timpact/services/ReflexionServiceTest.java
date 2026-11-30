package com.timpact.services;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Frases de reflexión de Estadísticas: ninguna vacía, la elección al azar acaba dando todas y nunca
// repite la de la última vez.
class ReflexionServiceTest {

    private final ReflexionService servicio = new ReflexionService();

    @Test
    void ningunaFraseEstaVacia() {
        List<String> frases = servicio.todas();
        // el último espacio no parte la línea: «horas.» nunca queda sola (Repertorio.sinPalabraSuelta)
        assertEquals("No se trata de gastar menos, sino de elegir en qué usas tus\u00A0horas.", frases.get(0));
        frases.forEach(f -> assertFalse(f.isBlank()));
    }

    @Test
    void elegirAcabaDandoTodasYNuncaRepiteLaAnterior() {
        Random azar = new Random(7);
        HashSet<String> vistas = new HashSet<>();
        String anterior = servicio.elegir(azar);
        for (int i = 0; i < 2000; i++) {
            String frase = servicio.elegir(azar);
            assertTrue(servicio.todas().contains(frase));
            assertNotEquals(anterior, frase, "La misma frase dos veces seguidas");
            vistas.add(frase);
            anterior = frase;
        }
        assertEquals(servicio.todas().size(), vistas.size());
    }
}
