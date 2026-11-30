package com.timpact.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Una compra, un deseo o un descarte (se distinguen por su estado). Es una fila de la tabla compra.
 *
 * @author Irene Guerrero Recio
 */
public class Compra {

    private int id;
    private String nombre;
    private double precio;
    private LocalDate fecha;              // día de la compra (o de alta del deseo)
    private LocalDateTime creadoEn;       // fecha y hora exactas de alta (pausa de reflexión)
    private EstadoCompra estado;
    private double valorHoraAplicado;     // valor de tu hora EN ESE MOMENTO
    private long minutosTrabajo;
    private String notas;
    private int idCategoria;
    private String nombreCategoria;       // no está en la tabla compra: viene del JOIN
    private int idPerfil;
    private Integer idMotivo;             // «¿Por qué lo quieres?»: opcional (null = «Sin indicar»)
    private String nombreMotivo;          // su nombre, para enseñarlo (no se guarda: viene del JOIN)
    private Boolean volveria;             // «¿Volverías a comprarlo?»: true, false o sin valorar (null)

    public Compra() { }

    public Compra(String nombre, double precio, LocalDate fecha, EstadoCompra estado,
                  double valorHoraAplicado, long minutosTrabajo, String notas,
                  int idCategoria, int idPerfil) {
        this.nombre = nombre;
        this.precio = precio;
        this.fecha = fecha;
        this.estado = estado;
        this.valorHoraAplicado = valorHoraAplicado;
        this.minutosTrabajo = minutosTrabajo;
        this.notas = notas;
        this.idCategoria = idCategoria;
        this.idPerfil = idPerfil;
        this.creadoEn = LocalDateTime.now();
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public double getPrecio() { return precio; }
    public void setPrecio(double precio) { this.precio = precio; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }

    public EstadoCompra getEstado() { return estado; }
    public void setEstado(EstadoCompra estado) { this.estado = estado; }

    public double getValorHoraAplicado() { return valorHoraAplicado; }
    public void setValorHoraAplicado(double valorHoraAplicado) { this.valorHoraAplicado = valorHoraAplicado; }

    public long getMinutosTrabajo() { return minutosTrabajo; }
    public void setMinutosTrabajo(long minutosTrabajo) { this.minutosTrabajo = minutosTrabajo; }

    public String getNotas() { return notas; }
    public void setNotas(String notas) { this.notas = notas; }

    public int getIdCategoria() { return idCategoria; }
    public void setIdCategoria(int idCategoria) { this.idCategoria = idCategoria; }

    public String getNombreCategoria() { return nombreCategoria; }
    public void setNombreCategoria(String nombreCategoria) { this.nombreCategoria = nombreCategoria; }

    public int getIdPerfil() { return idPerfil; }
    public void setIdPerfil(int idPerfil) { this.idPerfil = idPerfil; }
    public Integer getIdMotivo() { return idMotivo; }
    public void setIdMotivo(Integer idMotivo) { this.idMotivo = idMotivo; }
    public String getNombreMotivo() { return nombreMotivo; }
    public void setNombreMotivo(String nombreMotivo) { this.nombreMotivo = nombreMotivo; }
    public Boolean getVolveria() { return volveria; }
    public void setVolveria(Boolean volveria) { this.volveria = volveria; }
}