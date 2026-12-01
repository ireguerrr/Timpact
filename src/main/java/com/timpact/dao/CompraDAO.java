package com.timpact.dao;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.Valoraciones;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.timpact.util.Formato;

/**
 * Acceso a la tabla compra (compras, deseos y descartes) y consultas de las estadísticas.
 * Todas las consultas reciben sus datos con «?» (PreparedStatement), nunca pegados en el SQL.
 *
 * @author Irene Guerrero Recio
 */
public class CompraDAO {

    // creado_en siempre con el mismo formato: "2026-11-03T18:30:12" (sin milisegundos).
    // LocalDateTime.toString() a veces añade decimales y, si los segundos son 0, los quita.
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    // Compras hechas entre dos días (incluidos). Las fechas se guardan como "aaaa-mm-dd",
    // así que se pueden comparar como texto con BETWEEN (y se aprovecha idx_compra_fecha).
    private static final String COMPRADAS_ENTRE = " FROM compra WHERE estado = 'COMPRADA' AND fecha BETWEEN ? AND ?";
    // Cada registro con el nombre de su categoría y de su motivo (lo enseñan las tablas)
    private static final String SELECT_CON_CATEGORIA = "SELECT c.*, cat.nombre AS nombre_categoria, m.nombre AS nombre_motivo "
                                                     + "FROM compra c JOIN categoria cat ON cat.id = c.id_categoria "
                                                     + "LEFT JOIN motivo m ON m.id = c.motivo_id ";

