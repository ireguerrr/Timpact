package com.timpact.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Porciones del gráfico circular de «Horas por categoría» (Estadísticas): con más de
 * {@value #MAXIMO_PORCIONES} categorías, las más pequeñas se juntan en «Otras», porque con muchos
 * sectores los colores ya no se distinguen. Cada porción lleva su color por orden (serie-1, serie-2...;
 * «Otras», siempre la serie {@value #SERIE_OTRAS}, gris) y su parte del total en %.
 * Sin pantallas ni SQL: recibe las horas por categoría de más a menos, como las da la base de datos.
 *
 * @author Irene Guerrero Recio
 */
public class CategoriasGraficoService {

    /** Sectores que se ven como mucho: hasta 6 categorías; con más, las 5 primeras y «Otras». */
    public static final int MAXIMO_PORCIONES = 6;
    /** Color de «Otras»: el gris de la paleta (-c-serie-6). */
    public static final int SERIE_OTRAS = 6;
    /** Nombre de la porción que junta las categorías más pequeñas. */
    public static final String OTRAS = "Otras";

    /**
     * Un sector del gráfico y su fila de la leyenda.
     *
     * @param serie      color (1 a {@value #MAXIMO_PORCIONES}), del CSS
     * @param porcentaje su parte de todas las horas, redondeada (al menos 1 si tiene horas)
     * @param otras      true en la porción que junta las más pequeñas (no se puede pulsar)
     */
    public record Porcion(String nombre, double horas, int serie, int porcentaje, boolean otras) { }

    /** Las porciones, en el mismo orden que llegan (de más a menos horas). */
    public List<Porcion> porciones(Map<String, Double> porCategoria) {
        double total = porCategoria.values().stream().mapToDouble(Double::doubleValue).sum();
        List<Map.Entry<String, Double>> lista = new ArrayList<>(porCategoria.entrySet());
        boolean agrupar = lista.size() > MAXIMO_PORCIONES;
        int sueltas = agrupar ? MAXIMO_PORCIONES - 1 : lista.size();
        List<Porcion> porciones = new ArrayList<>();
        for (int i = 0; i < sueltas; i++) {
            Map.Entry<String, Double> e = lista.get(i);
            porciones.add(new Porcion(e.getKey(), e.getValue(), i + 1, porcentaje(e.getValue(), total), false));
        }
        if (agrupar) {
            double resto = lista.subList(sueltas, lista.size()).stream().mapToDouble(Map.Entry::getValue).sum();
            porciones.add(new Porcion(OTRAS, resto, SERIE_OTRAS, porcentaje(resto, total), true));
        }
        return porciones;
    }

    /**
     * Qué compras entran en «Horas por categoría», un dato gris suelto (sin punto) debajo del gráfico. El
     * gráfico suma todo el historial ({@code CompraDAO.horasPorCategoria} no filtra por fecha): «Incluye
     * las 12 compras de todo tu historial»; con una sola, «Incluye la única compra de tu historial».
     */
    public String alcance(int compras) {
        return compras == 1 ? "Incluye la única compra de tu historial"
                            : "Incluye las " + compras + " compras de todo tu historial";
    }

    /**
     * El texto de la cifra en la leyenda: el tiempo y el porcentaje, «≈ 2,1 días · 42 %» desde una jornada
     * o «7 h 30 min · 12 %» por debajo (el tiempo ya escrito, {@code Formato.tiempoGrandeCorto}).
     */
    public String cifraLeyenda(Porcion porcion, String horas) {
        return horas + " · " + porcion.porcentaje() + "\u00A0%";
    }

    // Parte del total en %, redondeada; si tiene horas, nunca 0 %
    private static int porcentaje(double horas, double total) {
        if (total <= 0 || horas <= 0) return 0;
        return (int) Math.max(1, Math.round(horas * 100 / total));
    }
}
