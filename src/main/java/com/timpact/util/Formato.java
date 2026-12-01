package com.timpact.util;

import com.timpact.model.PerfilLaboral;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.text.Normalizer;

/**
 * Convierte números y fechas en textos bonitos para la pantalla (y al revés, en el caso de las fechas).
 *
 * @author Irene Guerrero Recio
 */
public class Formato {

    /** Formato español: coma decimal ("89,99"). Lo usan todas las pantallas al escribir números. */
    public static final Locale ES = Locale.of("es", "ES");
    private static final int MESES_POR_ANIO = 12;

    // "uuuu" es el año normal (no el «año de la era») y STRICT rechaza fechas imposibles:
    // sin STRICT, Java convertiría el 31/02/2026 en el 28/02/2026 sin avisar.
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/uuuu")
                                                                 .withResolverStyle(ResolverStyle.STRICT);

    /**
     * Espacio que no deja partir la línea: entre un número y su unidad («10 h», «89,99 €») y dentro de un
     * tiempo («10 h 23 min»), así una frase larga nunca deja «10 h» al final de una línea y «23 min» en la
     * siguiente.
     */
    public static final String ESPACIO = "\u00A0";

    /**
     * Minutos en horas y minutos, sin partes vacías y con punto de miles en las horas: 623 -> "10 h 23 min",
     * 600 -> "10 h", 45 -> "45 min", 3464232 -> "57.737 h 12 min".
     */
    public static String tiempo(long minutos) {
        long horas = minutos / 60, resto = minutos % 60;
        if (horas == 0) return resto + ESPACIO + "min";
        String horasTexto = String.format(ES, "%,d", horas) + ESPACIO + "h";
        return resto == 0 ? horasTexto : horasTexto + ESPACIO + resto + ESPACIO + "min";
    }

    /**
     * Equivalencia de un tiempo largo en la unidad que más impacta, con las horas del perfil:
     * desde una jornada, "≈ 1,5 días de trabajo"; desde una semana, "≈ 2 semanas de trabajo"; desde
     * un mes (horas semanales × 4,33, unas 173 horas), "≈ 1,2 meses de trabajo"; desde 12 meses,
     * "≈ 1 año de trabajo". Un decimal con coma, sin ",0", y en singular si sale 1.
     * Menos de una jornada o sin perfil, "X h Y min". Va en gris debajo de las horas destacadas:
     * la cifra principal es siempre {@link #tiempo}.
     */
    public static String tiempoGrande(long minutos, PerfilLaboral perfil) {
        return tiempoGrande(minutos, perfil, true);
    }

    /** Igual que {@link #tiempoGrande} pero sin «de trabajo», para las filas de totales (columna estrecha). */
    public static String tiempoGrandeCorto(long minutos, PerfilLaboral perfil) {
        return tiempoGrande(minutos, perfil, false);
    }

    private static String tiempoGrande(long minutos, PerfilLaboral perfil, boolean deTrabajo) {
        if (!esTiempoGrande(minutos, perfil)) {
            return tiempo(minutos);
        }
        double dia = perfil.getHorasDiarias() * 60;
        double semana = perfil.getHorasSemanales() * 60;
        double mes = semana * PerfilLaboral.SEMANAS_POR_MES;
        double anio = mes * MESES_POR_ANIO;
        String texto;
        if (minutos >= anio) {
            texto = enUnidad(minutos / anio, "año", "años");
        } else if (minutos >= mes) {
            texto = enUnidad(minutos / mes, "mes", "meses");
        } else if (minutos >= semana) {
            texto = enUnidad(minutos / semana, "semana", "semanas");
        } else {
            texto = dias(minutos / dia);
        }
        return "≈ " + texto + (deTrabajo ? " de trabajo" : "");
    }

    /**
     * Equivalencia de un tiempo en la unidad que le corresponde por su tamaño, con las horas del perfil
     * (la franja de la Calculadora, «Has recuperado» en Deseos y las tarjetas de Estadísticas):
     * <ul>
     *   <li>menos de 1 hora: «menos de 1 hora de trabajo» (nunca «≈ 0 días»);</li>
     *   <li>de 1 hora a menos de una jornada: «≈ 2,5 horas de trabajo»;</li>
     *   <li>de una jornada a menos de una semana: «≈ 1,5 días de trabajo»;</li>
     *   <li>y después semanas, meses (semana × 4,33) y años, como {@link #tiempoGrande}.</li>
     * </ul>
     * Como cada unidad empieza cuando el tiempo llega a 1 de ella, la cifra nunca es 0. Null sin perfil,
     * porque sin horas diarias no se puede calcular.
     */
    public static String enTrabajo(long minutos, PerfilLaboral perfil) {
        return enTrabajo(minutos, perfil, true);
    }

    /** Igual que {@link #enTrabajo} pero sin «de trabajo», para sitios estrechos (bajo cada mes de la gráfica). */
    public static String enTrabajoCorto(long minutos, PerfilLaboral perfil) {
        return enTrabajo(minutos, perfil, false);
    }

    private static String enTrabajo(long minutos, PerfilLaboral perfil, boolean deTrabajo) {
        if (perfil == null || perfil.getHorasDiarias() <= 0) return null;
        if (esTiempoGrande(minutos, perfil)) return tiempoGrande(minutos, perfil, deTrabajo);
        String sufijo = deTrabajo ? " de trabajo" : "";
        if (minutos < 60) return "menos de 1 hora" + sufijo;
        return "≈ " + enUnidad(minutos / 60.0, "hora", "horas") + sufijo;
    }

