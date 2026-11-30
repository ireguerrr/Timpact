package com.timpact.model;

/**
 * Categoría de los productos (Ocio, Tecnología...). Es una fila de la tabla categoria.
 *
 * @author Irene Guerrero Recio
 */
public class Categoria implements ElementoLista {

    private final int id;
    private final String nombre;

    public Categoria(int id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }

    @Override public int getId() { return id; }

    @Override public String getNombre() { return nombre; }

    @Override
    public String toString() { return nombre; }   // texto que se ve en los ComboBox
}
