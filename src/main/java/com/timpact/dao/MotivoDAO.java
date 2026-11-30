package com.timpact.dao;

import com.timpact.model.Motivo;
import com.timpact.util.Validador;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a la tabla motivo. Como mucho hay {@link Validador#MAX_MOTIVOS} motivos y los nombres no se
 * repiten (sin distinguir mayúsculas: UNIQUE COLLATE NOCASE en la tabla). Al eliminar un motivo, sus
 * compras y deseos no se borran: se quedan sin motivo («Sin indicar»).
 *
 * @author Irene Guerrero Recio
 */
public class MotivoDAO implements ListaEditable<Motivo> {

    /** Cómo se ve en pantalla una compra sin motivo. */
    public static final String SIN_INDICAR = "Sin indicar";

    /** Todos los motivos, en el orden en que se crearon (los de partida primero). */
    @Override
    public List<Motivo> listar() throws SQLException {
        List<Motivo> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement("SELECT id, nombre FROM motivo ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Motivo(rs.getInt("id"), rs.getString("nombre")));
            }
        }
        return lista;
    }

    /**
     * Crea un motivo y devuelve su id. Con {@link Validador#MAX_MOTIVOS} motivos ya no se puede crear
     * otro (IllegalArgumentException); un nombre repetido lo rechaza la restricción UNIQUE.
     */
    @Override
    public int insertar(String nombre) throws SQLException {
        try (Connection con = ConexionBD.getConexion()) {
            if (contarMotivos(con) >= Validador.MAX_MOTIVOS) {
                throw new IllegalArgumentException("Puedes tener como máximo " + Validador.MAX_MOTIVOS
                        + " motivos. Elimina o renombra uno para hacer sitio.");
            }
            return insertar(con, nombre);
        }
    }

    /** Cambia el nombre de un motivo. Si el nombre ya existe, salta la restricción UNIQUE. */
    @Override
    public void renombrar(int id, String nombre) throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement("UPDATE motivo SET nombre = ? WHERE id = ?")) {
            ps.setString(1, nombre);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    /** Número de registros (compras, deseos y descartes) que tienen este motivo. */
    @Override
    public int contarCompras(int id) throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM compra WHERE motivo_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Borra el motivo; sus registros se quedan sin motivo («Sin indicar»). En una transacción. */
    @Override
    public void eliminar(int id) throws SQLException {
        try (Connection con = ConexionBD.getConexion()) {
            con.setAutoCommit(false);
            try (PreparedStatement quitar = con.prepareStatement("UPDATE compra SET motivo_id = NULL WHERE motivo_id = ?");
                 PreparedStatement borrar = con.prepareStatement("DELETE FROM motivo WHERE id = ?")) {
                quitar.setInt(1, id);
                quitar.executeUpdate();
                borrar.setInt(1, id);
                borrar.executeUpdate();
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    // INSERT con la conexión recibida (también la usa la actualización de la base de datos)
    static int insertar(Connection con, String nombre) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO motivo(nombre) VALUES (?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nombre);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                return claves.next() ? claves.getInt(1) : 0;
            }
        }
    }

    static int contarMotivos(Connection con) throws SQLException {
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM motivo")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
