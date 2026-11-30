package com.timpact.ui;

import com.timpact.dao.CategoriaDAO;
import com.timpact.dao.CompraDAO;
import com.timpact.dao.PerfilDAO;
import com.timpact.model.Categoria;
import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import com.timpact.services.CalculadoraService;
import com.timpact.services.DeseosService;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Datos de prueba para revisar las pantallas con un uso realista: un perfil, compras de
 * varios meses y categorías, deseos en pausa y listos, y algunos descartados.
 * <p>
 * Escribe en la base de datos de la carpeta indicada con {@code -Dtimpact.carpeta} (las pruebas
 * la ponen siempre en una carpeta temporal): nunca en la base de datos real.
 */
final class DatosDePrueba {

    private final CompraDAO compraDAO = new CompraDAO();
    private final CategoriaDAO categoriaDAO = new CategoriaDAO();
    private final CalculadoraService calc = new CalculadoraService();
    private PerfilLaboral perfil;
    private double valorHora;

    /** Rellena la base de datos (ya inicializada) con el perfil y los registros de ejemplo. */
    void cargar() throws SQLException {
        PerfilDAO perfilDAO = new PerfilDAO();
        PerfilLaboral nuevo = new PerfilLaboral(1500, 40, 8);          // 8,66 €/h
        nuevo.setNombre("Alex");
        perfilDAO.guardar(nuevo);
        perfil = perfilDAO.obtener();
        valorHora = calc.valorHora(perfil.getIngresoMensual(), perfil.getHorasSemanales());

        LocalDate hoy = LocalDate.now();
        // Este mes (en los primeros días, para que siempre sean anteriores a hoy)
        compra("Compra semanal", 64.75, "Alimentación", hoy.withDayOfMonth(1), LO_NECESITO, true);
        compra("Entradas de cine", 19.90, "Ocio", hoy.withDayOfMonth(1), ME_APETECE, true);
        compra("Cojines para el sofá", 34.50, "Hogar", hoy, PARA_ANIMARME, null);
        // Hace 12 días y sin valorar: Compras pregunta «¿Volverías a comprar…?»
        compra("Camiseta estampada", 24.90, "Ropa", hoy.minusDays(12), POR_ABURRIMIENTO, null);
        // Mes pasado (días 1 y 2: así entran en la comparación de «los mismos días»)
        compra("Auriculares inalámbricos", 89.99, "Tecnología", hoy.minusMonths(1).withDayOfMonth(1), ME_APETECE, true);
        compra("Chaqueta de entretiempo", 79.00, "Ropa", hoy.minusMonths(1).withDayOfMonth(2), PARA_ANIMARME, false);
        compra("Cena con amigos", 42.30, "Ocio", hoy.minusMonths(1).withDayOfMonth(15), ME_APETECE, true);
        compra("Compra semanal", 58.20, "Alimentación", hoy.minusMonths(1).withDayOfMonth(20), LO_NECESITO, true);
        // Meses anteriores
        compra("Lámpara de lectura", 45.00, "Hogar", hoy.minusMonths(2).withDayOfMonth(5), LO_NECESITO, true);
        compra("Zapatillas de correr", 95.00, "Ropa", hoy.minusMonths(2).withDayOfMonth(12), POR_ABURRIMIENTO, false);
        compra("Concierto", 55.00, "Ocio", hoy.minusMonths(3).withDayOfMonth(8), ES_UN_REGALO, true);
        compra("Ratón ergonómico", 39.99, "Tecnología", hoy.minusMonths(3).withDayOfMonth(19), POR_ABURRIMIENTO, false);
        compra("Compra semanal", 61.40, "Alimentación", hoy.minusMonths(4).withDayOfMonth(3), null, null);
        // Un motivo propio: en Estadísticas cuenta como uno más
        compra("Esterilla", 25.00, "Ocio", hoy.minusMonths(4).withDayOfMonth(9),
               new com.timpact.dao.MotivoDAO().insertar("Yoga"), null);
        compra("Altavoz bluetooth", 129.00, "Tecnología", hoy.minusMonths(5).withDayOfMonth(10), PARA_ANIMARME, false);

        // Deseos: dos listos para decidir y dos aún en pausa
        LocalDateTime ahora = LocalDateTime.now();
        deseo("Teclado mecánico", 119.00, "Tecnología", ahora.minusDays(5));
        deseo("Mochila de viaje", 69.90, "Ropa", ahora.minusHours(DeseosService.HORAS_PAUSA + 2));
        deseo("Cafetera italiana", 32.00, "Hogar", ahora.minusHours(20));
        deseo("Juego de mesa", 44.95, "Ocio", ahora.minusHours(3));

        // Descartados: suman horas recuperadas
        registro("Reloj inteligente", 199.00, "Tecnología", hoy.minusMonths(1).withDayOfMonth(10), EstadoCompra.DESCARTADA);
        registro("Sudadera", 49.90, "Ropa", hoy.withDayOfMonth(1), EstadoCompra.DESCARTADA);
    }

    // Ids de los motivos de partida (01_crear_tablas.sql)
    private static final int LO_NECESITO = 1, ME_APETECE = 2, ES_UN_REGALO = 3, POR_ABURRIMIENTO = 4, PARA_ANIMARME = 5;

    private void compra(String nombre, double precio, String categoria, LocalDate fecha, Integer idMotivo,
                        Boolean volveria) throws SQLException {
        Compra c = nueva(nombre, precio, categoria, fecha, EstadoCompra.COMPRADA);
        c.setIdMotivo(idMotivo);
        c.setVolveria(volveria);
        compraDAO.insertar(c);
    }

    private void deseo(String nombre, double precio, String categoria, LocalDateTime creadoEn) throws SQLException {
        Compra c = nueva(nombre, precio, categoria, creadoEn.toLocalDate(), EstadoCompra.DESEADA);
        c.setCreadoEn(creadoEn);
        compraDAO.insertar(c);
    }

    private void registro(String nombre, double precio, String categoria, LocalDate fecha, EstadoCompra estado)
            throws SQLException {
        compraDAO.insertar(nueva(nombre, precio, categoria, fecha, estado));
    }

    private Compra nueva(String nombre, double precio, String categoria, LocalDate fecha, EstadoCompra estado)
            throws SQLException {
        return new Compra(nombre, precio, fecha, estado, valorHora, calc.minutosDeTrabajo(precio, valorHora),
                null, idCategoria(categoria), perfil.getId());
    }

    private int idCategoria(String nombre) throws SQLException {
        return categoriaDAO.listar().stream().filter(c -> c.getNombre().equals(nombre))
                .mapToInt(Categoria::getId).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No existe la categoría " + nombre));
    }
}
