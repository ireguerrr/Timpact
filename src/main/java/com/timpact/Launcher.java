package com.timpact;

/**
 * Clase «puente»: el .jar y el .exe arrancan por aquí.
 * Evita el error «JavaFX runtime components are missing».
 *
 * @author Irene Guerrero Recio
 */
public class Launcher {
    /** Punto de entrada del .jar y del .exe. */
    public static void main(String[] args) {
        App.main(args);
    }
}
