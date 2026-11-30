package com.timpact.services;

import com.timpact.model.PerfilLaboral;
import com.timpact.util.Formato;
import java.text.Collator;
import java.text.MessageFormat;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Datos de la gráfica «Horas de trabajo en compras por mes» de Estadísticas: los últimos meses
 * (el actual, marcado «en curso»), la diferencia entre meses cerrados y una frase breve.
 * Sin pantallas ni SQL: recibe las horas por mes que calcula la base de datos.
 *
 * @author Irene Guerrero Recio
 */
public class HorasPorMesService {

    /** Meses que se ven en la gráfica: el actual y los dos anteriores. */
    public static final int MESES = 3;
    // Por debajo de esta diferencia (unos 3 minutos) dos meses se consideran iguales
    private static final double DIFERENCIA_MINIMA = 0.05;
    /** Frase de cuando aún no hay compras en estos meses. */
    static final String SIN_COMPRAS = "Aún no hay compras en estos meses.";
    private static final String MAYOR = "meses.mayor";
    private static final String EN_CURSO = "meses.encurso";
    private final List<String> frasesMayor = Repertorio.frases(MAYOR);
    private final List<String> frasesEnCurso = Repertorio.frases(EN_CURSO);
    // Siempre tres letras y sin punto (Java daría «sept.» para septiembre)
    private static final String[] MESES_CORTOS = {"Ene", "Feb", "Mar", "Abr", "May", "Jun",
                                                  "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"};

    /** Un mes de la gráfica: sus horas de compras y si es el mes actual (aún sin terminar). */
    public record Mes(YearMonth mes, double horas, boolean enCurso) {
        /** Nombre corto, siempre de tres letras y sin punto: «Sep», «Oct». */
        public String nombreCorto() {
            return MESES_CORTOS[mes.getMonthValue() - 1];
        }

        /** Nombre completo, en minúscula como se escribe dentro de una frase: «octubre». */
        public String nombre() {
            return mes.getMonth().getDisplayName(TextStyle.FULL, Formato.ES);
        }
    }

    /**
     * Diferencia de horas de un mes cerrado respecto al anterior: «+10 h respecto a Sep» (más gasto, en
     * naranja) o «−3 h respecto a Sep» (menos, en verde). {@code signo} es 1 o -1, para colorearla.
     */
    public record Diferencia(String texto, int signo) { }

    /**
     * Comparación de una cifra del mes con los mismos días del mes anterior: «12 % más que en los mismos
     * días del mes anterior». {@code signo}: 1 si sube, -1 si baja, 0 si es igual (o no hay con qué
     * comparar); {@code favorable}: si el cambio es bueno (menos gasto, o más horas recuperadas), para su
     * color (verde si lo es, naranja si no, gris si es igual).
     */
    public record Tendencia(String texto, int signo, boolean favorable) { }

    /**
     * Los {@link #MESES} últimos meses hasta {@code actual}, del más antiguo al actual, aunque alguno
     * no tenga compras. {@code horasPorMes} va por clave «2026-10».
     */
    public List<Mes> ultimosMeses(Map<String, Double> horasPorMes, YearMonth actual) {
        List<Mes> meses = new ArrayList<>();
        for (int atras = MESES - 1; atras >= 0; atras--) {
            YearMonth mes = actual.minusMonths(atras);
            meses.add(new Mes(mes, horasPorMes.getOrDefault(mes.toString(), 0.0), atras == 0));
        }
        return meses;
    }

    /**
     * Diferencia entre dos meses seguidos, o null si no se enseña: si el segundo está en curso (comparar un
     * mes a medias con uno completo saldría casi siempre a la baja y engañaría), si alguno de los dos no
     * tiene compras (no hay nada que comparar) o si son iguales (no hay nada que contar).
     */
    public Diferencia diferencia(Mes anterior, Mes mes) {
        if (mes.enCurso() || anterior.enCurso()) return null;
        if (mes.horas() <= 0 || anterior.horas() <= 0) return null;
        double cambio = mes.horas() - anterior.horas();
        String respecto = " respecto a " + anterior.nombreCorto();
        if (Math.abs(cambio) < DIFERENCIA_MINIMA) return null;
        return cambio > 0 ? new Diferencia("+" + Formato.horas(cambio) + respecto, 1)
                          : new Diferencia("−" + Formato.horas(-cambio) + respecto, -1);
    }

