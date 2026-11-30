package com.timpact.dao;

import com.timpact.util.Validador;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Prepara la base de datos al arrancar la app (se llama desde App.start).
 *  · Si la BD es nueva, ejecuta com/timpact/sql/01_crear_tablas.sql: tablas, índices, categorías y
 *    motivos de partida. Maven copia ese script dentro del .jar con el resto de src/main/resources, así
 *    el esquema está escrito en un solo sitio y la app y DB Browser usan exactamente el mismo.
 *  · Si la BD ya existía, no se vuelve a ejecutar: así las categorías y los motivos que la persona ha
 *    borrado no reaparecen.
 *  · En los dos casos, {@link #actualizar} comprueba el esquema y, si le falta algo, lo actualiza con
 *    una copia previa del archivo y sin tocar los datos que ya tiene.
 *
 * @author Irene Guerrero Recio
 */
public class InicializadorBD {

    private static final String SCRIPT = "/com/timpact/sql/01_crear_tablas.sql";
    /**
     * Número del esquema, guardado en la propia base de datos (PRAGMA user_version). Las bases nuevas
     * nacen con él (01_crear_tablas.sql); las que tienen un número menor se actualizan al arrancar. El
     * esquema actual: la tabla compra admite precios hasta {@link com.timpact.util.Validador#PRECIO_MAXIMO}
     * (RN-05) y toda compra tiene categoría, con la clave ajena ON DELETE RESTRICT.
     */
    public static final int VERSION = 2;
    /** La categoría donde van las compras sin categoría al actualizar el esquema. */
    static final String OTROS = "Otros";
    // Una categoría que el esquema actual no admite: al actualizar, sus compras pasan a «Otros»
    private static final String SIN_CATEGORIA = "Sin categoría";

    // Columnas opcionales de compra que se añaden si faltan: nombre y definición (la misma que en 01_crear_tablas.sql)
    private static final String[][] COLUMNAS_OPCIONALES = {
        {"motivo_id", "INTEGER REFERENCES motivo(id)"},
        {"volveria", "TEXT CHECK (volveria IN ('SI', 'NO'))"},
    };
    /** Los motivos con los que empieza la app, en orden (los mismos que en 01_crear_tablas.sql). */
    public static final String[] MOTIVOS_DE_PARTIDA = {"Lo necesito", "Me apetece", "Es un regalo",
                                                       "Por aburrimiento", "Para animarme"};
    // Motivos guardados como texto fijo en la columna compra.motivo, en el orden de MOTIVOS_DE_PARTIDA
    private static final String[] MOTIVOS_EN_TEXTO = {"NECESIDAD", "CAPRICHO", "REGALO", "ABURRIMIENTO", "ANIMO"};

    /** Crea las tablas y los datos de partida si la base de datos es nueva, y la pone al día. */
    public static void inicializar() throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             Statement st = con.createStatement()) {

            if (!existeTabla(con, "compra")) {
                // En una transacción: si algo falla a mitad, no queda una BD a medio crear
                con.setAutoCommit(false);
                try {
                    for (String sentencia : leerScript().split(";")) {
                        if (!sentencia.isBlank()) {
                            st.execute(sentencia);
                        }
                    }
                    con.commit();
                } catch (SQLException e) {
                    con.rollback();
                    throw e;
                }
                con.setAutoCommit(true);
            }
            actualizar(con);
        }
    }

    /**
     * Inserta las categorías y los motivos de partida: las sentencias INSERT del script, las mismas que
     * recibe una base de datos nueva. Usa la conexión que le pasan, así forma parte de su transacción.
     */
    static void insertarDatosDePartida(Connection con) throws SQLException {
        try (Statement st = con.createStatement()) {
            for (String sentencia : leerScript().split(";")) {
                if (sentencia.strip().toUpperCase().startsWith("INSERT")) st.execute(sentencia);
            }
        }
    }

    /**
     * Actualiza el esquema de la base de datos sin perder datos: crea la tabla de motivos si falta, añade
     * a compra las columnas que le falten (todas opcionales), pasa a la tabla los motivos guardados como
     * texto fijo y, si el número de esquema es menor que {@link #VERSION}, reconstruye la tabla compra.
     * Si ya está al día, no hace nada.
     */
    static void actualizar(Connection con) throws SQLException {
        if (!existeTabla(con, "motivo")) crearMotivos(con);
        Set<String> existentes = columnasDeCompra(con);
        for (String[] columna : COLUMNAS_OPCIONALES) {
            if (!existentes.contains(columna[0])) {
                // El nombre y la definición son constantes de esta clase, nunca texto del usuario
                try (Statement st = con.createStatement()) {
                    st.execute("ALTER TABLE compra ADD COLUMN " + columna[0] + " " + columna[1]);
                }
            }
        }
        if (existentes.contains("motivo")) pasarMotivosATabla(con, existentes.contains("motivo_otro"));
        if (version(con) < VERSION) reconstruirCompra(con, VERSION);
    }

    /** El número de esquema que tiene la base de datos (0 si no tiene ninguno). */
    static int version(Connection con) throws SQLException {
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("PRAGMA user_version")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /**
     * Pasa la tabla compra al esquema actual de 01_crear_tablas.sql (el máximo del precio de RN-05, toda
     * compra con categoría y ON DELETE RESTRICT). SQLite no deja cambiar un CHECK ni una clave ajena con
     * ALTER TABLE, así que la tabla se reconstruye:
     * <ol>
     *   <li>antes de tocar nada, una copia del archivo: timpact.db.antes-vN (N, el número de esquema al que se actualiza), en la misma carpeta. Si la
     *       copia falla, no se cambia nada y se avisa;</li>
     *   <li>con las claves ajenas desactivadas (si no, borrar la tabla de partida comprobaría sus referencias),
     *       y todo en una sola transacción: «Sin categoría» pasa a «Otros» ({@link #categoriasSinHuecos}),
     *       se crea la tabla con el esquema actual, se copian todas las filas, se borra la de partida, se renombra la nueva y se
     *       vuelven a crear los índices;</li>
     *   <li>se comprueba que hay las mismas filas y que todas las claves ajenas siguen bien
     *       (PRAGMA foreign_key_check). Si algo falla, rollback: la base de datos queda como estaba.</li>
     * </ol>
     */
    static void reconstruirCompra(Connection con, int version) throws SQLException {
        hacerCopia(con, version);
        String crear = sentenciaDelScript("CREATE TABLE IF NOT EXISTS compra ")
                .replaceFirst("CREATE TABLE IF NOT EXISTS compra ", "CREATE TABLE compra_nueva ");
        try (Statement st = con.createStatement()) {
            st.execute("PRAGMA foreign_keys = OFF");         // fuera de la transacción: dentro no hace efecto
            con.setAutoCommit(false);
            try {
                long filas = contar(st, "compra");
                categoriasSinHuecos(con);
                st.execute(crear);
                Set<String> comunes = columnasDe(con, "compra_nueva");
                comunes.retainAll(columnasDe(con, "compra"));
                String columnas = String.join(", ", comunes);   // nombres leídos del propio esquema, no del usuario
                st.execute("INSERT INTO compra_nueva (" + columnas + ") SELECT " + columnas + " FROM compra");
                st.execute("DROP TABLE compra");
                st.execute("ALTER TABLE compra_nueva RENAME TO compra");
                for (String indice : sentenciasDelScript("CREATE INDEX IF NOT EXISTS idx_compra_")) st.execute(indice);
                if (contar(st, "compra") != filas) {
                    throw new SQLException("Al actualizar la base de datos no se han copiado todas las compras.");
                }
                try (ResultSet rs = st.executeQuery("PRAGMA foreign_key_check")) {
                    if (rs.next()) throw new SQLException("Al actualizar la base de datos alguna compra se ha quedado sin su categoría o su perfil.");
                }
                st.execute("PRAGMA user_version = " + version);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
                st.execute("PRAGMA foreign_keys = ON");
            }
        }
    }

    /**
     * Toda compra con categoría, sin «Sin categoría». Con la conexión de la transacción:
     * <ol type="a">
     *   <li>si existe «Sin categoría» y no «Otros», se renombra a «Otros»;</li>
     *   <li>si existen las dos, las compras de «Sin categoría» pasan a «Otros» y se borra;</li>
     *   <li>si hay compras sin categoría (NULL) y no existe «Otros», se crea;</li>
     *   <li>y esas compras pasan a «Otros».</li>
     * </ol>
     * Los nombres se comparan sin distinguir mayúsculas, como en RN-10.
     */
    static void categoriasSinHuecos(Connection con) throws SQLException {
        Integer sin = idCategoria(con, SIN_CATEGORIA);
        Integer otros = idCategoria(con, OTROS);
        if (sin != null && otros == null) {
            actualizarCategoria(con, "UPDATE categoria SET nombre = ? WHERE id = ?", OTROS, sin);
            otros = sin;
        } else if (sin != null) {
            actualizarCategoria(con, "UPDATE compra SET id_categoria = ? WHERE id_categoria = ?", otros, sin);
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM categoria WHERE id = ?")) {
                ps.setInt(1, sin);
                ps.executeUpdate();
            }
        }
        boolean hayNulas;
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM compra WHERE id_categoria IS NULL")) {
            hayNulas = rs.next() && rs.getInt(1) > 0;
        }
        if (!hayNulas) return;
        if (otros == null) {
            try (PreparedStatement ps = con.prepareStatement("INSERT INTO categoria(nombre) VALUES (?)")) {
                ps.setString(1, OTROS);
                ps.executeUpdate();
            }
            otros = idCategoria(con, OTROS);
        }
        try (PreparedStatement ps = con.prepareStatement("UPDATE compra SET id_categoria = ? WHERE id_categoria IS NULL")) {
            ps.setInt(1, otros);
            ps.executeUpdate();
        }
    }

    private static Integer idCategoria(Connection con, String nombre) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT id FROM categoria WHERE nombre = ? COLLATE NOCASE")) {
            ps.setString(1, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    // Una sentencia con dos parámetros: el nombre o el id nuevo, y el id de la categoría
    private static void actualizarCategoria(Connection con, String sql, Object primero, int segundo) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setObject(1, primero);
            ps.setObject(2, segundo);
            ps.executeUpdate();
        }
    }

    // timpact.db.antes-vN (N, el número de esquema al que se actualiza): copia del archivo antes de actualizarlo (VACUUM INTO, como la copia de Perfil)
    private static void hacerCopia(Connection con, int version) throws SQLException {
        File copia = new File(ConexionBD.archivo().getPath() + ".antes-v" + version);
        try {
            Files.deleteIfExists(copia.toPath());     // VACUUM INTO no escribe encima de un archivo
            try (PreparedStatement ps = con.prepareStatement("VACUUM INTO ?")) {
                ps.setString(1, copia.getPath());
                ps.execute();
            }
        } catch (IOException | SQLException e) {
            throw new SQLException("Antes de actualizar tus datos, Timpact hace una copia de seguridad y esta vez no ha "
                    + "podido. No se ha cambiado nada. Comprueba que hay espacio libre y vuelve a abrir la app.", e);
        }
    }

    private static long contar(Statement st, String tabla) throws SQLException {
        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tabla)) {   // tabla: constante de esta clase
            return rs.next() ? rs.getLong(1) : 0;
        }
    }

    // Columnas de una tabla, en orden (PRAGMA table_info)
    private static Set<String> columnasDe(Connection con, String tabla) throws SQLException {
        Set<String> columnas = new LinkedHashSet<>();
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("PRAGMA table_info(" + tabla + ")")) {
            while (rs.next()) columnas.add(rs.getString("name"));
        }
        return columnas;
    }

    // La sentencia del script que empieza así (la definición de compra: así el script es la única fuente)
    private static String sentenciaDelScript(String inicio) throws SQLException {
        return sentenciasDelScript(inicio).get(0);
    }

    private static List<String> sentenciasDelScript(String inicio) throws SQLException {
        List<String> sentencias = new ArrayList<>();
        for (String sentencia : leerScript().split(";")) {       // leerScript ya quita los comentarios
            String limpia = sentencia.strip();
            if (limpia.startsWith(inicio)) sentencias.add(limpia);
        }
        if (sentencias.isEmpty()) throw new IllegalStateException("No se encuentra «" + inicio + "» en el script");
        return sentencias;
    }

    private static void crearMotivos(Connection con) throws SQLException {
        try (Statement st = con.createStatement()) {
            st.execute("CREATE TABLE motivo (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                     + "nombre TEXT NOT NULL UNIQUE COLLATE NOCASE CHECK (length(nombre) <= 24))");
        }
        for (String nombre : MOTIVOS_DE_PARTIDA) {
            MotivoDAO.insertar(con, nombre);
        }
    }

    /**
     * Si compra guarda el motivo como un texto fijo (columna motivo) y, con «Otro…», lo que escribió la
     * persona (motivo_otro), cada motivo pasa a su fila de la tabla motivo; los textos de
     * «Otro…» se convierten en motivos propios mientras quepan (10 como mucho, de 24 caracteres); los
     * que no, se quedan en «Sin indicar». Después se quitan las dos columnas. En una transacción.
     */
    private static void pasarMotivosATabla(Connection con, boolean hayOtro) throws SQLException {
        con.setAutoCommit(false);
        try (Statement st = con.createStatement()) {
            for (int i = 0; i < MOTIVOS_EN_TEXTO.length; i++) {
                ponerMotivo(con, idMotivo(con, MOTIVOS_DE_PARTIDA[i]), "motivo = ?", MOTIVOS_EN_TEXTO[i]);
            }
            if (hayOtro) {
                for (String texto : textosDeOtro(con)) {
                    Integer id = idMotivo(con, texto);
                    if (id == null && texto.length() <= Validador.MAX_MOTIVO
                            && MotivoDAO.contarMotivos(con) < Validador.MAX_MOTIVOS) {
                        id = MotivoDAO.insertar(con, texto);
                    }
                    if (id != null) ponerMotivo(con, id, "motivo = 'OTRO' AND trim(motivo_otro) = ?", texto);
                }
                st.execute("ALTER TABLE compra DROP COLUMN motivo_otro");
            }
            st.execute("ALTER TABLE compra DROP COLUMN motivo");
            con.commit();
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    }

    private static void ponerMotivo(Connection con, Integer id, String condicion, String valor) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE compra SET motivo_id = ? WHERE " + condicion)) {
            ps.setObject(1, id);
            ps.setString(2, valor);
            ps.executeUpdate();
        }
    }

    // Los textos distintos que se escribieron con «Otro…», sin espacios a los lados, por orden de uso
    private static List<String> textosDeOtro(Connection con) throws SQLException {
        List<String> textos = new ArrayList<>();
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT trim(motivo_otro) AS texto FROM compra "
                     + "WHERE motivo = 'OTRO' AND trim(motivo_otro) <> '' GROUP BY texto ORDER BY min(id)")) {
            while (rs.next()) textos.add(rs.getString(1));
        }
        return textos;
    }

    private static Integer idMotivo(Connection con, String nombre) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT id FROM motivo WHERE nombre = ? COLLATE NOCASE")) {
            ps.setString(1, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private static Set<String> columnasDeCompra(Connection con) throws SQLException {
        Set<String> columnas = new HashSet<>();
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("PRAGMA table_info(compra)")) {
            while (rs.next()) columnas.add(rs.getString("name"));
        }
        return columnas;
    }

    // Lee el script y quita los comentarios (desde «--» hasta el final de la línea).
    // Después se puede partir por «;» para ejecutar las sentencias de una en una.
    private static String leerScript() throws SQLException {
        try (InputStream in = InicializadorBD.class.getResourceAsStream(SCRIPT)) {
            if (in == null) {
                throw new SQLException("No se encuentra el script " + SCRIPT + " dentro de la aplicación");
            }
            String texto = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return texto.replaceAll("--[^\\n]*", "");
        } catch (IOException e) {
            throw new SQLException("No se ha podido leer el script de la base de datos", e);
        }
    }

    // sqlite_master es la tabla interna donde SQLite guarda qué tablas existen
    private static boolean existeTabla(Connection con, String tabla) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = ?")) {
            ps.setString(1, tabla);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
}
