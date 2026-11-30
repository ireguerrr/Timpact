package com.timpact.dao;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Abre las conexiones con la base de datos SQLite.
 *
 * @author Irene Guerrero Recio
 */
public class ConexionBD {

    // Por defecto la base de datos está en la carpeta personal: %USERPROFILE%\.timpact\timpact.db.
    // Los tests cambian esta carpeta con la propiedad «timpact.carpeta» para trabajar
    // con una base de datos temporal y no tocar nunca los datos reales del usuario.
    public static final String PROPIEDAD_CARPETA = "timpact.carpeta";

    private static String carpeta() {
        return System.getProperty(PROPIEDAD_CARPETA,
                System.getProperty("user.home") + File.separator + ".timpact");
    }

    /** El archivo de la base de datos (exista o no todavía). */
    public static File archivo() {
        return new File(carpeta(), "timpact.db");
    }

    /** Abre una conexión nueva con las claves ajenas activadas. Hay que cerrarla (try-with-resources). */
    public static Connection getConexion() throws SQLException {
        String carpeta = carpeta();
        new File(carpeta).mkdirs();
        Connection con = DriverManager.getConnection("jdbc:sqlite:" + archivo().getPath());
        try (Statement st = con.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");      // SQLite NO activa las FK por defecto
        }
        return con;
    }
}
