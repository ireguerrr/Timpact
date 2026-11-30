package com.timpact.dao;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.util.Validador;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// RN-05 en la base de datos: una base de datos con un máximo de precio menor (1.000.000 €) se reconstruye
// al arrancar sin perder ni cambiar ninguna fila, con una copia previa del archivo, las claves ajenas bien y
// el máximo de 100.000.000 €. Siempre en una carpeta temporal, nunca en la base de datos real.
class PrecioMaximoTest {

    @TempDir
    Path carpeta;
    private String carpetaAnterior;

    @BeforeEach
    void usarCarpetaTemporal() {
        carpetaAnterior = System.getProperty(ConexionBD.PROPIEDAD_CARPETA);
        System.setProperty(ConexionBD.PROPIEDAD_CARPETA, carpeta.toString());
    }

    @AfterEach
    void dejarLaPropiedadComoEstaba() {
        if (carpetaAnterior == null) System.clearProperty(ConexionBD.PROPIEDAD_CARPETA);
        else System.setProperty(ConexionBD.PROPIEDAD_CARPETA, carpetaAnterior);
    }

    @Test
    void elScriptDiceElMismoMaximoQueValidador() throws Exception {
        String script = Files.readString(Path.of("src/main/resources/com/timpact/sql/01_crear_tablas.sql"), StandardCharsets.UTF_8);
        String maximo = new java.math.BigDecimal(Validador.PRECIO_MAXIMO).toPlainString();
        assertTrue(script.contains("CHECK (precio BETWEEN 0.01 AND " + maximo + ")"), "El CHECK del precio usa " + maximo);
        assertFalse(script.matches("(?s).*precio BETWEEN 0\\.01 AND 1000000\\).*"), "Ningún CHECK con el máximo de 1.000.000 €");
    }

    @Test
    void unaBaseDeDatosNuevaNaceConElEsquemaActual() throws Exception {
        InicializadorBD.inicializar();
        try (Connection con = ConexionBD.getConexion()) {
            assertEquals(InicializadorBD.VERSION, InicializadorBD.version(con));
        }
        assertFalse(copia().exists(), "Una base de datos nueva no necesita copia");
    }

