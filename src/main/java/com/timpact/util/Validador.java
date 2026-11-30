package com.timpact.util;

/**
 * Comprueba lo que escribe el usuario. Si algo está mal, lanza
 * IllegalArgumentException con un mensaje claro para mostrarlo en pantalla.
 * Todos los límites de los formularios están aquí, en un único sitio.
 *
 * @author Irene Guerrero Recio
 */
public class Validador {

    // Compras, deseos y categorías
    public static final int MAX_PRODUCTO = 60;
    public static final int MAX_CATEGORIA = 30;
    public static final int MAX_NOTAS = 200;
    public static final int MAX_MOTIVO = 24;              // nombre de un motivo («Navidad»)
    public static final int MAX_MOTIVOS = 10;             // motivos que caben como píldoras en la Calculadora
    /** RN-05: precio mínimo de una compra, en euros. */
    public static final double PRECIO_MINIMO = 0.01;
    /**
     * RN-05: precio máximo de una compra, en euros (100 millones, con 2 decimales): da cabida a una casa,
     * un coche o una reforma. Es el único sitio con esta cifra: la leen el Validador, CalculadoraService,
     * los mensajes de error y la actualización de la base de datos (y una prueba comprueba que el CHECK de
     * 01_crear_tablas.sql dice lo mismo).
     */
    public static final double PRECIO_MAXIMO = 100_000_000;

    // Perfil laboral
    public static final int MAX_NOMBRE = 30;              // cómo quiere que la app le llame
    // Límites de RN-05
    public static final double INGRESO_MIN = 1;
    public static final double INGRESO_MAX = 1_000_000;
    public static final double HORAS_MIN = 1;
    public static final double HORAS_DIA_MAX = 24;        // un día no tiene más horas
    public static final double HORAS_SEMANA_MAX = 24 * 7; // 168: tampoco una semana

    // Solo dígitos y, si hay decimales, una coma o un punto con 1 o 2 cifras: "89", "89,9", "89.99".
    // Así se rechazan textos que Java sí convertiría en número ("NaN", "1e3", "5d"), precios con
    // céntimos imposibles ("89,999") y los puntos de miles ("1.500"), que Java leería como 1,5.
    private static final String FORMATO_NUMERO = "\\d+([.,]\\d{1,2})?";
    // Un importe escrito con puntos de miles: «1.500.000,50» o «2.000»
    private static final String CON_PUNTOS_DE_MILES = "\\d{1,3}(\\.\\d{3})+(,\\d{1,2})?";

    /** Texto obligatorio con longitud máxima. Devuelve el texto sin espacios al principio ni al final. */
    public static String texto(String valor, String campo, int max) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Completa «" + campo + "».");
        }
        if (valor.trim().length() > max) {
            throw new IllegalArgumentException("Acorta «" + campo + "»: como máximo " + max + " caracteres.");
        }
        return valor.trim();
    }

    /**
     * Texto opcional con longitud máxima: vacío o solo espacios -> null; si no, el texto sin espacios al
     * principio ni al final. Si es demasiado largo, IllegalArgumentException.
     */
    public static String textoOpcional(String valor, String campo, int max) {
        if (valor == null || valor.isBlank()) return null;
        if (valor.trim().length() > max) {
            throw new IllegalArgumentException("Acorta «" + campo + "»: como máximo " + max + " caracteres.");
        }
        return valor.trim();
    }

    /**
     * RN-05: el precio de una compra, entre {@link #PRECIO_MINIMO} y {@link #PRECIO_MAXIMO}, con coma o
     * punto y como mucho 2 decimales. Si se ha pegado con puntos de miles («1.500.000,50»), lo dice con un
     * ejemplo; si se sale de los límites: «El precio debe estar entre 0,01 € y 100.000.000 €.»
     */
    public static double precio(String valor) {
        if (valor != null && valor.strip().matches(CON_PUNTOS_DE_MILES)) {
            throw new IllegalArgumentException("Escribe el precio sin puntos de miles, por ejemplo 1500000,50.");
        }
        double precio = decimal(valor, "Precio", 0, Double.MAX_VALUE);
        if (precio < PRECIO_MINIMO || precio > PRECIO_MAXIMO) {
            throw new IllegalArgumentException("El precio debe estar entre " + Formato.importe(PRECIO_MINIMO)
                    + " y " + Formato.importe(PRECIO_MAXIMO) + ".");
        }
        return precio;
    }

    /** Número decimal entre un mínimo y un máximo que acepta coma o punto: "89,99" o "89.99". */
    public static double decimal(String valor, String campo, double min, double max) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Completa «" + campo + "».");
        }
        String limpio = valor.trim();
        if (!limpio.matches(FORMATO_NUMERO)) {
            throw new IllegalArgumentException("Escribe «" + campo + "» con números, sin puntos de miles "
                    + "y con 2 decimales como máximo (por ejemplo, 1500 o 49,99).");
        }
        double numero = Double.parseDouble(limpio.replace(',', '.'));
        if (numero < min || numero > max) {
            throw new IllegalArgumentException("Escribe en «" + campo + "» un valor entre "
                    + Formato.numero(min) + " y " + Formato.numero(max) + ".");
        }
        return numero;
    }
}
