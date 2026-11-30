package com.timpact.services;

import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import com.timpact.util.Formato;
import com.timpact.util.Validador;

/**
 * La lógica de negocio de Timpact: solo fórmulas, sin pantallas ni SQL.
 *
 * @author Irene Guerrero Recio
 */
public class CalculadoraService {

    private static final int DIAS_POR_SEMANA = 7;

    /** Botón «Descartar» con su recompensa a la vista: «Descartar · +10 h 23 min» (sin minutos, «Descartar»). */
    public String textoDescartar(Long minutos) {
        return minutos == null ? "Descartar" : "Descartar · +" + Formato.tiempo(minutos);
    }

    /**
     * Texto del diálogo «¿Cómo se calcula?» de Perfil: la fórmula, la cuenta con los datos del perfil y
     * por qué 4,33. «Ingreso mensual ÷ (Horas semanales × 4,33)» / «1500 € ÷ (40 × 4,33) = 8,66 €/h».
     */
    public String explicacionValorHora(PerfilLaboral perfil) {
        return "Ingreso mensual ÷ (Horas semanales × " + Formato.numero(PerfilLaboral.SEMANAS_POR_MES) + ")\n"
             + Formato.numero(perfil.getIngresoMensual()) + Formato.ESPACIO + "€ ÷ (" + Formato.numero(perfil.getHorasSemanales())
             + " × " + Formato.numero(PerfilLaboral.SEMANAS_POR_MES) + ") = "
             + Formato.euros(valorHora(perfil.getIngresoMensual(), perfil.getHorasSemanales())) + "/h\n\n"
             + "Usamos " + Formato.numero(PerfilLaboral.SEMANAS_POR_MES) + " porque es la media de semanas que tiene un mes.";
    }

    /**
     * Frase de debajo de la barra del mes: «Este producto supone 10 h 23 min de tus 173 horas de
     * trabajo al mes, aproximadamente.» (las horas del mes, horas semanales × 4,33 redondeadas).
     */
    public String textoParteDelMes(long minutos, double horasSemanales) {
        long horasMes = Math.round(horasSemanales * PerfilLaboral.SEMANAS_POR_MES);
        return "Este producto supone " + Formato.tiempo(minutos) + " de tus "
             + Formato.cantidad(horasMes, "hora", "horas") + " de trabajo al mes, aproximadamente.";
    }

    /**
     * Motivo que se guarda con una decisión: el elegido si compras o lo añades a la lista de deseos;
     * si lo descartas, ninguno (no hay compra que explicar).
     */
    public Integer motivoAGuardar(EstadoCompra decision, Integer idMotivo) {
        return decision == EstadoCompra.DESCARTADA ? null : idMotivo;
    }

    /** RN-01: valor de la hora = ingreso mensual / (horas semanales x 4,33) */
    public double valorHora(double ingresoMensual, double horasSemanales) {
        if (ingresoMensual <= 0 || horasSemanales <= 0) {
            throw new IllegalArgumentException("Los ingresos y las horas deben ser mayores que 0");
        }
        return ingresoMensual / (horasSemanales * PerfilLaboral.SEMANAS_POR_MES);
    }

    /**
     * RN-02: minutos de trabajo = redondeo(precio / valor hora x 60), como mínimo 1.
     * Todo lo que cuesta dinero cuesta algo de tiempo: sin el mínimo, un precio muy pequeño
     * (menos de ~0,07 € con 8,66 €/h) daría «0 h 0 min».
     */
    public long minutosDeTrabajo(double precio, double valorHora) {
        if (precio <= 0 || valorHora <= 0) {
            throw new IllegalArgumentException("El precio y el valor de la hora deben ser mayores que 0");
        }
        if (precio > Validador.PRECIO_MAXIMO) {
            throw new IllegalArgumentException("El precio no puede pasar de " + Formato.importe(Validador.PRECIO_MAXIMO));
        }
        return Math.max(1, Math.round(precio / valorHora * 60));
    }

    /**
     * RN-05 (parte de la jornada): la jornada diaria tiene que encajar con la semanal.
     * No se puede trabajar más horas en un día que en toda la semana,
     * ni hacer las horas de la semana en menos de 7 días.
     * El resto de RN-05 son los límites de los valores numéricos (precio, ingreso
     * y horas), que se comprueban en Validador y en las restricciones de la base de datos.
     * Devuelve el motivo del error, o null si los datos son coherentes.
     */
    public String errorJornada(double horasSemanales, double horasDiarias) {
        if (horasDiarias > horasSemanales) {
            return "Las horas por día no pueden superar las horas por semana";
        }
        if (horasDiarias * DIAS_POR_SEMANA < horasSemanales) {
            return "Con esas horas al día no llegas a las semanales ni trabajando 7 días. Revisa los dos datos.";
        }
        return null;
    }

    /**
     * La etiqueta de la barra del mes laboral: «6 % de tu mes laboral». Por debajo del 1 %, «Menos del
     * 1 % de tu mes laboral» (nunca «0 %»); con importes enormes, la cifra real con punto de miles
     * («5.773 % de tu mes laboral»): la barra se queda llena, pero el texto no se recorta.
     */
    public String textoPorcentajeDelMes(double porcentaje) {
        if (porcentaje < 1) return "Menos del 1 % de tu mes laboral";
        return String.format(Formato.ES, "%,.0f %% de tu mes laboral", porcentaje);
    }

    /** A partir de este precio, la Calculadora sugiere tomarse tiempo para decidir (no bloquea). */
    public static final double PRECIO_COMPRA_GRANDE = 10_000;
    /** El texto de esa sugerencia, en el aviso azul de la Calculadora. */
    public static final String TEXTO_COMPRA_GRANDE = "Es una compra grande: tómate tu tiempo para decidir.";

    /** true si el precio pasa de {@link #PRECIO_COMPRA_GRANDE}: entonces se enseña {@link #TEXTO_COMPRA_GRANDE}. */
    public boolean esCompraGrande(double precio) {
        return precio > PRECIO_COMPRA_GRANDE;
    }

    /** Equivalencia: qué % de tu mes de trabajo supone (puede pasar de 100 si cuesta más de un mes) */
    public double porcentajeDelMes(long minutos, double horasSemanales) {
        return minutos / (horasSemanales * PerfilLaboral.SEMANAS_POR_MES * 60) * 100;
    }
}