    @Test
    void unaBaseConUnMaximoMenorSeReconstruyeSinPerderNiCambiarNada() throws Exception {
        crearBaseConMaximoMenor();
        List<String> antes = filas();

        InicializadorBD.inicializar();

        assertEquals(antes, filas(), "Las mismas filas, con los mismos valores");
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement()) {
            assertEquals(InicializadorBD.VERSION, InicializadorBD.version(con));
            try (ResultSet rs = st.executeQuery("PRAGMA foreign_key_check")) {
                assertFalse(rs.next(), "Las claves ajenas siguen bien");
            }
            try (ResultSet rs = st.executeQuery("SELECT sql FROM sqlite_master WHERE name = 'compra'")) {
                assertTrue(rs.next() && rs.getString(1).contains("100000000"), "El CHECK del máximo actual");
            }
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND tbl_name = 'compra'")) {
                assertTrue(rs.next() && rs.getInt(1) >= 3, "Los índices, otra vez creados");
            }
            // una compra con una categoría que no existe sigue sin poder guardarse
            assertThrows(SQLException.class, () -> st.execute("UPDATE compra SET id_categoria = 999 WHERE nombre = 'Lámpara'"));
        }
        assertTrue(copia().exists(), "Antes de cambiar nada, una copia: timpact.db.antes-v" + InicializadorBD.VERSION);
        assertEquals(2, new CompraDAO().buscar("", 0, EstadoCompra.COMPRADA).size());
    }

    @Test
    void despuesSeGuardanPreciosDeMasDeUnMillonYNoDeMasDeCienMillones() throws Exception {
        crearBaseConMaximoMenor();
        InicializadorBD.inicializar();
        CompraDAO dao = new CompraDAO();
        dao.insertar(compra("Piso", 1_000_000.01));
        dao.insertar(compra("Edificio", Validador.PRECIO_MAXIMO));
        assertEquals(1_000_000.01, dao.buscar("Piso", 0, EstadoCompra.COMPRADA).get(0).getPrecio(), 0.0001);
        assertEquals(100_000_000, dao.buscar("Edificio", 0, EstadoCompra.COMPRADA).get(0).getPrecio(), 0.0001);
        // la base de datos rechaza 100.000.000,01 € aunque no pase por la pantalla
        assertThrows(SQLException.class, () -> dao.insertar(compra("Demasiado", 100_000_000.01)));
        // y la pantalla, también
        assertThrows(IllegalArgumentException.class, () -> Validador.precio("100000000,01"));
    }

    @Test
    void actualizarDosVecesNoVuelveAReconstruirNada() throws Exception {
        crearBaseConMaximoMenor();
        InicializadorBD.inicializar();
        long modificada = copia().lastModified();
        InicializadorBD.inicializar();
        assertEquals(modificada, copia().lastModified(), "La segunda vez ya está al día: ni copia ni cambios");
    }

    @Test
    void siLaCopiaNoSePuedeHacerNoSeCambiaNada() throws Exception {
        crearBaseConMaximoMenor();
        Files.createDirectories(copia().toPath());               // una carpeta con su nombre: la copia no se puede escribir
        Files.writeString(copia().toPath().resolve("ocupado.txt"), "x");
        SQLException e = assertThrows(SQLException.class, InicializadorBD::inicializar);
        assertTrue(e.getMessage().contains("copia de seguridad") && e.getMessage().contains("No se ha cambiado nada"), e.getMessage());
        try (Connection con = ConexionBD.getConexion()) {
            assertEquals(0, InicializadorBD.version(con), "El número de esquema no cambia");
        }
    }

    private Compra compra(String nombre, double precio) throws SQLException {
        return new Compra(nombre, precio, LocalDate.of(2026, 11, 1), EstadoCompra.COMPRADA, 8.66,
                Math.round(precio / 8.66 * 60), null, 1, new PerfilDAO().obtener().getId());
    }

    private File copia() {
        return new File(ConexionBD.archivo().getPath() + ".antes-v" + InicializadorBD.VERSION);
    }

    // Una base de datos con el script actual, pero con un máximo de 1.000.000 € y sin número de esquema
    private void crearBaseConMaximoMenor() throws Exception {
        String script = Files.readString(Path.of("src/main/resources/com/timpact/sql/01_crear_tablas.sql"), StandardCharsets.UTF_8)
                .replace("BETWEEN 0.01 AND 100000000", "BETWEEN 0.01 AND 1000000")
                .replace("PRAGMA user_version = " + InicializadorBD.VERSION, "PRAGMA user_version = 0")
                .replaceAll("--[^\\n]*", "");                    // sin comentarios, como InicializadorBD
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement()) {
            for (String sentencia : script.split(";")) {
                if (!sentencia.isBlank()) st.execute(sentencia);
            }
            st.execute("INSERT INTO perfil_laboral (nombre, ingreso_mensual, horas_semanales, horas_diarias) VALUES ('Alex', 1500, 40, 8)");
            st.execute("INSERT INTO compra (nombre, precio, fecha, creado_en, estado, valor_hora_aplicado, minutos_trabajo, "
                    + "notas, id_categoria, id_perfil, motivo_id, volveria) VALUES ('Lámpara', 45.5, '2026-09-05', "
                    + "'2026-09-05T10:00:00', 'COMPRADA', 8.66, 315, 'Para el salón', 5, 1, 2, 'SI')");
            st.execute("INSERT INTO compra (nombre, precio, fecha, creado_en, estado, valor_hora_aplicado, minutos_trabajo, "
                    + "notas, id_categoria, id_perfil, motivo_id, volveria) VALUES ('Coche', 999999.99, '2026-10-01', "
                    + "'2026-10-01T09:30:00', 'COMPRADA', 8.66, 6928406, NULL, 3, 1, NULL, NULL)");
            st.execute("INSERT INTO compra (nombre, precio, fecha, creado_en, estado, valor_hora_aplicado, minutos_trabajo, "
                    + "notas, id_categoria, id_perfil, motivo_id, volveria) VALUES ('Reloj', 120, '2026-11-02', "
                    + "'2026-11-02T18:00:00', 'DESEADA', 8.66, 831, NULL, 4, 1, 1, NULL)");
        }
    }

    // Todas las filas de compra, columna a columna, para comparar antes y después
    private static List<String> filas() throws SQLException {
        List<String> filas = new ArrayList<>();
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, nombre, precio, fecha, creado_en, estado, valor_hora_aplicado, "
                     + "minutos_trabajo, notas, id_categoria, id_perfil, motivo_id, volveria FROM compra ORDER BY id")) {
            while (rs.next()) {
                StringBuilder fila = new StringBuilder();
                for (int i = 1; i <= 13; i++) fila.append(rs.getString(i)).append('|');
                filas.add(fila.toString());
            }
        }
        return filas;
    }
}