    /** Guarda una compra, un deseo o un descarte nuevo. */
    public void insertar(Compra compra) throws SQLException {
        String sql = "INSERT INTO compra(nombre, precio, fecha, creado_en, estado, valor_hora_aplicado, "
                   + "minutos_trabajo, notas, id_categoria, id_perfil, motivo_id, volveria) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        // creadoEn lo pone el constructor de Compra (LocalDateTime.now())
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, compra.getNombre());
            ps.setDouble(2, compra.getPrecio());
            ps.setString(3, compra.getFecha().toString());        // "2026-11-03"
            ps.setString(4, compra.getCreadoEn().format(FECHA_HORA));   // "2026-11-03T18:30:12"
            ps.setString(5, compra.getEstado().name());           // "COMPRADA"
            ps.setDouble(6, compra.getValorHoraAplicado());
            ps.setLong(7, compra.getMinutosTrabajo());
            ps.setString(8, compra.getNotas());
            ps.setInt(9, compra.getIdCategoria());
            ps.setInt(10, compra.getIdPerfil());
            ps.setObject(11, compra.getIdMotivo());
            ps.setString(12, siNo(compra.getVolveria()));
            ps.executeUpdate();
        }
    }

       /**
     * Búsqueda por nombre + filtro por categoría (idCategoria = 0 -> todas), los más recientes primero.
     * El nombre se compara sin mayúsculas ni tildes (Formato.paraBuscar): «lampara» encuentra «Lámpara».
     */
    public List<Compra> buscar(String texto, int idCategoria, EstadoCompra estado) throws SQLException {
        String sql = SELECT_CON_CATEGORIA
                   + "WHERE c.estado = ? AND (? = 0 OR c.id_categoria = ?) "
                   + "ORDER BY c.fecha DESC, c.id DESC";
        List<Compra> compras;
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, estado.name());
            ps.setInt(2, idCategoria);
            ps.setInt(3, idCategoria);
            compras = leerLista(ps);
        }
        // LIKE de SQLite solo ignora mayúsculas en letras sin tilde, así que el nombre se compara aquí
        String buscado = Formato.paraBuscar(texto);
        if (!buscado.isEmpty()) {
            compras.removeIf(c -> !Formato.paraBuscar(c.getNombre()).contains(buscado));
        }
        return compras;
    }

    /** Todos los deseos, del más antiguo al más reciente: los primeros son los que antes están listos. */
    public List<Compra> listarDeseos() throws SQLException {
        String sql = SELECT_CON_CATEGORIA + "WHERE c.estado = 'DESEADA' ORDER BY c.creado_en, c.fecha DESC, c.id DESC";
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            return leerLista(ps);
        }
    }

    /** Los últimos registros de un estado (los más recientes primero), como mucho «limite» */
    public List<Compra> recientes(EstadoCompra estado, int limite) throws SQLException {
        String sql = SELECT_CON_CATEGORIA + "WHERE c.estado = ? ORDER BY c.fecha DESC, c.id DESC LIMIT ?";
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, estado.name());
            ps.setInt(2, limite);
            return leerLista(ps);
        }
    }

    /** Guarda los cambios de una compra editada (no cambia su estado ni su valor de la hora). */
    public void actualizar(Compra compra) throws SQLException {
        String sql = "UPDATE compra SET nombre = ?, precio = ?, fecha = ?, minutos_trabajo = ?, "
                   + "notas = ?, id_categoria = ?, motivo_id = ?, volveria = ? WHERE id = ?";
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, compra.getNombre());
            ps.setDouble(2, compra.getPrecio());
            ps.setString(3, compra.getFecha().toString());
            ps.setLong(4, compra.getMinutosTrabajo());
            ps.setString(5, compra.getNotas());
            ps.setInt(6, compra.getIdCategoria());
            ps.setObject(7, compra.getIdMotivo());
            ps.setString(8, siNo(compra.getVolveria()));
            ps.setInt(9, compra.getId());
            ps.executeUpdate();
        }
    }

    /**
     * Deseo -> COMPRADA o DESCARTADA. En los dos casos la fecha pasa a ser HOY (el día de la decisión):
     * así una compra o un descarte cuentan en las estadísticas del mes en que se decidió.
     */
    public void cambiarEstado(int id, EstadoCompra nuevo) throws SQLException {
        String sql = "UPDATE compra SET estado = ?, fecha = ? WHERE id = ?";
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nuevo.name());
            ps.setString(2, LocalDate.now().toString());
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    /**
     * La compra sin valorar más antigua con fecha entre {@code desde} y {@code hasta} (ambas incluidas),
     * o null si no hay ninguna. Es la que se pregunta en «¿Volverías a comprarlo?».
     */
    public Compra pendienteDeValorar(LocalDate desde, LocalDate hasta) throws SQLException {
        String sql = SELECT_CON_CATEGORIA + "WHERE c.estado = 'COMPRADA' AND c.volveria IS NULL "
                   + "AND c.fecha BETWEEN ? AND ? ORDER BY c.fecha, c.id LIMIT 1";
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, desde.toString());
            ps.setString(2, hasta.toString());
            List<Compra> una = leerLista(ps);
            return una.isEmpty() ? null : una.get(0);
        }
    }

    /** Guarda la respuesta a «¿Volverías a comprarlo?» (true, false o null para quitarla). */
    public void valorar(int id, Boolean volveria) throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement("UPDATE compra SET volveria = ? WHERE id = ?")) {
            ps.setString(1, siNo(volveria));
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    /** Minutos de trabajo de las compras de cada motivo, por su nombre (solo las que tienen motivo), de más a menos. */
    public Map<String, Long> minutosPorMotivo() throws SQLException {
        Map<String, Long> datos = new LinkedHashMap<>();
        String sql = "SELECT m.nombre AS clave, SUM(c.minutos_trabajo) AS valor FROM compra c "
                   + "JOIN motivo m ON m.id = c.motivo_id WHERE c.estado = 'COMPRADA' GROUP BY m.id ORDER BY valor DESC";
        mapa(sql).forEach((motivo, minutos) -> datos.put(motivo, minutos.longValue()));
        return datos;
    }

    /** Cuántas compras tienen motivo. */
    public int comprasConMotivo() throws SQLException {
        return (int) unNumero("SELECT COUNT(*) FROM compra WHERE estado = 'COMPRADA' AND motivo_id IS NOT NULL");
    }

    /**
     * Respuestas a «¿Volverías a comprarlo?» agrupadas por motivo (las compras sin motivo, con la
     * clave null). Solo cuentan las compras valoradas.
     */
    public Map<String, Valoraciones> valoracionesPorMotivo() throws SQLException {
        String sql = "SELECT m.nombre AS motivo, SUM(c.volveria = 'SI') AS si, SUM(c.volveria = 'NO') AS no, "
                   + "SUM(CASE WHEN c.volveria = 'NO' THEN c.minutos_trabajo ELSE 0 END) AS minutos_no, "
                   + "SUM(CASE WHEN c.volveria = 'SI' THEN c.minutos_trabajo ELSE 0 END) AS minutos_si "
                   + "FROM compra c LEFT JOIN motivo m ON m.id = c.motivo_id "
                   + "WHERE c.estado = 'COMPRADA' AND c.volveria IS NOT NULL GROUP BY c.motivo_id";
        Map<String, Valoraciones> datos = new LinkedHashMap<>();
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                datos.put(rs.getString("motivo"),
                          new Valoraciones(rs.getInt("si"), rs.getInt("no"), rs.getLong("minutos_no"), rs.getLong("minutos_si")));
            }
        }
        return datos;
    }

    /** Borra un registro por su id. */
    public void eliminar(int id) throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement("DELETE FROM compra WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /** Suma de minutos de trabajo de un estado (gastados o recuperados). */
    public long minutosPorEstado(EstadoCompra estado) throws SQLException {
        return (long) unNumero("SELECT COALESCE(SUM(minutos_trabajo), 0) FROM compra WHERE estado = ?",
                estado.name());
    }

    /** Euros de un estado (gastados o recuperados), redondeados a céntimos. */
    public double eurosPorEstado(EstadoCompra estado) throws SQLException {
        return unNumero("SELECT ROUND(COALESCE(SUM(precio), 0), 2) FROM compra WHERE estado = ?", estado.name());
    }

    /** Número de registros de un estado. */
    public int contarPorEstado(EstadoCompra estado) throws SQLException {
        return (int) unNumero("SELECT COUNT(*) FROM compra WHERE estado = ?", estado.name());
    }

    /**
     * Compras hechas sin valorar («¿Volverías a comprarlo?» sin respuesta) con fecha hasta {@code hasta},
     * incluida (para el aviso de Compras: solo las que ya tienen unos días).
     */
    public int comprasSinValorar(LocalDate hasta) throws SQLException {
        return (int) unNumero("SELECT COUNT(*) FROM compra WHERE estado = 'COMPRADA' AND volveria IS NULL AND fecha <= ?",
                              hasta.toString());
    }

    /** Minutos de las compras hechas entre dos días, los dos incluidos. */
    public long minutosEntre(LocalDate desde, LocalDate hasta) throws SQLException {
        return (long) unNumero("SELECT COALESCE(SUM(minutos_trabajo), 0)" + COMPRADAS_ENTRE,
                desde.toString(), hasta.toString());
    }

    /** Minutos de las compras de un mes. */
    public long minutosDelMes(YearMonth mes) throws SQLException {
        return minutosEntre(mes.atDay(1), mes.atEndOfMonth());
    }

    /**
     * Minutos de los deseos descartados en un mes. Al descartar, {@link #cambiarEstado} pone en la fecha
     * el día de la decisión, así que la fecha de un descarte es cuándo se decidió.
     */
    public long minutosDescartadosDelMes(YearMonth mes) throws SQLException {
        return (long) unNumero("SELECT COALESCE(SUM(minutos_trabajo), 0) FROM compra WHERE estado = 'DESCARTADA' "
                             + "AND fecha BETWEEN ? AND ?", mes.atDay(1).toString(), mes.atEndOfMonth().toString());
    }

    /** Minutos de los deseos descartados entre dos días, los dos incluidos (por la fecha de la decisión). */
    public long minutosDescartadosEntre(LocalDate desde, LocalDate hasta) throws SQLException {
        return (long) unNumero("SELECT COALESCE(SUM(minutos_trabajo), 0) FROM compra WHERE estado = 'DESCARTADA' "
                             + "AND fecha BETWEEN ? AND ?", desde.toString(), hasta.toString());
    }

    /** Deseos descartados en un mes (por la fecha de la decisión, como {@link #minutosDescartadosDelMes}). */
    public int descartadosDelMes(YearMonth mes) throws SQLException {
        return (int) unNumero("SELECT COUNT(*) FROM compra WHERE estado = 'DESCARTADA' AND fecha BETWEEN ? AND ?",
                              mes.atDay(1).toString(), mes.atEndOfMonth().toString());
    }

    /** Número de compras de un mes. */
    public int comprasDelMes(YearMonth mes) throws SQLException {
        return (int) unNumero("SELECT COUNT(*)" + COMPRADAS_ENTRE, mes.atDay(1).toString(), mes.atEndOfMonth().toString());
    }

    /** Euros gastados en un mes. */
    public double gastoDelMes(YearMonth mes) throws SQLException {
        // ROUND: sumar double arrastra errores (0,1 + 0,2 = 0,30000000000000004)
        return unNumero("SELECT ROUND(COALESCE(SUM(precio), 0), 2)" + COMPRADAS_ENTRE, mes.atDay(1).toString(), mes.atEndOfMonth().toString());
    }

    /** Horas de compras por categoría, de más a menos (gráfico circular). */
    public Map<String, Double> horasPorCategoria() throws SQLException {
        return mapa("SELECT cat.nombre AS clave, SUM(c.minutos_trabajo) / 60.0 AS valor FROM compra c "
                  + "JOIN categoria cat ON cat.id = c.id_categoria WHERE c.estado = 'COMPRADA' "
                  + "GROUP BY cat.nombre ORDER BY valor DESC");
    }

    /** Horas de compras por mes "aaaa-mm", en orden (gráfico de columnas por mes). */
    public Map<String, Double> horasPorMes() throws SQLException {
        return mapa("SELECT substr(fecha, 1, 7) AS clave, SUM(minutos_trabajo) / 60.0 AS valor "
                  + "FROM compra WHERE estado = 'COMPRADA' GROUP BY clave ORDER BY clave");
    }

    /**
     * Horas de compras de cada categoría en cada mes desde {@code desde} (incluido): «2026-10» ->
     * {«Ropa» -> 12,5, «Ocio» -> 3}. Sirve para la categoría con más horas de cada mes de la gráfica de
     * Estadísticas.
     */
    public Map<String, Map<String, Double>> horasPorMesYCategoria(YearMonth desde) throws SQLException {
        String sql = "SELECT substr(c.fecha, 1, 7) AS mes, cat.nombre AS categoria, SUM(c.minutos_trabajo) / 60.0 AS horas "
                   + "FROM compra c JOIN categoria cat ON cat.id = c.id_categoria "
                   + "WHERE c.estado = 'COMPRADA' AND c.fecha >= ? "
                   + "GROUP BY mes, cat.nombre ORDER BY mes";
        Map<String, Map<String, Double>> datos = new LinkedHashMap<>();
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, desde.atDay(1).toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    datos.computeIfAbsent(rs.getString("mes"), m -> new LinkedHashMap<>())
                         .put(rs.getString("categoria"), rs.getDouble("horas"));
                }
            }
        }
        return datos;
    }

    // «¿Volverías a comprarlo?» en la base de datos: 'SI', 'NO' o NULL (sin valorar)
    static String siNo(Boolean volveria) {
        return volveria == null ? null : volveria ? "SI" : "NO";
    }

    static Boolean siNo(String valor) {
        if (valor == null) return null;
        return switch (valor) {
            case "SI" -> true;
            case "NO" -> false;
            default -> throw new IllegalArgumentException("Valoración desconocida: " + valor);
        };
    }

    // En LIKE, «%» y «_» son comodines. Si el usuario busca «50%», hay que escaparlos con «\»
    // para que se busquen tal cual (por eso la consulta lleva ESCAPE '\').
    // En Java, "\\" es UNA barra invertida: "\\%" es el texto \%.
    static String textoParaLike(String texto) {
        if (texto == null) return "";
        return texto.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    // Ejecuta una consulta que devuelve un solo número. Los parámetros sustituyen a los «?» en orden.
    private double unNumero(String sql, String... parametros) throws SQLException {
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setString(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        }
    }

    private Map<String, Double> mapa(String sql) throws SQLException {
        Map<String, Double> datos = new LinkedHashMap<>();
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                datos.put(rs.getString("clave"), rs.getDouble("valor"));
            }
        }
        return datos;
    }

    private List<Compra> leerLista(PreparedStatement ps) throws SQLException {
        List<Compra> lista = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Compra compra = new Compra();
                compra.setId(rs.getInt("id"));
                compra.setNombre(rs.getString("nombre"));
                compra.setPrecio(rs.getDouble("precio"));
                compra.setFecha(LocalDate.parse(rs.getString("fecha")));
                compra.setCreadoEn(LocalDateTime.parse(rs.getString("creado_en")));
                compra.setEstado(EstadoCompra.valueOf(rs.getString("estado")));
                compra.setValorHoraAplicado(rs.getDouble("valor_hora_aplicado"));
                compra.setMinutosTrabajo(rs.getLong("minutos_trabajo"));
                compra.setNotas(rs.getString("notas"));
                compra.setIdCategoria(rs.getInt("id_categoria"));
                compra.setNombreCategoria(rs.getString("nombre_categoria"));
                compra.setIdPerfil(rs.getInt("id_perfil"));
                compra.setIdMotivo(rs.getObject("motivo_id") == null ? null : rs.getInt("motivo_id"));
                compra.setNombreMotivo(rs.getString("nombre_motivo"));
                compra.setVolveria(siNo(rs.getString("volveria")));
                lista.add(compra);
            }
        }
        return lista;
    }
}
