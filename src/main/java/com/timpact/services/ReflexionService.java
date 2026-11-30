package com.timpact.services;

import java.util.List;
import java.util.Random;

/**
 * Frases de reflexión de la pantalla Estadísticas: una frase breve y sin juicios que sirve de
 * introducción a los gráficos («No se trata de gastar menos, sino de elegir en qué usas tus horas»).
 * Están en {@code messages.properties} ({@code reflexion.1}, {@code reflexion.2}...): ver {@link Repertorio}.
 *
 * @author Irene Guerrero Recio
 */
public class ReflexionService {

    private static final String PREFIJO = "reflexion";

    private final List<String> frases = Repertorio.frases(PREFIJO);

    /** Todas las frases, en el orden del archivo (para las pruebas). */
    public List<String> todas() {
        return List.copyOf(frases);
    }

    /** Una frase al azar, nunca la misma que la última vez que se abrió Estadísticas. */
    public String elegir(Random azar) {
        return Repertorio.elegir(PREFIJO, frases, azar);
    }
}
