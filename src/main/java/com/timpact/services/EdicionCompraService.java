package com.timpact.services;

import com.timpact.model.Compra;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Regla de «cambios sin guardar» del formulario «Modificar compra» (Compras).
 * <p>
 * Antes de cambiar de fila, crear otra compra o cambiar de pantalla, la app pregunta si hay
 * cambios sin guardar. Hay cambios si lo escrito no coincide con la compra elegida o, si se está
 * creando una nueva, si ya se ha escrito algo. El precio se compara como número: «34,5» y «34,50»
 * son el mismo precio y no cuentan como cambio.
 *
 * @author Irene Guerrero Recio
 */
public class EdicionCompraService {

    /**
     * true si lo que hay en el formulario es distinto de {@code original}.
     *
     * @param original    la compra que se está modificando, o null si es una compra nueva
     * @param idCategoria la categoría elegida (null si no hay ninguna)
     */
    public boolean hayCambios(Compra original, String nombre, String precio, LocalDate fecha,
                              String notas, Integer idCategoria, Integer idMotivo, Boolean volveria) {
        String nombreLimpio = limpio(nombre), precioLimpio = limpio(precio), notasLimpias = limpio(notas);
        if (original == null) {                       // nueva: basta con haber escrito o elegido algo
            return !nombreLimpio.isEmpty() || !precioLimpio.isEmpty() || !notasLimpias.isEmpty()
                || idMotivo != null || volveria != null;
        }
        return !nombreLimpio.equals(limpio(original.getNombre()))
            || !mismoPrecio(precioLimpio, original.getPrecio())
            || !Objects.equals(fecha, original.getFecha())
            || !notasLimpias.equals(limpio(original.getNotas()))
            || idCategoria == null || idCategoria != original.getIdCategoria()
            || !Objects.equals(idMotivo, original.getIdMotivo())
            || !Objects.equals(volveria, original.getVolveria());
    }

    private static boolean mismoPrecio(String escrito, double precio) {
        try {
            return new BigDecimal(escrito.replace(',', '.')).compareTo(BigDecimal.valueOf(precio)) == 0;
        } catch (NumberFormatException e) {
            return false;                             // si no es un número, seguro que ha cambiado
        }
    }

    private static String limpio(String texto) {
        return texto == null ? "" : texto.trim();
    }
}
