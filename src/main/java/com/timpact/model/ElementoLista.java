package com.timpact.model;

/**
 * Un elemento con nombre de una lista que la persona puede editar: una categoría o un motivo.
 *
 * @author Irene Guerrero Recio
 */
public interface ElementoLista {

    /** Id de su fila en la base de datos. */
    int getId();

    /** Nombre que se ve en pantalla. */
    String getNombre();
}
