package com.timpact.model;

/**
 * Estado de un registro de la tabla compra.
 *
 * @author Irene Guerrero Recio
 */
public enum EstadoCompra {
    COMPRADA,    // ya la he comprado (historial)
    DESEADA,     // la quiero, pero me lo estoy pensando (lista de deseos)
    DESCARTADA   // he decidido no comprarla (cuenta como horas recuperadas)
}