    /**
     * La categoría con más horas de un mes, bajo su columna: «Top: Ropa · 45 %». El porcentaje es sobre
     * todas las horas del mes ({@code horasDelMes}). Un mes sin compras no tiene Top (null: su fila queda
     * vacía). Con un empate gana la primera por orden alfabético, para que no cambie cada vez que se abre
     * la pantalla.
     *
     * @param porCategoria horas de cada categoría en ese mes (puede ser null o estar vacío)
     * @param horasDelMes  horas de todas las compras del mes
     */
    public String top(Map<String, Double> porCategoria, double horasDelMes) {
        if (horasDelMes <= 0 || porCategoria == null) return null;
        Collator alfabetico = Collator.getInstance(Formato.ES);
        String mayor = null;
        double horasMayor = 0;
        for (Map.Entry<String, Double> categoria : porCategoria.entrySet()) {
            double horas = categoria.getValue();
            boolean gana = horas > horasMayor
                    || (horas > 0 && horas == horasMayor && alfabetico.compare(categoria.getKey(), mayor) < 0);
            if (gana) {
                mayor = categoria.getKey();
                horasMayor = horas;
            }
        }
        if (mayor == null) return null;
        long porcentaje = Math.max(1, Math.round(horasMayor * 100 / horasDelMes));
        return "Top: " + mayor + " · " + Math.min(100, porcentaje) + Formato.ESPACIO + "%";
    }

    /**
     * Compara una cifra de este mes (hasta hoy) con la de los mismos días del mes anterior.
     *
     * @param actual       minutos de este mes
     * @param anterior     minutos de los mismos días del mes anterior
     * @param masEsBueno   true para las horas recuperadas (más es bueno), false para las gastadas
     * @param sinDatos     el texto de cuando el mes anterior no tiene nada en esos días
     */
    public Tendencia tendencia(long actual, long anterior, boolean masEsBueno, String sinDatos) {
        if (anterior == 0) return new Tendencia(sinDatos, 0, false);
        long cambio = Math.round((actual - anterior) * 100.0 / anterior);
        if (cambio == 0) return new Tendencia("Igual que en los mismos días del mes anterior", 0, false);
        boolean sube = cambio > 0;
        String texto = String.format(Formato.ES, "%,d", Math.abs(cambio)) + (sube ? " % más" : " % menos")
                + " que en los mismos días del mes anterior";
        return new Tendencia(texto, sube ? 1 : -1, sube == masEsBueno);
    }

    /**
     * Frase breve debajo de la gráfica, con intención y sin juzgar, del repertorio
     * ({@code meses.mayor.N}): «Octubre fue el mes con más horas: ≈ 3,8 días.» Si el mes con más horas es el
     * actual, una de {@code meses.encurso.N}, que lo dicen como algo que aún puede cambiar. Nunca la
     * misma dos veces seguidas.
     */
    public String frase(List<Mes> meses, PerfilLaboral perfil, Random azar) {
        Mes mayor = meses.stream().max(Comparator.comparingDouble(Mes::horas)).orElse(null);
        if (mayor == null || mayor.horas() == 0) return SIN_COMPRAS;
        // el tiempo en la unidad de su tamaño: «≈ 1,1 semanas» desde una jornada, «7 h 30 min» por debajo
        String tiempo = Formato.tiempoGrandeCorto(Math.round(mayor.horas() * 60), perfil);
        if (mayor.enCurso()) {
            return formatear(Repertorio.elegir(EN_CURSO, frasesEnCurso, azar), tiempo);
        }
        return formatear(Repertorio.elegir(MAYOR, frasesMayor, azar), mayor.nombre(), tiempo);
    }

    // Rellena la frase y pone en mayúscula su primera letra («octubre fue…» -> «Octubre fue…»)
    private static String formatear(String frase, Object... datos) {
        return capitalizar(new MessageFormat(frase, Formato.ES).format(datos));
    }

    private static String capitalizar(String texto) {
        return texto.isEmpty() ? texto : Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }
}
