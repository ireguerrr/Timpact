package com.timpact.dao;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * La base de datos entera: copia de seguridad y borrado de todos los datos.
 *
 * @author Irene Guerrero Recio
 */
public class DatosDAO {

    /**
     * Guarda una copia completa de la base de datos en {@code destino} con VACUUM INTO, que la escribe
     * coherente aunque la app esté abierta. Se escribe primero en un archivo temporal al lado y luego
     * se mueve: si algo falla, el archivo que ya hubiera en el destino sigue intacto.
     *
     * @throws IllegalArgumentException si el destino es la propia base de datos de la app
     */
    public void exportarCopia(File destino) throws SQLException, IOException {
        Path copia = destino.toPath().toAbsolutePath().normalize();
        if (copia.equals(ConexionBD.archivo().toPath().toAbsolutePath().normalize())) {
            throw new IllegalArgumentException("Elige otro archivo: ese es el que usa Timpact ahora mismo.");
        }
        Path temporal = copia.resolveSibling(copia.getFileName() + ".tmp");
        Files.deleteIfExists(temporal);                    // VACUUM INTO no escribe encima de un archivo
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement("VACUUM INTO ?")) {
            ps.setString(1, temporal.toString());
            ps.execute();
        }
        Files.move(temporal, copia, StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * Deja la base de datos como el primer día: sin perfil, compras, deseos ni descartes, y con las
     * categorías y los motivos de partida. Todo en una transacción: si algo falla, no se borra nada.
     */
    public void borrarTodo() throws SQLException {
        try (Connection con = ConexionBD.getConexion()) {
            con.setAutoCommit(false);
            try (Statement st = con.createStatement()) {
                st.execute("DELETE FROM compra");           // primero lo que apunta a las demás tablas
                st.execute("DELETE FROM motivo");
                st.execute("DELETE FROM categoria");
                st.execute("DELETE FROM perfil_laboral");
                st.execute("DELETE FROM sqlite_sequence");  // los ids vuelven a empezar por 1
                InicializadorBD.insertarDatosDePartida(con);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }
}
