package com.timpact.services;

import com.timpact.model.PerfilLaboral;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Equivalencias concretas del tiempo de trabajo: traduce unos minutos a una actividad de la vida
 * diaria («3 tardes libres enteras», «una cena larga con amigos»), con una explicación detrás.
 * <p>
 * Las actividades están en {@code messages.properties} ({@code equivalencia.N.*}): cada una dura
 * unos minutos (o una jornada, una semana o un mes del perfil). Con unos minutos, n = minutos /
 * duración, redondeando hacia abajo, y se elige al azar entre las que dan de 1 a {@link #MAXIMO_UNIDADES}
 * unidades: con 1, el singular; con más, «n» + el plural. Por debajo de {@link #MINUTOS_CORTOS}
 * minutos se usa una frase corta completa ({@code equivalencia.corta.N}).
 *
 * @author Irene Guerrero Recio
 */
public class EquivalenciasService {

    /** Más unidades que estas ya no se imaginan bien («37 cafés»): se elige otra actividad más larga. */
    static final int MAXIMO_UNIDADES = 12;
    /** Por debajo de estos minutos, frase corta en lugar de una equivalencia con número. */
    static final long MINUTOS_CORTOS = 30;
    private static final int MESES_POR_ANIO = 12;
    private static final String SECCION = "equivalencias";

    /** Una actividad del repertorio: su duración («15», «jornada»...) y sus textos. */
    record Actividad(String duracion, String singular, String plural, String explicacion) { }

    /**
     * Lo que se enseña en pantalla: la actividad ya con su cantidad («3 tardes libres enteras») y su
     * explicación («De esas sin planes en las que por fin descansas.»). Una frase corta lleva toda la
     * frase en {@code actividad}, sin explicación, y {@code femenino} null.
     *
     * @param femenino si la actividad es femenina (para «que sigue siendo tuya»); null en las cortas
     * @param plural   si va en plural (más de una unidad)
     */
    public record Equivalencia(String actividad, String explicacion, Boolean femenino, boolean plural) {
        /** La actividad con la primera letra en mayúscula, para empezar una frase. */
        public String titulo() {
            return actividad.isEmpty() ? actividad : Character.toUpperCase(actividad.charAt(0)) + actividad.substring(1);
        }

        /** La frase entera: «3 tardes libres enteras. De esas sin planes en las que por fin descansas.» */
        public String frase() {
            return explicacion.isEmpty() ? titulo() : titulo() + ". " + explicacion;
        }

        /**
         * Lo que identifica la actividad, sea cual sea la cantidad («3 tardes» y «4 tardes» son la misma):
         * su explicación, que no se repite en el repertorio. En una frase corta, la frase. La usa la bolsa
         * de {@link Repertorio#elegir} para no repetir una actividad hasta haber enseñado las demás.
         */
        public Object clave() {
            return esCorta() ? actividad : explicacion;
        }

        /**
         * true si es una frase completa (por debajo de 30 minutos, o desde un mes de trabajo), no una
         * actividad con cantidad.
         */
        public boolean esCorta() {
            return femenino == null;
        }
    }

    private final List<Actividad> actividades = new ArrayList<>();
    private final List<String> cortas = Repertorio.frases("equivalencia.corta");
    // Tiempos de meses y de años (compras grandes): frases completas, tranquilas, sin número
    private final List<String> meses = Repertorio.frases("equivalencia.meses");
    private final List<String> anios = Repertorio.frases("equivalencia.anios");

    /** Lee las actividades del archivo de textos. */
    public EquivalenciasService() {
        for (int i = 1; Repertorio.existe("equivalencia." + i + ".duracion"); i++) {
            String base = "equivalencia." + i + ".";
            actividades.add(new Actividad(Repertorio.texto(base + "duracion"), Repertorio.texto(base + "singular"),
                    Repertorio.texto(base + "plural"), Repertorio.texto(base + "explicacion")));
        }
    }

    /**
     * Todas las equivalencias posibles para esos minutos: las frases cortas (menos de 30 min) o las
     * actividades que dan de 1 a 12 unidades. Si ninguna cabe (un tiempo enorme), la más larga.
     * Sin perfil no se usan las que dependen de él (jornada, semana y mes).
     */
    public List<Equivalencia> posibles(long minutos, PerfilLaboral perfil) {
        if (minutos < MINUTOS_CORTOS) return frases(cortas);
        // Desde un mes de trabajo (y desde un año), una frase pensada para ese tamaño: «37 meses enteros de
        // trabajo» ya no se imagina, y la cifra exacta va al lado («≈ 2,9 años de trabajo»)
        Long mes = minutosDe("mes", perfil);
        if (mes != null && minutos >= mes * MESES_POR_ANIO) return frases(anios);
        if (mes != null && minutos >= mes) return frases(meses);
        List<Equivalencia> posibles = new ArrayList<>();
        Actividad masLarga = null;
        for (Actividad actividad : actividades) {
            Long duracion = minutosDe(actividad.duracion(), perfil);
            if (duracion == null) continue;
            long unidades = minutos / duracion;
            if (unidades >= 1 && unidades <= MAXIMO_UNIDADES) posibles.add(equivalencia(actividad, unidades));
            if (masLarga == null || duracion > minutosDe(masLarga.duracion(), perfil)) masLarga = actividad;
        }
        if (posibles.isEmpty()) posibles.add(equivalencia(masLarga, minutos / minutosDe(masLarga.duracion(), perfil)));
        return posibles;
    }

    // Frases completas (sin actividad ni cantidad): las cortas, las de meses y las de años
    private static List<Equivalencia> frases(List<String> frases) {
        return frases.stream().map(f -> new Equivalencia(f, "", null, false)).toList();
    }

    /**
     * Una equivalencia al azar para esos minutos, de la bolsa de la sección: no se repite una actividad
     * hasta haber salido las demás que valen para esos minutos.
     */
    public Equivalencia elegir(long minutos, PerfilLaboral perfil, Random azar) {
        return Repertorio.elegir(SECCION, posibles(minutos, perfil), azar, Equivalencia::clave);
    }

    /** Cuántas actividades hay en el repertorio (para las pruebas). */
    int cuantasActividades() {
        return actividades.size();
    }

    /**
     * La segunda línea del aviso al descartar: «3 tardes libres enteras que siguen siendo tuyas.»; con una
     * frase corta, la frase tal cual.
     */
    public String queSigueSiendoTuyaFrase(Equivalencia equivalencia) {
        if (equivalencia.esCorta()) return equivalencia.titulo();
        return equivalencia.titulo() + " " + queSigueSiendoTuya(equivalencia) + ".";
    }

    /** «que sigue siendo tuyo / tuya» o «que siguen siendo tuyos / tuyas», según la actividad. */
    public String queSigueSiendoTuya(Equivalencia equivalencia) {
        return (equivalencia.plural() ? "que siguen siendo tuy" : "que sigue siendo tuy") + (equivalencia.femenino() ? "a" : "o") + (equivalencia.plural() ? "s" : "");
    }

    // La actividad con su cantidad. El género sale del artículo del singular: «una ...» es femenino
    private static Equivalencia equivalencia(Actividad actividad, long unidades) {
        boolean femenino = actividad.singular().startsWith("una ") || actividad.singular().startsWith("la ");
        String texto = unidades == 1 ? actividad.singular() : unidades + " " + actividad.plural();
        return new Equivalencia(texto, actividad.explicacion(), femenino, unidades > 1);
    }

    // Minutos de una unidad: un número, o la jornada, la semana o el mes del perfil (null sin perfil)
    static Long minutosDe(String duracion, PerfilLaboral perfil) {
        if (duracion.chars().allMatch(Character::isDigit)) return Long.parseLong(duracion);
        if (perfil == null || perfil.getHorasDiarias() <= 0) return null;
        double horas = switch (duracion) {
            case "jornada" -> perfil.getHorasDiarias();
            case "semana" -> perfil.getHorasSemanales();
            case "mes" -> perfil.getHorasSemanales() * PerfilLaboral.SEMANAS_POR_MES;
            default -> throw new IllegalArgumentException("Duración desconocida: " + duracion);
        };
        return Math.round(horas * 60);
    }
}
