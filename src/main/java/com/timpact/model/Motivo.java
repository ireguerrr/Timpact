package com.timpact.model;

/**
 * Motivo de una compra o de un deseo («¿Por qué lo quieres?»): «Lo necesito», «Me apetece»... o uno
 * propio como «Navidad». Es una fila de la tabla motivo; la persona puede crear, renombrar y eliminar
 * los suyos, igual que las categorías.
 *
 * @author Irene Guerrero Recio
 */
public class Motivo implements ElementoLista {

    private final int id;
    private final String nombre;

    public Motivo(int id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }

    @Override public int getId() { return id; }

    @Override public String getNombre() { return nombre; }

    @Override
    public String toString() { return nombre; }   // texto que se ve en los desplegables
}
