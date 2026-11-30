package com.timpact.services;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.Random;
import java.util.ResourceBundle;
import java.util.function.Function;

/**
 * Las frases que varían (equivalencias, reflexiones, frases de Deseos, conclusiones...): todas viven
 * en {@code com/timpact/i18n/messages.properties}, numeradas ({@code prefijo.1}, {@code prefijo.2}...),
 * nunca en el código. Para añadir una frase basta con añadir la clave siguiente.
 * <p>
 * Al elegir, cada sección usa una «bolsa»: se barajan todas sus frases y van saliendo sin repetir
 * ninguna hasta agotarlas. Entonces se vuelven a barajar, y la última que salió nunca es la primera de
 * la ronda nueva. La bolsa de cada sección se guarda en memoria mientras la app está abierta, así que
 * no se repite aunque se cierre y se vuelva a abrir la pantalla.
 *
 * @author Irene Guerrero Recio
 */
public final class Repertorio {

    /** Ruta del archivo de textos. */
    public static final String MENSAJES = "com.timpact.i18n.messages";
    // La app está en español: se lee siempre messages.properties, sin depender del idioma de Windows
    private static final ResourceBundle TEXTOS = ResourceBundle.getBundle(MENSAJES, Locale.ROOT,
            ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
    // sección -> lo que queda en su bolsa (las claves, en el orden en que saldrán) y la última que salió
    private static final Map<String, List<Object>> BOLSAS = new HashMap<>();
    private static final Map<String, Object> ULTIMAS = new HashMap<>();

    private Repertorio() {
    }

    /** El texto de una clave. */
    public static String texto(String clave) {
        return TEXTOS.getString(clave);
    }

    /**
     * Cambia el último espacio de la frase por uno que no deja partir la línea: si la frase no cabe en
     * una línea, baja con su penúltima palabra y nunca queda una palabra sola en la última línea
     * («…para pensarlo con / calma.» en lugar de «…con calma / .»). Solo si hay más de dos palabras.
     */
    public static String sinPalabraSuelta(String frase) {
        int ultimo = frase.lastIndexOf(' ');
        if (ultimo <= 0 || frase.indexOf(' ') == ultimo) return frase;
        return frase.substring(0, ultimo) + "\u00A0" + frase.substring(ultimo + 1);
    }

    /** true si la clave existe en el archivo de textos. */
    public static boolean existe(String clave) {
        return TEXTOS.containsKey(clave);
    }

    /**
     * Las frases {@code prefijo.1}, {@code prefijo.2}... hasta la primera que falte. El último espacio de
     * cada una no deja partir la línea ({@link #sinPalabraSuelta}): ninguna acaba con una palabra sola.
     */
    public static List<String> frases(String prefijo) {
        List<String> frases = new ArrayList<>();
        for (int i = 1; ; i++) {
            try {
                frases.add(sinPalabraSuelta(TEXTOS.getString(prefijo + "." + i)));
            } catch (MissingResourceException e) {
                if (frases.isEmpty()) throw new IllegalStateException("No hay frases «" + prefijo + "» en " + MENSAJES);
                return frases;
            }
        }
    }

    /**
     * Una de las opciones de esta {@code seccion}, sacada de su bolsa: no se repite ninguna hasta haber
     * enseñado todas, y la última que salió nunca abre la ronda siguiente. Las opciones pueden ser frases
     * o cualquier otro valor que se compare con equals.
     */
    public static <T> T elegir(String seccion, List<T> opciones, Random azar) {
        return elegir(seccion, opciones, azar, opcion -> opcion);
    }

    /**
     * Lo mismo, cuando las opciones cambian de una vez a otra (las equivalencias: «3 tardes» o «4 tardes»
     * según los minutos): {@code clave} dice qué opciones son «la misma» aunque su texto cambie. Si en la
     * bolsa no queda ninguna de las opciones de ahora, empieza una ronda nueva con ellas.
     */
    public static synchronized <T> T elegir(String seccion, List<T> opciones, Random azar, Function<T, Object> clave) {
        if (opciones.isEmpty()) throw new IllegalArgumentException("No hay opciones para «" + seccion + "»");
        Map<Object, T> porClave = new HashMap<>();
        opciones.forEach(o -> porClave.putIfAbsent(clave.apply(o), o));
        List<Object> bolsa = BOLSAS.get(seccion);
        if (bolsa == null || bolsa.stream().noneMatch(porClave::containsKey)) {
            bolsa = rondaNueva(new ArrayList<>(porClave.keySet()), ULTIMAS.get(seccion), azar);
            BOLSAS.put(seccion, bolsa);
        }
        // la primera de la bolsa que sirva ahora: la bolsa ya está barajada
        for (Iterator<Object> it = bolsa.iterator(); it.hasNext(); ) {
            Object siguiente = it.next();
            if (porClave.containsKey(siguiente)) {
                it.remove();
                ULTIMAS.put(seccion, siguiente);
                return porClave.get(siguiente);
            }
        }
        throw new IllegalStateException("La bolsa de «" + seccion + "» no tiene ninguna opción válida");
    }

    // Baraja todas las claves; si la última que salió quedara la primera, la cambia por otra
    private static List<Object> rondaNueva(List<Object> claves, Object ultima, Random azar) {
        Collections.shuffle(claves, azar);
        if (claves.size() > 1 && claves.get(0).equals(ultima)) {
            Collections.swap(claves, 0, 1 + azar.nextInt(claves.size() - 1));
        }
        return claves;
    }
}
