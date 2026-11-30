package com.timpact.services;

import com.timpact.model.Compra;
import com.timpact.util.Formato;
import java.time.LocalDate;
import java.util.List;

/**
 * Aviso de Compras para valorar las compras que nadie ha valorado con «¿Volverías a comprarlo?», que es
 * lo que necesita «¿Valió la pena?» en Estadísticas. Sale a partir de {@value #MINIMO_VALORAR} compras sin
 * valorar, con el botón «Valorar ahora». Con «Ahora no» se aparta {@value #DIAS_OCULTO} días. Nunca
 * coincide con la pregunta «¿Volverías a comprar…?» de una compra concreta, que va antes.
 * <p>
 * Solo cuentan como «sin valorar» las compras de {@link ValoracionService#DIAS_MINIMOS} días o más
 * ({@link ValoracionService#hasta}): antes aún no ha dado tiempo a usarlas. Es la misma definición que
 * la línea «… sin valorar» de «¿Valió la pena?» en Estadísticas, así las dos pantallas dan el mismo número.
 * <p>
 * No avisa de compras sin categoría: en la base de datos toda compra tiene una (id_categoria NOT NULL).
 *
 * @author Irene Guerrero Recio
 */
public class AvisoComprasService {

    /** Preferences: día en que se dijo «Ahora no» al aviso (se aparta {@value #DIAS_OCULTO} días). */
    public static final String CLAVE_OCULTO = "valorarAvisoOcultoEl";
    /**
     * Compras sin valorar (de {@link ValoracionService#DIAS_MINIMOS} días o más) a partir de las que se
     * avisa: «¿Valió la pena?» necesita pocas compras valoradas para decir algo, y las compras que se
     * pueden valorar se acumulan despacio.
     */
    public static final int MINIMO_VALORAR = 3;
    /** Días que el aviso se queda oculto después de «Ahora no». */
    public static final int DIAS_OCULTO = 7;
    /** El texto del botón principal del aviso. */
    public static final String BOTON = "Valorar ahora";

    private final ValoracionService valoracion = new ValoracionService();

    /**
     * La frase del aviso de hoy, o null si no toca enseñarlo.
     *
     * @param sinValorar    compras sin valorar de {@link ValoracionService#DIAS_MINIMOS} días o más
     * @param ocultoEl      día en que se pulsó «Ahora no» (null si nunca)
     * @param hayPregunta   si ya se ve la caja de «¿Volverías a comprar…?» (una sola caja a la vez)
     */
    public String aviso(int sinValorar, LocalDate ocultoEl, LocalDate hoy, boolean hayPregunta) {
        if (hayPregunta || sinValorar < MINIMO_VALORAR) return null;
        if (ocultoEl != null && hoy.isBefore(ocultoEl.plusDays(DIAS_OCULTO))) return null;
        return texto(sinValorar);
    }

    /** «Tienes 7 compras sin valorar. Si respondes «¿Volverías a comprarlo?», …» (con una: «Tienes 1 compra…»). */
    public String texto(int sinValorar) {
        return "Tienes " + Formato.cantidad(sinValorar, "compra", "compras") + " sin valorar. "
             + "Si respondes «¿Volverías a comprarlo?», Estadísticas te enseña cuáles te compensaron.";
    }

    /** Última fecha de compra que ya cuenta como «sin valorar» hoy (las de hace 7 días o más). */
    public LocalDate valorablesHasta(LocalDate hoy) {
        return valoracion.hasta(hoy);
    }

    /** De una lista de compras, las que están sin valorar y tienen ya 7 días o más («Valorar ahora»). */
    public List<Compra> sinValorar(List<Compra> compras, LocalDate hoy) {
        LocalDate hasta = valorablesHasta(hoy);
        return compras.stream().filter(c -> c.getVolveria() == null && !c.getFecha().isAfter(hasta)).toList();
    }
}
