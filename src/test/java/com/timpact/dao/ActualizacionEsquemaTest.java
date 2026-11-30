package com.timpact.dao;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.Motivo;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Una base de datos sin la tabla de motivos, o con los motivos guardados como texto, se actualiza al
// arrancar sin perder nada: recibe la tabla de motivos y las columnas opcionales, y sus motivos (también los textos de «Otro…») pasan a la
// tabla. Siempre en una carpeta temporal, nunca en la base de datos real.
class ActualizacionEsquemaTest {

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
    void unaBaseDeDatosSinMotivosRecibeLaTablaYLasColumnasYConservaSusDatos() throws Exception {
        crearTablas("");
        insertar("'Lámpara', 45, '2026-09-05', '2026-09-05T10:00:00', 'COMPRADA', 8.66, 312, NULL, 5, 1", "");

        InicializadorBD.inicializar();

        assertTrue(columnasDeCompra().containsAll(Set.of("motivo_id", "volveria")));
        assertEquals(List.of("Lo necesito", "Me apetece", "Es un regalo", "Por aburrimiento", "Para animarme"),
                new MotivoDAO().listar().stream().map(Motivo::getNombre).toList());
        Compra c = unica();
        assertEquals("Lámpara", c.getNombre());
        assertEquals(312, c.getMinutosTrabajo());
        assertEquals("Hogar", c.getNombreCategoria());
        assertNull(c.getIdMotivo(), "Las compras que ya había no tienen motivo");
        assertNull(c.getVolveria(), "ni valoración");
    }

    @Test
    void losMotivosGuardadosComoTextoPasanALaTablaSinPerderNada() throws Exception {
        crearTablas(", motivo TEXT CHECK (motivo IN ('NECESIDAD', 'CAPRICHO', 'REGALO', 'ABURRIMIENTO', 'ANIMO')), "
                  + "volveria TEXT CHECK (volveria IN ('SI', 'NO'))");
        insertar("'Chaqueta', 79, '2026-10-02', '2026-10-02T10:00:00', 'COMPRADA', 8.66, 547, 'Para el frío', 3, 1, 'ANIMO', 'NO'",
                 ", motivo, volveria");

        InicializadorBD.inicializar();

        Compra c = unica();
        assertEquals("Chaqueta", c.getNombre());
        assertEquals("Para el frío", c.getNotas());
        assertEquals("Para animarme", c.getNombreMotivo());
        assertEquals(Boolean.FALSE, c.getVolveria());
        assertFalse(columnasDeCompra().contains("motivo"), "Se quita la columna de texto");
        assertTrue(indicesDeCompra().contains("idx_compra_estado"), "Los índices siguen ahí");
    }

    @Test
    void losTextosDeOtroSeConviertenEnMotivosPropiosMientrasQuepan() throws Exception {
        crearTablas(", motivo TEXT CHECK (motivo IN ('NECESIDAD', 'CAPRICHO', 'REGALO', 'ABURRIMIENTO', 'ANIMO', 'OTRO')), "
                  + "motivo_otro TEXT CHECK (length(motivo_otro) <= 40), volveria TEXT CHECK (volveria IN ('SI', 'NO'))");
        String[][] otros = {{"Gimnasio", "Gimnasio"}, {"Gimnasio2", "  gimnasio "}, {"Vacia", ""},
                            {"Larga", "un texto de más de veinticuatro letras"}, {"Navidad", "Navidad"},
                            {"Viaje", "Viaje"}, {"Boda", "Boda"}, {"Mudanza", "Mudanza"}, {"Sobra", "Cumpleaños"}};
        for (String[] o : otros) {
            insertar("'" + o[0] + "', 10, '2026-10-02', '2026-10-02T10:00:00', 'COMPRADA', 8.66, 69, NULL, 1, 1, 'OTRO', '" + o[1] + "'",
                     ", motivo, motivo_otro");
        }
        insertar("'Pan', 2, '2026-10-02', '2026-10-02T10:00:00', 'COMPRADA', 8.66, 14, NULL, 4, 1, 'NECESIDAD', NULL",
                 ", motivo, motivo_otro");

        InicializadorBD.inicializar();

        Map<String, String> motivoDe = new CompraDAO().buscar("", 0, EstadoCompra.COMPRADA).stream()
                .collect(Collectors.toMap(Compra::getNombre, c -> String.valueOf(c.getNombreMotivo())));
        assertEquals("Gimnasio", motivoDe.get("Gimnasio"));
        assertEquals("Gimnasio", motivoDe.get("Gimnasio2"), "Mismo texto sin distinguir mayúsculas ni espacios: el mismo motivo");
        assertEquals("null", motivoDe.get("Vacia"), "«Otro…» sin texto: «Sin indicar»");
        assertEquals("null", motivoDe.get("Larga"), "Más de 24 caracteres no cabe como nombre: «Sin indicar»");
        assertEquals("Mudanza", motivoDe.get("Mudanza"), "Hasta llegar a 10 motivos");
        assertEquals("null", motivoDe.get("Sobra"), "Con 10 motivos ya no cabe otro: «Sin indicar»");
        assertEquals("Lo necesito", motivoDe.get("Pan"));
        assertEquals(10, new MotivoDAO().listar().size());
        assertFalse(columnasDeCompra().contains("motivo_otro"), "Se quita la columna de «Otro…»");
    }

