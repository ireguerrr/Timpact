package com.timpact.model;

/**
 * Perfil laboral del usuario: la base para calcular el valor de su hora (RN-01).
 *
 * @author Irene Guerrero Recio
 */
public class PerfilLaboral {
    /** Semanas que tiene un mes de media: 52 semanas / 12 meses ≈ 4,33 (RN-01). */
    public static final double SEMANAS_POR_MES = 4.33;

    private int id;                 // 0 = todavía no está guardado en la BD
    private String nombre;          // cómo quiere que la app le llame (opcional)
    private double ingresoMensual;  // neto, en euros
    private double horasSemanales;
    private double horasDiarias;


    public PerfilLaboral(double ingresoMensual, double horasSemanales, double horasDiarias) {
        this.ingresoMensual = ingresoMensual;
        this.horasSemanales = horasSemanales;
        this.horasDiarias = horasDiarias;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public double getIngresoMensual() { return ingresoMensual; }
    public void setIngresoMensual(double ingresoMensual) { this.ingresoMensual = ingresoMensual; }
    public double getHorasSemanales() { return horasSemanales; }
    public void setHorasSemanales(double horasSemanales) { this.horasSemanales = horasSemanales; }
    public double getHorasDiarias() { return horasDiarias; }
    public void setHorasDiarias(double horasDiarias) { this.horasDiarias = horasDiarias; }
}
