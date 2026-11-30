package com.timpact.dao;

import com.timpact.model.Categoria;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Acceso a la tabla categoria. Toda compra tiene categoría (id_categoria NOT NULL, ON DELETE RESTRICT):
 * para borrar una categoría con compras hay que pasarlas antes a otra ({@link #eliminarYReasignar}), y
 * siempre queda al menos una.
 *
 * @author Irene Guerrero Recio
 */
public class CategoriaDAO implements ListaEditable<Categoria> {

    /** La categoría de partida para lo que no encaja en otra. Es una categoría normal: se puede renombrar o borrar. */
    public static final String OTROS = "Otros";
    /** Mensaje si se intenta borrar la última categoría. */
    public static final String MINIMO_UNA = "Debe quedar al menos una categoría.";

    /**
     * Todas las categorías por orden alfabético del español (la «Á» con la «A») y, si existe, «Otros» la
     * última: así en los desplegables y en los filtros lo general queda al final.
     */
    @Override
    public List<Categoria> listar() throws SQLException {
        List<Categoria> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement("SELECT id, nombre FROM categoria");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Categoria(rs.getInt("id"), rs.getString("nombre")));
            }
        }
        Collator alfabetico = Collator.getInstance(Locale.of("es", "ES"));
        alfabetico.setStrength(Collator.PRIMARY);                   // sin distinguir mayúsculas ni tildes
        lista.sort(Comparator.comparing((Categoria categoria) -> esOtros(categoria.getNombre()))
                             .thenComparing(Categoria::getNombre, alfabetico));
        return lista;
    }

    /** ¿Es «Otros» (sin distinguir mayúsculas)? Solo decide el orden: «Otros» no tiene ninguna otra regla. */
    public static boolean esOtros(String nombre) {
        return OTROS.equalsIgnoreCase(nombre == null ? "" : nombre.trim());
    }

    /**
     * Crea una categoría nueva y devuelve su id.
     * Si ya existe una con ese nombre, SQLite lanza un error por la restricción UNIQUE.
     */
    @Override
    public int insertar(String nombre) throws SQLException {
        try (Connection con = ConexionBD.getConexion()) {
            return insertar(con, nombre);
        }
    }

    /** Cambia el nombre de una categoría. Si el nombre ya existe, salta la restricción UNIQUE. */
    @Override
    public void renombrar(int id, String nombre) throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement("UPDATE categoria SET nombre = ? WHERE id = ?")) {
            ps.setString(1, nombre);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    /** Número de registros (compras, deseos y descartes) que usan la categoría */
    @Override
    public int contarCompras(int id) throws SQLException {
        try (Connection con = ConexionBD.getConexion()) {
            return contar(con, id);
        }
    }

    /**
     * Borra una categoría sin compras. Con compras no se puede (la base de datos lo impide: ON DELETE
     * RESTRICT): hay que usar {@link #eliminarYReasignar}. Tampoco se puede borrar la última.
     */
    @Override
    public void eliminar(int id) throws SQLException {
        try (Connection con = ConexionBD.getConexion()) {
            if (contar(con, id) > 0) {
                throw new SQLException("La categoría tiene compras: elige antes a qué categoría pasan.");
            }
            borrar(con, id);
        }
    }

    /**
     * Pasa todas las compras, deseos y descartes de una categoría a otra y la borra, en una transacción:
     * o se hace todo o no se hace nada. No se puede borrar la última categoría ni pasar a la misma.
     *
     * @param idOrigen  la categoría que se borra
     * @param idDestino la categoría a la que pasan sus registros
     */
    public void eliminarYReasignar(int idOrigen, int idDestino) throws SQLException {
        if (idOrigen == idDestino) throw new SQLException("Elige otra categoría para sus compras.");
        try (Connection con = ConexionBD.getConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement mover = con.prepareStatement(
                        "UPDATE compra SET id_categoria = ? WHERE id_categoria = ?")) {
                    mover.setInt(1, idDestino);
                    mover.setInt(2, idOrigen);
                    mover.executeUpdate();
                }
                borrar(con, idOrigen);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // Borra la categoría con la conexión recibida, si no es la última
    private static void borrar(Connection con, int id) throws SQLException {
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM categoria")) {
            if (rs.next() && rs.getInt(1) <= 1) throw new SQLException(MINIMO_UNA);
        }
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM categoria WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    // INSERT con la conexión recibida: así sirve dentro y fuera de una transacción.
    // Devuelve el id que SQLite ha dado a la categoría nueva (0 si no lo devuelve).
    private static int insertar(Connection con, String nombre) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO categoria(nombre) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nombre);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                return claves.next() ? claves.getInt(1) : 0;
            }
        }
    }

    // Número de registros que usan la categoría, con la conexión recibida
    private static int contar(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM compra WHERE id_categoria = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
