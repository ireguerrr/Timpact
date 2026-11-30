package com.timpact.services;

/**
 * Tamaño de la letra base según el ancho de la ventana (en píxeles lógicos, ya con el escalado de
 * Windows aplicado). Va por escalones: así, al arrastrar el borde de la ventana, la letra solo
 * cambia al cruzar un escalón y no en cada píxel. Toda la hoja de estilos usa medidas en em
 * respecto a este tamaño, así que al cambiarlo crecen a la vez textos, botones, campos y filas.
 *
 * @author Irene Guerrero Recio
 */
public class EscalaTextoService {

    /** Tamaño con el que se diseñaron las medidas en píxeles (anchos de columnas, formularios...). */
    public static final double TAMANO_DISENO = 14;
    /** Letra base con menos de 1440 px de ancho (portátiles y ventanas pequeñas): el texto normal. */
    public static final double TAMANO_MINIMO = 14;
    /** Letra base con 2300 px de ancho o más. */
    public static final double TAMANO_MAXIMO = 17;

    // Ancho desde el que se usa cada tamaño: 1440 -> 15 px, 1800 -> 16 px y 2300 -> 17 px
    private static final double[] ANCHOS = {1440, 1800, 2300};

    /** Tamaño base de la letra para una ventana de este ancho: 14, 15, 16 o 17 px. */
    public double tamanoBase(double ancho) {
        double tamano = TAMANO_MINIMO;
        for (double desde : ANCHOS) {
            if (ancho >= desde) tamano++;
        }
        return tamano;
    }

    /** Cuánto hay que multiplicar una medida del diseño (hecho a 14 px) para este tamaño de letra. */
    public double factor(double tamanoBase) {
        return tamanoBase / TAMANO_DISENO;
    }
}