    /**
     * Como {@link #enTrabajo}, pero nunca en horas: por debajo de una jornada, en días con un decimal
     * («≈ 0,4 días de trabajo»; con menos de una décima, «menos de 0,1 días de trabajo»). Lo usa
     * «¿Valió la pena?», donde la columna y la frase final dicen el tiempo en la misma unidad.
     * Null sin perfil.
     */
    public static String enDiasOMas(long minutos, PerfilLaboral perfil) {
        if (perfil == null || perfil.getHorasDiarias() <= 0) return null;
        if (esTiempoGrande(minutos, perfil)) return tiempoGrande(minutos, perfil, true);
        double dias = minutos / (perfil.getHorasDiarias() * 60);
        if (dias < 0.05) return "menos de 0,1 días de trabajo";
        return "≈ " + dias(dias) + " de trabajo";
    }

    // Días con un decimal y en singular si sale 1: 1.25 -> "1,3 días" · 1 -> "1 día" · 2 -> "2 días"
    private static String dias(double dias) {
        return enUnidad(dias, "día", "días");
    }

    /**
     * Horas con decimales de los gráficos: con un decimal por debajo de 10 h (sin «,0») y sin
     * decimales desde 10 h, donde el decimal ya no aporta: 9.24 -> "9,2 h" · 3.0 -> "3 h" · 29.9 -> "30 h".
     */
    public static String horas(double horas) {
        if (horas >= 10) return String.format(ES, "%,d", Math.round(horas)) + ESPACIO + "h";   // 9.729.204 h
        BigDecimal redondeado = BigDecimal.valueOf(horas).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros();
        return redondeado.toPlainString().replace('.', ',') + ESPACIO + "h";
    }

    /**
     * true si el tiempo llega a una jornada y hay perfil: entonces, debajo de las horas, se enseña
     * su equivalencia ({@link #tiempoGrande}).
     */
    public static boolean esTiempoGrande(long minutos, PerfilLaboral perfil) {
        return perfil != null && perfil.getHorasDiarias() > 0 && minutos >= perfil.getHorasDiarias() * 60;
    }

    // 1.25 -> "1,3 días" · 2 -> "2 días" · 1 -> "1 día" · 1234.5 -> "1.234,5 años"
    private static String enUnidad(double valor, String singular, String plural) {
        BigDecimal redondeado = BigDecimal.valueOf(valor).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros();
        String numero = conMiles(redondeado);
        return numero + " " + (redondeado.compareTo(BigDecimal.ONE) == 0 ? singular : plural);
    }

    // Con punto de miles y coma decimal, sin «,0»: 57737 -> "57.737" · 1234.5 -> "1.234,5"
    private static String conMiles(BigDecimal valor) {
        DecimalFormat formato = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(ES));
        formato.setGroupingUsed(true);
        return formato.format(valor);
    }

        /** El texto con la primera letra en mayúscula: «menos de 1 hora» -> «Menos de 1 hora». */
    public static String conMayuscula(String texto) {
        return texto == null || texto.isEmpty() ? texto : texto.substring(0, 1).toUpperCase(ES) + texto.substring(1);
    }
    
        /**
     * El texto preparado para buscar: sin espacios a los lados, en minúsculas y sin tildes ni diéresis,
     * para que «lampara» encuentre «Lámpara». La ñ se respeta: «ano» no encuentra «año».
     */
    public static String paraBuscar(String texto) {
        if (texto == null) return "";
        // NFD separa cada letra de su marca («á» pasa a «a» + tilde); se quitan las marcas, salvo la de la ñ
        String sinTildes = Normalizer.normalize(texto.trim().toLowerCase(ES), Normalizer.Form.NFD)
                .replaceAll("(?<!n)\\p{M}", "");
        return Normalizer.normalize(sinTildes, Normalizer.Form.NFC);
    }

    /** Número con su palabra en singular o plural: (1, "compra", "compras") -> "1 compra". */
    public static String cantidad(long numero, String singular, String plural) {
        return numero + " " + (numero == 1 ? singular : plural);
    }

    /**
     * Cantidad en euros con dos decimales y punto de miles: 89.99 -> "89,99 €" · 1234567.89 -> "1.234.567,89 €".
     * BigDecimal para redondear los céntimos sin errores de double, también con cifras de 9 dígitos.
     */
    public static String euros(double cantidad) {
        BigDecimal valor = BigDecimal.valueOf(cantidad).setScale(2, RoundingMode.HALF_UP);
        return new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(ES)).format(valor)
                + ESPACIO + "€";
    }

    /** Un importe sin ceros de más, para los mensajes: 0.01 -> "0,01 €" · 100000000 -> "100.000.000 €". */
    public static String importe(double cantidad) {
        return conMiles(BigDecimal.valueOf(cantidad).stripTrailingZeros()) + ESPACIO + "€";
    }

    /**
     * Número sin decimales sobrantes y con coma: 2500.0 -> "2500" · 0.01 -> "0,01".
     * BigDecimal escribe el número tal cual, sin notación científica ("1.2E7") aunque sea muy grande.
     */
    public static String numero(double valor) {
        return BigDecimal.valueOf(valor).stripTrailingZeros().toPlainString().replace('.', ',');
    }

    /** Fecha en formato español: 2026-09-03 -> "03/09/2026" (null -> ""). */
    public static String fecha(LocalDate dia) {
        return dia == null ? "" : dia.format(DMY);
    }

    /** Lee una fecha escrita como "03/09/2026". Si está vacía, mal escrita o no existe (31/02), devuelve null. */
    public static LocalDate leerFecha(String texto) {
        try {
            return (texto == null || texto.isBlank()) ? null : LocalDate.parse(texto.trim(), DMY);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
