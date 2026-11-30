package com.timpact.services;

import java.time.LocalDate;

/**
 * «¿Valió la pena?»: cuándo se pregunta por una compra. Se pregunta por las compras que tienen
 * entre {@link #DIAS_MINIMOS} y {@link #DIAS_MAXIMOS} días: antes no ha dado tiempo a usarla y,
 * después, ya no se recuerda bien. Si el usuario dice «Ahora no», no se vuelve a preguntar hasta
 * el día siguiente.
 *
 * @author Irene Guerrero Recio
 */
public class ValoracionService {

    /** Preferences: día en que se dijo «Ahora no» (ese día ya no se pregunta). */
    public static final String CLAVE_POSPUESTA = "valorarPospuestaEl";
    /** Días que tiene que tener una compra para preguntar por ella. */
    public static final int DIAS_MINIMOS = 7;
    /** Días a partir de los cuales ya no se pregunta. */
    public static final int DIAS_MAXIMOS = 30;

    /** Fecha más antigua de las compras por las que se pregunta hoy. */
    public LocalDate desde(LocalDate hoy) {
        return hoy.minusDays(DIAS_MAXIMOS);
    }

    /** Fecha más reciente de las compras por las que se pregunta hoy. */
    public LocalDate hasta(LocalDate hoy) {
        return hoy.minusDays(DIAS_MINIMOS);
    }

    /**
     * Si hoy se puede preguntar: nunca se ha dicho «Ahora no» ({@code pospuestaEl} null) o se dijo
     * otro día anterior.
     */
    public boolean sePuedePreguntar(LocalDate pospuestaEl, LocalDate hoy) {
        return pospuestaEl == null || hoy.isAfter(pospuestaEl);
    }

    /** La pregunta de la caja: «¿Volverías a comprar "Auriculares"?». */
    public String pregunta(String producto) {
        return "¿Volverías a comprar «" + producto + "»?";
    }
}