    @Test
    void actualizarDosVecesNoHaceNadaLaSegunda() throws Exception {
        crearTablas(", motivo TEXT, motivo_otro TEXT");
        insertar("'Lámpara', 45, '2026-09-05', '2026-09-05T10:00:00', 'COMPRADA', 8.66, 312, NULL, 5, 1, 'OTRO', 'Navidad'",
                 ", motivo, motivo_otro");
        InicializadorBD.inicializar();
        InicializadorBD.inicializar();
        assertEquals("Navidad", unica().getNombreMotivo());
        assertEquals(6, new MotivoDAO().listar().size());
    }

    @Test
    void laBaseDeDatosNoAceptaMotivosQueNoExistanNiNombresRepetidosOLargos() throws Exception {
        InicializadorBD.inicializar();
        crearTablas(null);
        insertar("'Pan', 2, '2026-10-02', '2026-10-02T10:00:00', 'COMPRADA', 8.66, 14, NULL, 4, 1", "");
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement()) {
            assertThrows(SQLException.class, () -> st.execute("UPDATE compra SET motivo_id = 99"));
            assertThrows(SQLException.class, () -> st.execute("UPDATE compra SET volveria = 'QUIZA'"));
            assertThrows(SQLException.class, () -> st.execute("INSERT INTO motivo(nombre) VALUES ('lo NECESITO')"));
            assertThrows(SQLException.class, () -> st.execute("INSERT INTO motivo(nombre) VALUES ('" + "a".repeat(25) + "')"));
        }
    }

    // Tablas sin la de motivos ni las columnas opcionales de compra; {@code columnas} son las de compra que ya tenía (null: no
    // crea nada, la base de datos ya existe) y siempre se crea un perfil y la categoría 5
    private void crearTablas(String columnas) throws SQLException {
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement()) {
            if (columnas != null) {
                st.execute("CREATE TABLE perfil_laboral (id INTEGER PRIMARY KEY AUTOINCREMENT, nombre TEXT, "
                        + "ingreso_mensual REAL NOT NULL, horas_semanales REAL NOT NULL, horas_diarias REAL NOT NULL)");
                st.execute("CREATE TABLE categoria (id INTEGER PRIMARY KEY AUTOINCREMENT, nombre TEXT NOT NULL UNIQUE)");
                st.execute("CREATE TABLE compra (id INTEGER PRIMARY KEY AUTOINCREMENT, nombre TEXT NOT NULL, "
                        + "precio REAL NOT NULL, fecha TEXT NOT NULL, creado_en TEXT NOT NULL, estado TEXT NOT NULL, "
                        + "valor_hora_aplicado REAL NOT NULL, minutos_trabajo INTEGER NOT NULL, notas TEXT, "
                        + "id_categoria INTEGER NOT NULL REFERENCES categoria(id), "
                        + "id_perfil INTEGER NOT NULL REFERENCES perfil_laboral(id)" + columnas + ")");
                st.execute("CREATE INDEX idx_compra_estado ON compra(estado)");
            }
            st.execute("INSERT INTO perfil_laboral (id, ingreso_mensual, horas_semanales, horas_diarias) VALUES (1, 1500, 40, 8)");
            st.execute("INSERT OR IGNORE INTO categoria (id, nombre) VALUES (5, 'Hogar')");
            st.execute("INSERT OR IGNORE INTO categoria (id, nombre) VALUES (1, 'Ocio')");
            st.execute("INSERT OR IGNORE INTO categoria (id, nombre) VALUES (3, 'Ropa')");
            st.execute("INSERT OR IGNORE INTO categoria (id, nombre) VALUES (4, 'Alimentación')");
        }
    }

    private void insertar(String valores, String columnasExtra) throws SQLException {
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement()) {
            st.execute("INSERT INTO compra (nombre, precio, fecha, creado_en, estado, valor_hora_aplicado, "
                    + "minutos_trabajo, notas, id_categoria, id_perfil" + columnasExtra + ") VALUES (" + valores + ")");
        }
    }

    private static Compra unica() throws SQLException {
        List<Compra> compras = new CompraDAO().buscar("", 0, EstadoCompra.COMPRADA);
        assertEquals(1, compras.size());
        return compras.get(0);
    }

    private static Set<String> columnasDeCompra() throws SQLException {
        return nombres("PRAGMA table_info(compra)", "name");
    }

    private static Set<String> indicesDeCompra() throws SQLException {
        return nombres("SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = 'compra'", "name");
    }

    private static Set<String> nombres(String sql, String columna) throws SQLException {
        Set<String> nombres = new HashSet<>();
        try (Connection con = ConexionBD.getConexion(); Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) nombres.add(rs.getString(columna));
        }
        return nombres;
    }
}
