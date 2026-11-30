package com.timpact.services;

import java.util.ArrayList;
import java.util.List;

/**
 * Chips de filtro por categoría de Compras en una sola fila: se ven los que caben y el resto va en el
 * menú «Más». El primero («Todas») y el de la categoría elegida se ven siempre. Sin pantallas: recibe los
 * anchos ya medidos, así se puede probar con cualquier número de categorías.
 *
 * @author Irene Guerrero Recio
 */
public class FiltrosService {

    /**
     * Los chips que se ven, por su posición, en orden.
     *
     * @param anchos     ancho de cada chip (el 0 es «Todas»)
     * @param hueco      separación entre chips
     * @param anchoMas   ancho del botón «Más»
     * @param disponible ancho de la fila
     * @param elegido    posición del chip elegido (-1 si ninguno)
     */
    public List<Integer> visibles(double[] anchos, double hueco, double anchoMas, double disponible, int elegido) {
        List<Integer> visibles = new ArrayList<>();
        if (anchos.length == 0) return visibles;
        if (ancho(anchos, todos(anchos.length), hueco) <= disponible) return todos(anchos.length);
        // caben los primeros mientras quede sitio para «Más»
        for (int i = 0; i < anchos.length; i++) {
            visibles.add(i);
            if (i > 0 && ancho(anchos, visibles, hueco) + hueco + anchoMas > disponible) {
                visibles.remove(visibles.size() - 1);
                break;
            }
        }
        // el elegido siempre a la vista: si no cabe, ocupa el sitio de los últimos visibles (nunca el de «Todas»)
        if (elegido > 0 && !visibles.contains(elegido)) {
            visibles.add(elegido);
            while (visibles.size() > 2 && ancho(anchos, visibles, hueco) + hueco + anchoMas > disponible) {
                visibles.remove(visibles.size() - 2);
            }
        }
        return visibles;
    }

    private static List<Integer> todos(int cuantos) {
        List<Integer> todos = new ArrayList<>();
        for (int i = 0; i < cuantos; i++) todos.add(i);
        return todos;
    }

    // Lo que miden estos chips en fila, con su separación
    private static double ancho(double[] anchos, List<Integer> chips, double hueco) {
        double total = chips.stream().mapToDouble(i -> anchos[i]).sum();
        return total + hueco * Math.max(0, chips.size() - 1);
    }
}
