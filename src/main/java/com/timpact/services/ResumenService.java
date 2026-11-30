package com.timpact.services;

import com.timpact.model.Compra;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Totales de la lista que se ve en una tabla (horas y euros), para su fila de totales: así respetan
 * los mismos filtros que las filas y no hace falta otra consulta. Los totales de todo el historial
 * los calcula la base de datos (CompraDAO).
 *
 * @author Irene Guerrero Recio
 */
public class ResumenService {

    /** Suma de los minutos de trabajo de la lista (lista vacía: 0). */
    public long totalMinutos(List<Compra> compras) {
        return compras.stream().mapToLong(Compra::getMinutosTrabajo).sum();
    }

    /**
     * Suma de los precios en euros, redondeada a 2 decimales (lista vacía: 0).
     * Se suma con BigDecimal porque los double acumulan errores: 0,1 + 0,2 daría 0,30000000000000004.
     */
    public double totalEuros(List<Compra> compras) {
        BigDecimal total = BigDecimal.ZERO;
        for (Compra compra : compras) {
            total = total.add(BigDecimal.valueOf(compra.getPrecio()));
        }
        return total.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
