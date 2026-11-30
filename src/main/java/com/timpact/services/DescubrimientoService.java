package com.timpact.services;

import com.timpact.model.PerfilLaboral;
import com.timpact.util.Formato;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * La sección «Lo que destaca» de Estadísticas: UNA frase,
 * la primera que tenga datos por este orden:
 * <ol>
 *   <li>la categoría con más horas: «Tu categoría con más horas es Ropa: el 45 %.»;</li>
 *   <li>si no hay ninguna (sin compras), el motivo con más horas: «El motivo con más horas es «Para
 *       animarme»: el 40 %.»;</li>
 *   <li>si tampoco, lo recuperado frente a lo gastado;</li>
 *   <li>y si no hay nada de eso, {@link #SIN_DATOS}.</li>
 * </ol>
 * En cada frase se destacan las cifras y los nombres en el color de su significado.
 *
 * @author Irene Guerrero Recio
 */
public class DescubrimientoService {

    /** Significado de lo destacado en una conclusión: decide su color. */
    public enum Tono { GASTO, RECUPERADO, MARCA }

    /** Una conclusión: su texto, el tono de lo destacado y los nombres que se destacan (categorías...). */
    public record Conclusion(String texto, Tono tono, List<String> nombres) {
        /** Conclusión sin nombres: solo se destacan sus cifras. */
        public static Conclusion conCifras(String texto, Tono tono) {
            return new Conclusion(texto, tono, List.of());
        }
    }

    /** Un trozo de la frase, destacado o no, en orden. */
    public record Trozo(String texto, boolean destacado) { }

    // Una cifra con su unidad: «55 %», «3,6 días», «12 h 30 min», «8 jornadas», «2 deseos»...
    // Entre número y unidad puede ir el espacio irrompible de Formato
    private static final Pattern CIFRA = Pattern.compile(
            "\\d+(?:,\\d+)?(?:[  ]h(?:[  ]\\d+[  ]min)?|[  ]min| %| días?| semanas?| meses| mes| años?| jornadas?| deseos?| compras?)?");

    /** La frase de cuando aún no hay datos para ninguna otra. */
    public static final Conclusion SIN_DATOS = Conclusion.conCifras(
            "Cuando registres compras, aquí verás lo que más destaca.", Tono.MARCA);

    /**
     * La frase de «Lo que destaca», con la prioridad de la clase.
     *
     * @param porCategoria horas por categoría
     * @param porMotivo    minutos por motivo (solo las compras con motivo)
     * @param recuperados  minutos recuperados descartando deseos
     * @param gastados     minutos gastados en compras
     * @param perfil       para decir los tiempos en días, semanas… (null: en horas y minutos)
     */
    public Conclusion destacada(Map<String, Double> porCategoria, Map<String, Long> porMotivo,
                                long recuperados, long gastados, PerfilLaboral perfil) {
        Conclusion categoria = categoria(porCategoria);
        if (categoria != null) return categoria;
        Conclusion motivo = motivo(porMotivo);
        if (motivo != null) return motivo;
        Conclusion balance = balance(recuperados, gastados, perfil);
        return balance != null ? balance : SIN_DATOS;
    }

    /**
     * «Tu categoría con más horas es Ropa: el 45 %.»: la categoría con más horas, y su parte de todas las
     * horas de compras. Ninguna categoría se excluye («Otros» también cuenta). Null si no hay ninguna.
     */
    public Conclusion categoria(Map<String, Double> porCategoria) {
        String mayor = null;
        double horasMayor = 0;
        double total = 0;
        for (Map.Entry<String, Double> e : porCategoria.entrySet()) {
            total += e.getValue();
            if (e.getValue() > horasMayor) {
                mayor = e.getKey();
                horasMayor = e.getValue();
            }
        }
        if (mayor == null) return null;
        return new Conclusion("Tu categoría con más horas es " + mayor + ": el " + porcentaje(horasMayor, total) + " %.",
                Tono.GASTO, List.of(mayor));
    }

    /** «El motivo con más horas es «Para animarme»: el 40 %.». Null si no hay compras con motivo. */
    public Conclusion motivo(Map<String, Long> porMotivo) {
        String mayor = null;
        long minutosMayor = 0;
        long total = 0;
        for (Map.Entry<String, Long> e : porMotivo.entrySet()) {
            total += e.getValue();
            if (e.getKey() != null && e.getValue() > minutosMayor) {
                mayor = e.getKey();
                minutosMayor = e.getValue();
            }
        }
        if (mayor == null) return null;
        return new Conclusion("El motivo con más horas es «" + mayor + "»: el " + porcentaje(minutosMayor, total) + " %.",
                Tono.GASTO, List.of(mayor));
    }

    /**
     * Lo recuperado frente a lo gastado, en verde, con los tiempos en la unidad de su tamaño
     * ({@link Formato#tiempoGrandeCorto}). Null si aún no se ha descartado nada (sin recuperado no hay nada
     * que comparar).
     */
    public Conclusion balance(long recuperados, long gastados, PerfilLaboral perfil) {
        if (recuperados <= 0) return null;
        String recuperadas = Formato.tiempoGrandeCorto(recuperados, perfil);
        String gastadas = Formato.tiempoGrandeCorto(gastados, perfil);
        String texto;
        if (gastados <= 0) {
            texto = "Has recuperado " + recuperadas + " y aún no has gastado horas en compras.";
        } else if (recuperados > gastados) {
            texto = "Has recuperado " + recuperadas + ", más de lo que has gastado en compras: " + gastadas + ".";
        } else if (recuperados == gastados) {
            texto = "Has recuperado " + recuperadas + ", lo mismo que has gastado en compras.";
        } else {
            texto = "Has recuperado " + recuperadas + "; en compras has gastado " + gastadas + ".";
        }
        return Conclusion.conCifras(texto, Tono.RECUPERADO);
    }

    /**
     * La frase partida en trozos: las cifras y los nombres, destacados; el resto, no.
     * «Ropa reúne el 55 %…» -> [Ropa]* [ reúne el ] [55 %]* […]
     */
    public List<Trozo> trozos(Conclusion conclusion) {
        StringBuilder patron = new StringBuilder();
        for (String nombre : conclusion.nombres()) {
            patron.append(Pattern.quote(nombre)).append('|');
        }
        Matcher coincidencia = Pattern.compile(patron + CIFRA.pattern()).matcher(conclusion.texto());
        List<Trozo> trozos = new ArrayList<>();
        int desde = 0;
        while (coincidencia.find()) {
            if (coincidencia.start() > desde) trozos.add(new Trozo(conclusion.texto().substring(desde, coincidencia.start()), false));
            trozos.add(new Trozo(coincidencia.group(), true));
            desde = coincidencia.end();
        }
        if (desde < conclusion.texto().length()) trozos.add(new Trozo(conclusion.texto().substring(desde), false));
        return trozos;
    }

    // Porcentaje entero de una parte; si hay algo, nunca «el 0 %»
    private static long porcentaje(double parte, double total) {
        return Math.max(1, Math.round(parte * 100 / total));
    }
}
