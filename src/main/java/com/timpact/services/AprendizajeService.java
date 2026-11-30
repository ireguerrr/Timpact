package com.timpact.services;

import com.timpact.model.PerfilLaboral;
import com.timpact.model.Valoraciones;
import com.timpact.util.Formato;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * «Lo que aprendes de tus compras» (Estadísticas): la métrica principal (qué parte de tus decisiones
 * son descartes), en qué motivos se van tus horas y si volverías a hacer tus compras.
 * <p>
 * Con pocos datos un porcentaje engaña (1 de 1 es un 100 %), así que cada tarjeta necesita al
 * menos {@link #MINIMO} datos; si no, enseña su estado vacío. Las frases de «Por qué compras» están en
 * {@code messages.properties} ({@code porque.N}, con {0} = motivo, {1} = tiempo y {2} = porcentaje), y
 * las de «Deseos que descartas», en un grupo por tramo de porcentaje ({@code descartes.tramoT.N}).
 *
 * @author Irene Guerrero Recio
 */
public class AprendizajeService {

    /** Datos que necesita cada tarjeta para enseñar un resultado. */
    public static final int MINIMO = 3;
    /** Motivos que se ven en «Por qué compras»; el resto se junta en «Otros». */
    public static final int MAX_MOTIVOS = 5;
    /** Nombre de la fila que junta los motivos que no caben. */
    public static final String OTROS = "Otros";

    /** Una fila de «Por qué compras»: el motivo, sus minutos y su parte del total (las filas suman 100). */
    public record FilaMotivo(String nombre, long minutos, int porcentaje) { }
    /** Primer porcentaje de cada tramo de «Deseos que descartas»: 0–24, 25–49, 50–74 y 75–100 %. */
    public static final int[] TRAMOS_DESCARTES = {0, 25, 50, 75};
    // prefijo de las frases de cada tramo: descartes.tramo1 … descartes.tramo4
    private static final String DESCARTES = "descartes.tramo";

    private final List<String> frasesPorQue = Repertorio.frases("porque");

    /**
     * Métrica principal: porcentaje de descartes sobre las decisiones (compras + descartes), redondeado.
     * null si hay menos de {@link #MINIMO} decisiones.
     */
    public Integer porcentajeDescartados(int compradas, int descartadas) {
        int decisiones = compradas + descartadas;
        return decisiones < MINIMO ? null : (int) Math.round(descartadas * 100.0 / decisiones);
    }

    /**
     * Balance de decisiones en positivo: «Has recuperado el 40 % de lo que has gastado» o, si lo
     * recuperado ya supera lo gastado, «Has recuperado más horas de las que has gastado».
     * Sin compras ni descartes, null.
     */
    public String fraseBalance(long recuperados, long gastados) {
        if (recuperados > gastados) return "Has recuperado más horas de las que has gastado.";
        if (gastados == 0) return null;
        long porcentaje = Math.round(recuperados * 100.0 / gastados);
        // con algo recuperado frente a una compra enorme, nunca «el 0 %»
        if (recuperados > 0 && porcentaje == 0) return "Has recuperado menos del 1 % de lo que has gastado.";
        return "Has recuperado el " + porcentaje + " % de lo que has gastado.";
    }

    /**
     * Estado vacío de una tarjeta de «Lo que aprendes»: cuánto falta para ver el dato, en una línea.
     * (1, "compra con motivo", "compras con motivo") -> «Te faltan 2 compras con motivo para ver esto.»;
     * con una sola, «Te falta 1 compra…».
     */
    public String textoFaltan(int tienes, String singular, String plural) {
        int faltan = Math.max(1, MINIMO - tienes);
        return (faltan == 1 ? "Te falta " : "Te faltan ") + Formato.cantidad(faltan, singular, plural) + " para ver esto.";
    }

    /** Lo que ya tienes de las {@link #MINIMO} que hacen falta, de 0 a 1 (la barra corta del estado vacío). */
    public double progresoHastaElMinimo(int tienes) {
        return Math.min(1, Math.max(0, (double) tienes / MINIMO));
    }

    /** Si hay compras con motivo suficientes para la tarjeta «Por qué compras». */
    public boolean hayMotivosSuficientes(int comprasConMotivo) {
        return comprasConMotivo >= MINIMO;
    }

    /** El nombre del motivo con más minutos (null si no hay ninguno). En un empate, el primero. */
    public String motivoPrincipal(Map<String, Long> minutosPorMotivo) {
        String mayor = null;
        for (Map.Entry<String, Long> e : minutosPorMotivo.entrySet()) {
            if (e.getValue() > 0 && (mayor == null || e.getValue() > minutosPorMotivo.get(mayor))) mayor = e.getKey();
        }
        return mayor;
    }

    /** Suma de las valoraciones de todos los motivos (y de las compras sin motivo, clave null). */
    public Valoraciones total(Map<String, Valoraciones> porMotivo) {
        Valoraciones total = Valoraciones.NINGUNA;
        for (Valoraciones valoraciones : porMotivo.values()) total = total.mas(valoraciones);
        return total;
    }

    /**
     * «¿Valió la pena?» en dos columnas: el porcentaje de las compras valoradas que volverías a hacer y
     * el de las que no, que suman exactamente 100 (método del mayor resto). Null con menos de
     * {@link #MINIMO} valoraciones (la tarjeta enseña su estado vacío).
     *
     * @return {volverías, no volverías}
     */
    public int[] porcentajesValoradas(Valoraciones total) {
        if (total.total() < MINIMO) return null;
        return porcentajesMayorResto(total.si(), total.no());
    }

    /**
     * Reparte 100 entre unas cantidades en porcentajes enteros que suman exactamente 100, con el método
     * del mayor resto: cada una se queda con la parte entera de su porcentaje y los puntos que faltan
     * hasta 100 van, de uno en uno, a las que tienen mayor parte decimal (en un empate, a la primera).
     * Así 1 de 3 y 2 de 3 dan 33 % y 67 %, y no 33 % y 66 %. Si todas son 0, todo 0.
     */
    public static int[] porcentajesMayorResto(long... cantidades) {
        int[] porcentajes = new int[cantidades.length];
        long total = 0;
        for (long cantidad : cantidades) total += cantidad;
        if (total <= 0) return porcentajes;
        long[] restos = new long[cantidades.length];
        int repartido = 0;
        for (int i = 0; i < cantidades.length; i++) {
            porcentajes[i] = (int) (cantidades[i] * 100 / total);
            restos[i] = cantidades[i] * 100 % total;
            repartido += porcentajes[i];
        }
        for (int punto = repartido; punto < 100; punto++) {
            int mayor = 0;
            for (int i = 1; i < restos.length; i++) {
                if (restos[i] > restos[mayor]) mayor = i;
            }
            porcentajes[mayor]++;
            restos[mayor] = -1;                     // cada una recibe como mucho un punto
        }
        return porcentajes;
    }

    /**
     * Las filas de «Por qué compras»: los {@value #MAX_MOTIVOS} motivos con más horas, de más a menos,
     * y el resto juntos en «Otros» (si los hay). Los porcentajes suman 100 (mayor resto).
     */
    public List<FilaMotivo> filasMotivo(Map<String, Long> minutosPorMotivo) {
        List<Map.Entry<String, Long>> orden = new ArrayList<>(minutosPorMotivo.entrySet());
        orden.removeIf(e -> e.getValue() == null || e.getValue() <= 0);
        orden.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        List<String> nombres = new ArrayList<>();
        List<Long> minutos = new ArrayList<>();
        long otros = 0;
        for (int i = 0; i < orden.size(); i++) {
            if (i < MAX_MOTIVOS) {
                nombres.add(orden.get(i).getKey());
                minutos.add(orden.get(i).getValue());
            } else {
                otros += orden.get(i).getValue();
            }
        }
        if (otros > 0) {
            nombres.add(OTROS);
            minutos.add(otros);
        }
        int[] porcentajes = porcentajesMayorResto(minutos.stream().mapToLong(Long::longValue).toArray());
        List<FilaMotivo> filas = new ArrayList<>();
        for (int i = 0; i < nombres.size(); i++) {
            filas.add(new FilaMotivo(nombres.get(i), minutos.get(i), porcentajes[i]));
        }
        return filas;
    }

    /**
     * Frase de «Por qué compras» sobre el motivo con más horas ({@code porcentaje}: su parte del total). El
     * tiempo va en la unidad de su tamaño ({@link Formato#tiempoGrandeCorto}): desde una jornada, «≈ 2,1
     * días»; por debajo, «16 h 35 min».
     */
    public String frasePorQue(String motivo, long minutos, int porcentaje, PerfilLaboral perfil, Random azar) {
        return formatear(Repertorio.elegir("porque", frasesPorQue, azar), motivo,
                Formato.tiempoGrandeCorto(minutos, perfil), porcentaje);
    }

    /**
     * Conclusión de «¿Valió la pena?»: el tiempo de las compras que no volverías a hacer, en días, semanas,
     * meses o años (nunca en horas), en la misma unidad que la columna «No volverías a comprarlas»
     * ({@link Formato#enDiasOMas}): «Según lo que has respondido, hay ≈ 1,5 días de trabajo en compras que
     * no te convencieron del todo.». Si todas te convencieron, lo dice así.
     */
    public String fraseValio(Valoraciones total, PerfilLaboral perfil) {
        if (total.no() == 0 || total.minutosNo() <= 0) {
            return "Según lo que has respondido, todas las compras que has valorado te convencieron.";
        }
        String tiempo = Formato.enDiasOMas(total.minutosNo(), perfil);
        if (tiempo == null) tiempo = Formato.tiempo(total.minutosNo());          // sin perfil, en horas
        return "Según lo que has respondido, hay " + tiempo + " en compras que no te convencieron del todo.";
    }

    /** El tramo de «Deseos que descartas» de un porcentaje: 1 (0–24 %), 2 (25–49), 3 (50–74) o 4 (75–100). */
    public int tramoDescartes(int porcentaje) {
        int tramo = 1;
        for (int i = 0; i < TRAMOS_DESCARTES.length; i++) {
            if (porcentaje >= TRAMOS_DESCARTES[i]) tramo = i + 1;
        }
        return tramo;
    }

    /**
     * Conclusión de «Deseos que descartas»: una frase de su tramo, en positivo en todos («Te tomas tu
     * tiempo con cada deseo.»). Cada tramo es su propia bolsa: no se repite ninguna hasta haberlas dicho todas.
     */
    public String fraseDescartes(int porcentaje, Random azar) {
        String prefijo = DESCARTES + tramoDescartes(porcentaje);
        return Repertorio.elegir(prefijo, Repertorio.frases(prefijo), azar);
    }

    /** Las frases de un tramo de «Deseos que descartas» (para las pruebas). */
    public static List<String> frasesDescartes(int tramo) {
        return Repertorio.frases(DESCARTES + tramo);
    }

    /** Todas las frases con datos de «Por qué compras» (para las pruebas). */
    public List<String> todas() {
        return new ArrayList<>(frasesPorQue);
    }

    /**
     * Rellena una frase: {0} = el nombre del motivo tal como lo escribió la persona («Navidad», «Me
     * apetece»), {1} = tiempo y {2} = porcentaje. Si la frase empieza por el motivo, con mayúscula.
     */
    static String formatear(String frase, String motivo, long minutos, int porcentaje) {
        return formatear(frase, motivo, Formato.tiempo(minutos), porcentaje);
    }

    // Igual, con el tiempo ya escrito («≈ 2,1 días» o «16 h 35 min»)
    static String formatear(String frase, String motivo, String tiempo, int porcentaje) {
        String textoMotivo = motivo == null ? "" : motivo;
        return conMayuscula(new MessageFormat(frase, Formato.ES).format(new Object[]{textoMotivo, tiempo,
                String.valueOf(porcentaje)}));
    }

    // Si la frase empieza por el motivo (por ejemplo, «para animarme» explica…), su primera letra va en
    // mayúscula. Se saltan las comillas; si lo primero es una cifra («12 h de…»), no se cambia nada.
    private static String conMayuscula(String texto) {
        for (int i = 0; i < texto.length(); i++) {
            char letra = texto.charAt(i);
            if (Character.isLetter(letra)) {
                return texto.substring(0, i) + String.valueOf(letra).toUpperCase(Formato.ES) + texto.substring(i + 1);
            }
            if (Character.isDigit(letra)) return texto;
        }
        return texto;
    }
}
