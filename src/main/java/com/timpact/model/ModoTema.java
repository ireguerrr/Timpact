package com.timpact.model;

/**
 * Tema que elige el usuario con el botón de tema del menú lateral.
 * AUTOMATICO (el que viene por defecto) sigue al tema claro u oscuro de Windows.
 *
 * @author Irene Guerrero Recio
 */
public enum ModoTema {
    AUTOMATICO("Automático"),
    CLARO("Claro"),
    OSCURO("Oscuro");

    private final String texto;

    ModoTema(String texto) {
        this.texto = texto;
    }

    /** Nombre para enseñar en pantalla («Automático», «Claro» u «Oscuro»). */
    public String getTexto() {
        return texto;
    }
}
