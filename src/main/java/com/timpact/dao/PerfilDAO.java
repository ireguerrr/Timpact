package com.timpact.dao;

import com.timpact.model.PerfilLaboral;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Tabla de UNA sola fila: el perfil laboral del usuario
 *
 * @author Irene Guerrero Recio
 */
public class PerfilDAO {

    /** Devuelve el perfil o null si todavía no se ha configurado */
    public PerfilLaboral obtener() throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM perfil_laboral LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                PerfilLaboral perfil = new PerfilLaboral(rs.getDouble("ingreso_mensual"),
                        rs.getDouble("horas_semanales"), rs.getDouble("horas_diarias"));
                perfil.setId(rs.getInt("id"));
                perfil.setNombre(rs.getString("nombre"));
                return perfil;
            }
            return null;
        }
    }

    /** Sin id (0) -> INSERT. Con id -> UPDATE. */
    public void guardar(PerfilLaboral perfil) throws SQLException {
        String sql = (perfil.getId() == 0)
            ? "INSERT INTO perfil_laboral(nombre, ingreso_mensual, horas_semanales, horas_diarias) VALUES (?, ?, ?, ?)"
            : "UPDATE perfil_laboral SET nombre = ?, ingreso_mensual = ?, horas_semanales = ?, horas_diarias = ? WHERE id = ?";
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, perfil.getNombre());
            ps.setDouble(2, perfil.getIngresoMensual());
            ps.setDouble(3, perfil.getHorasSemanales());
            ps.setDouble(4, perfil.getHorasDiarias());
            if (perfil.getId() != 0) {
                ps.setInt(5, perfil.getId());
            }
            ps.executeUpdate();
        }
    }
}
