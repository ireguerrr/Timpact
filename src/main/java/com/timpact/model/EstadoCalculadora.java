package com.timpact.model;

/**
 * Lo que hay escrito y calculado en la Calculadora. Vive en memoria mientras la app está abierta, así
 * el cálculo no se pierde al cambiar de pantalla y volver. No se guarda en la base de datos y se vacía
 * al decidir («Lo compro», «Añadir a la lista de deseos» o «Descartar»).
 *
 * @author Irene Guerrero Recio
 */
public final class EstadoCalculadora {

    /** El estado de la Calculadora: hay una sola Calculadora en la app. */
    public static final EstadoCalculadora ACTUAL = new EstadoCalculadora();

    private String producto = "";
    private String precio = "";
    private Integer idCategoria;
    private Integer idMotivo;
    private boolean calculado;
    private Integer ultimaCategoria;     // la última con la que se guardó algo; no se vacía al decidir

    private EstadoCalculadora() {
    }

    public String getProducto() { return producto; }
    public void setProducto(String producto) { this.producto = producto == null ? "" : producto; }
    public String getPrecio() { return precio; }
    public void setPrecio(String precio) { this.precio = precio == null ? "" : precio; }
    public Integer getIdCategoria() { return idCategoria; }
    public void setIdCategoria(Integer idCategoria) { this.idCategoria = idCategoria; }
    public Integer getIdMotivo() { return idMotivo; }
    public void setIdMotivo(Integer idMotivo) { this.idMotivo = idMotivo; }

    /**
     * La última categoría con la que se ha guardado una compra o un deseo en esta sesión (Calculadora o
     * Compras): es la que proponen los desplegables. No se borra al decidir, solo al cerrar la app.
     */
    public Integer getUltimaCategoria() { return ultimaCategoria; }
    public void setUltimaCategoria(Integer ultimaCategoria) { this.ultimaCategoria = ultimaCategoria; }

    /** Si al volver hay que enseñar otra vez el resultado (se recalcula con el perfil de ese momento). */
    public boolean isCalculado() { return calculado; }
    public void setCalculado(boolean calculado) { this.calculado = calculado; }

    /** Deja la Calculadora como al abrir la app. */
    public void vaciar() {
        producto = "";
        precio = "";
        idCategoria = null;
        idMotivo = null;
        calculado = false;
    }
}
