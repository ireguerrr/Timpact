package com.timpact.model;

/**
 * Respuestas a «¿Volverías a comprarlo?» de un grupo de compras (todas, o las de un motivo).
 *
 * @param si        compras que volverías a hacer
 * @param no        compras que no volverías a hacer
 * @param minutosNo minutos de trabajo de las que no volverías a hacer
 * @param minutosSi minutos de trabajo de las que sí volverías a hacer
 *
 * @author Irene Guerrero Recio
 */
public record Valoraciones(int si, int no, long minutosNo, long minutosSi) {

    /** Sin ninguna valoración. */
    public static final Valoraciones NINGUNA = new Valoraciones(0, 0, 0, 0);

    /** Sin los minutos de las que sí volverías a hacer (cuando no hacen falta, como en las pruebas). */
    public Valoraciones(int si, int no, long minutosNo) {
        this(si, no, minutosNo, 0);
    }

    /** Cuántas compras tienen respuesta. */
    public int total() {
        return si + no;
    }

    /** Suma de dos grupos de valoraciones. */
    public Valoraciones mas(Valoraciones otras) {
        return new Valoraciones(si + otras.si, no + otras.no, minutosNo + otras.minutosNo, minutosSi + otras.minutosSi);
    }
}
