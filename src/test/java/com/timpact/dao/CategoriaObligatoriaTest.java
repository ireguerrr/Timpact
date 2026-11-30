package com.timpact.dao;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Toda compra tiene categoría: al actualizar el esquema, «Sin categoría» desaparece sin perder ni
// cambiar ninguna otra fila. Tres casos (a: solo «Sin categoría», b: «Sin categoría» y
// «Otros», c: compras con la categoría vacía) y una base nueva. Siempre en una carpeta temporal.
class CategoriaObligatoriaTest {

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
    void unaBaseNuevaNaceConOtrosYSinSinCategoria() throws Exception {
        InicializadorBD.inicializar();
        assertEquals(List.of("Alimentación", "Hogar", "Ocio", "Ropa", "Tecnología", "Otros"), nombresDeCategorias());
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement()) {
            st.execute("INSERT INTO perfil_laboral (ingreso_mensual, horas_semanales, horas_diarias) VALUES (1500, 40, 8)");
        }
        insertarCompra("Cine", 1);                     // para probar que una compra no se queda sin categoría
        comprobarEsquemaActual();
        assertFalse(copia().exists(), "Una base de datos nueva no necesita copia");
    }

    // a) Solo «Sin categoría»: pasa a llamarse «Otros», con sus mismas compras
    @Test
    void casoASinCategoriaSeRenombraAOtros() throws Exception {
        crearBaseSinCategoriaObligatoria(false, false);
        int sin = insertarCategoria("Sin categoría");
        insertarCompra("Cuaderno", sin);
        insertarCompra("Lápices", sin);
        insertarCompra("Cine", 1);
        List<String> antes = filasSinCategoria();

        InicializadorBD.inicializar();

        assertEquals(antes, filasSinCategoria(), "Ninguna otra columna ha cambiado");
        assertEquals(Map.of("Otros", 2, "Ocio", 1), comprasPorCategoria());
        assertFalse(nombresDeCategorias().contains("Sin categoría"));
        comprobarEsquemaActual();
    }

    // b) «Sin categoría» y «Otros»: las compras pasan a «Otros» y «Sin categoría» se borra
    @Test
    void casoBLasComprasPasanAOtrosYSinCategoriaSeBorra() throws Exception {
        crearBaseSinCategoriaObligatoria(false, true);
        int sin = insertarCategoria("sin categoría");                // sin distinguir mayúsculas
        int otros = idCategoria("Otros");
        insertarCompra("Cuaderno", sin);
        insertarCompra("Funda", otros);
        insertarCompra("Cine", 1);
        List<String> antes = filasSinCategoria();

        InicializadorBD.inicializar();

        assertEquals(antes, filasSinCategoria());
        assertEquals(Map.of("Otros", 2, "Ocio", 1), comprasPorCategoria());
        assertEquals(otros, idCategoria("Otros"), "Se queda la «Otros» que ya había");
        assertFalse(nombresDeCategorias().stream().anyMatch(n -> n.equalsIgnoreCase("Sin categoría")));
        comprobarEsquemaActual();
    }

    // c) Sin «Sin categoría», pero con compras con la categoría vacía: se crea «Otros»
    @Test
    void casoCLasComprasSinCategoriaVanAOtrosQueSeCrea() throws Exception {
        crearBaseSinCategoriaObligatoria(true, false);
        insertarCompra("Sin nada", null);
        insertarCompra("Tampoco", null);
        insertarCompra("Cine", 1);
        List<String> antes = filasSinCategoria();

        InicializadorBD.inicializar();

        assertEquals(antes, filasSinCategoria());
        assertEquals(Map.of("Otros", 2, "Ocio", 1), comprasPorCategoria());
        comprobarEsquemaActual();
        assertTrue(copia().exists(), "Antes de cambiar nada, una copia del archivo");
    }

    // Después, la base de datos no deja una compra sin categoría ni borrar una categoría con compras
    private void comprobarEsquemaActual() throws Exception {
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement()) {
            assertEquals(InicializadorBD.VERSION, InicializadorBD.version(con));
            try (ResultSet rs = st.executeQuery("PRAGMA foreign_key_check")) {
                assertFalse(rs.next(), "Las claves ajenas siguen bien");
            }
            try (ResultSet rs = st.executeQuery("SELECT sql FROM sqlite_master WHERE name = 'compra'")) {
                String sql = rs.next() ? rs.getString(1) : "";
                assertTrue(sql.contains("id_categoria        INTEGER NOT NULL REFERENCES categoria(id) ON DELETE RESTRICT"), sql);
                assertTrue(sql.contains("CHECK (precio BETWEEN 0.01 AND 100000000)"), "Los demás CHECK siguen");
            }
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND tbl_name = 'compra'")) {
                assertTrue(rs.next() && rs.getInt(1) >= 3, "Los índices, otra vez creados");
            }
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM compra WHERE id_categoria IS NULL")) {
                assertTrue(rs.next() && rs.getInt(1) == 0);
            }
            assertThrows(SQLException.class, () -> st.execute("UPDATE compra SET id_categoria = NULL"), "NOT NULL");
            int conCompras;
            try (ResultSet rs = st.executeQuery("SELECT id_categoria FROM compra LIMIT 1")) {
                conCompras = rs.next() ? rs.getInt(1) : 1;
            }
            assertThrows(SQLException.class, () -> st.execute("DELETE FROM categoria WHERE id = " + conCompras), "ON DELETE RESTRICT");
        }
    }

    // Una base de datos con un número de esquema menor: el script actual, pero sin «Otros» (salvo que se pida), sin ON
    // DELETE RESTRICT y, si se pide, con la categoría de la compra opcional
    private void crearBaseSinCategoriaObligatoria(boolean categoriaOpcional, boolean conOtros) throws Exception {
        String script = Files.readString(Path.of("src/main/resources/com/timpact/sql/01_crear_tablas.sql"), StandardCharsets.UTF_8)
                .replace("PRAGMA user_version = " + InicializadorBD.VERSION, "PRAGMA user_version = 1")
                .replace(" ON DELETE RESTRICT,", ",")
                .replaceAll("--[^\\n]*", "");
        if (!conOtros) script = script.replaceAll("\\(5, 'Hogar'\\),\\s*\\(6, 'Otros'\\);", "(5, 'Hogar');");
        if (categoriaOpcional) script = script.replace("id_categoria        INTEGER NOT NULL", "id_categoria        INTEGER");
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement()) {
            for (String sentencia : script.split(";")) {
                if (!sentencia.isBlank()) st.execute(sentencia);
            }
            st.execute("INSERT INTO perfil_laboral (ingreso_mensual, horas_semanales, horas_diarias) VALUES (1500, 40, 8)");
        }
    }

    private int insertarCategoria(String nombre) throws Exception {
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement()) {
            st.execute("INSERT INTO categoria (nombre) VALUES ('" + nombre + "')");
        }
        return idCategoria(nombre);
    }

    private void insertarCompra(String nombre, Integer idCategoria) throws Exception {
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement()) {
            st.execute("INSERT INTO compra (nombre, precio, fecha, creado_en, estado, valor_hora_aplicado, minutos_trabajo, "
                     + "notas, id_categoria, id_perfil, motivo_id, volveria) VALUES ('" + nombre + "', 12.5, '2026-11-02', "
                     + "'2026-11-02T10:00:00', 'COMPRADA', 8.66, 87, 'nota', " + idCategoria + ", 1, 2, 'SI')");
        }
    }

    private Integer idCategoria(String nombre) throws Exception {
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT id FROM categoria WHERE nombre = '" + nombre + "' COLLATE NOCASE")) {
            return rs.next() ? rs.getInt(1) : null;
        }
    }

    private List<String> nombresDeCategorias() throws Exception {
        return new CategoriaDAO().listar().stream().map(c -> c.getNombre()).toList();
    }

    private Map<String, Integer> comprasPorCategoria() throws Exception {
        Map<String, Integer> cuenta = new LinkedHashMap<>();
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT k.nombre, COUNT(*) FROM compra c JOIN categoria k ON k.id = c.id_categoria GROUP BY k.nombre")) {
            while (rs.next()) cuenta.put(rs.getString(1), rs.getInt(2));
        }
        return cuenta;
    }

    // Todas las columnas de cada compra menos la categoría, que es lo único que puede cambiar
    private List<String> filasSinCategoria() throws Exception {
        List<String> filas = new ArrayList<>();
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, nombre, precio, fecha, creado_en, estado, valor_hora_aplicado, "
                     + "minutos_trabajo, notas, id_perfil, motivo_id, volveria FROM compra ORDER BY id")) {
            int columnas = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                StringBuilder fila = new StringBuilder();
                for (int i = 1; i <= columnas; i++) fila.append(rs.getString(i)).append('|');
                filas.add(fila.toString());
            }
        }
        return filas;
    }

    private File copia() {
        return new File(ConexionBD.archivo().getPath() + ".antes-v" + InicializadorBD.VERSION);
    }
}
