package com.timpact.dao;

import com.timpact.model.Categoria;
import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

// Prueba de integración: comprueba que la app se conecta a SQLite
// y que los DAO guardan, leen y borran datos correctamente.
// IMPORTANTE: cada test usa una base de datos TEMPORAL y nueva (JUnit crea la carpeta
// antes del test y la borra después). Así los tests nunca tocan los datos reales de
// ~/.timpact/timpact.db y no dependen unos de otros ni del orden en que se ejecutan.
public class BaseDatosTest {

    @TempDir
    Path carpetaTemporal;
    private String carpetaAnterior;

    @BeforeEach
    void usarBaseDeDatosTemporal() throws Exception {
        carpetaAnterior = System.getProperty(ConexionBD.PROPIEDAD_CARPETA);
        System.setProperty(ConexionBD.PROPIEDAD_CARPETA, carpetaTemporal.toString());
        InicializadorBD.inicializar();
        new PerfilDAO().guardar(new PerfilLaboral(1500, 40, 8));
    }

    @AfterEach
    void dejarLaPropiedadComoEstaba() {
        if (carpetaAnterior == null) {
            System.clearProperty(ConexionBD.PROPIEDAD_CARPETA);
        } else {
            System.setProperty(ConexionBD.PROPIEDAD_CARPETA, carpetaAnterior);
        }
    }

    @Test
    void conectaALaBaseDeDatosTemporal() throws Exception {
        try (Connection con = ConexionBD.getConexion()) {
            assertFalse(con.isClosed());
            assertTrue(con.getMetaData().getURL().contains(carpetaTemporal.toString()),
                    "Los tests deben usar la base de datos temporal, no la real");
        }
    }

    @Test
    void estanLasSeisCategoriasIniciales() throws Exception {
        List<String> nombres = new CategoriaDAO().listar().stream().map(Categoria::getNombre).toList();
        assertEquals(6, nombres.size());
        assertTrue(nombres.containsAll(List.of("Ocio", "Tecnología", "Ropa", "Alimentación", "Hogar", "Otros")));
    }

    private static int idDe(List<Categoria> categorias, String nombre) {
        return categorias.stream().filter(c -> c.getNombre().equals(nombre)).findFirst().orElseThrow().getId();
    }

    @Test
    void devuelveSoloLosUltimosDescartes() throws Exception {
        int idPerfil = new PerfilDAO().obtener().getId();
        CompraDAO dao = new CompraDAO();
        for (int i = 1; i <= 3; i++) {
            dao.insertar(new Compra("DESCARTE_" + i, 10, LocalDate.now(), EstadoCompra.DESCARTADA, 8.66, 69, null, 1, idPerfil));
        }
        List<Compra> ultimos = dao.recientes(EstadoCompra.DESCARTADA, 2);
        assertEquals(2, ultimos.size());
        assertEquals("DESCARTE_3", ultimos.get(0).getNombre());          // el más reciente primero
    }

    @Test
    void unaCategoriaBorradaNoVuelveAlReiniciar() throws Exception {
        CategoriaDAO categorias = new CategoriaDAO();
        int id = categorias.listar().stream().filter(c -> c.getNombre().equals("Hogar"))
                           .findFirst().orElseThrow().getId();
        categorias.eliminar(id);

        InicializadorBD.inicializar();                  // es lo que pasa al abrir otra vez la app
        assertTrue(categorias.listar().stream().noneMatch(c -> c.getNombre().equals("Hogar")),
                "La categoría borrada no debe volver a aparecer");
    }

    @Test
    void elPerfilGuardadoSeLeeIgual() throws Exception {
        PerfilLaboral p = new PerfilDAO().obtener();
        assertNotNull(p);
        assertEquals(1500, p.getIngresoMensual(), 0.001);
    }

    @Test
    void laBaseDeDatosRechazaUnaJornadaImposible() {
        // Segunda barrera de RN-05: aunque la pantalla fallara, el CHECK de la tabla lo impide
        PerfilLaboral imposible = new PerfilLaboral(1500, 80, 1);       // 7 x 1 h no llega a 80 h
        assertThrows(java.sql.SQLException.class, () -> new PerfilDAO().guardar(imposible));
    }

    @Test
    void insertaBuscaYBorraUnaCompra() throws Exception {
        int idPerfil = new PerfilDAO().obtener().getId();
        int idCategoria = new CategoriaDAO().listar().get(0).getId();

        CompraDAO dao = new CompraDAO();
        dao.insertar(new Compra("PRUEBA_BD", 89.99, LocalDate.now(), EstadoCompra.COMPRADA,
                8.66, 623, "Compra de prueba", idCategoria, idPerfil));

        List<Compra> encontradas = dao.buscar("PRUEBA_BD", 0, EstadoCompra.COMPRADA);
        assertEquals(1, encontradas.size(), "La compra de prueba no se ha guardado");
        Compra leida = encontradas.get(0);
        assertEquals(623, leida.getMinutosTrabajo());
        assertNotNull(leida.getNombreCategoria(), "El JOIN debe traer el nombre de la categoría");

        dao.eliminar(leida.getId());
        assertTrue(dao.buscar("PRUEBA_BD", 0, EstadoCompra.COMPRADA).isEmpty());
    }

    // Toda compra tiene categoría: una categoría con compras no se borra sin elegir antes adónde pasan, y
    // eliminarYReasignar mueve sus compras, deseos y descartes y la borra en una transacción
    @Test
    void alEliminarUnaCategoriaConComprasSusRegistrosPasanALaQueSeElija() throws Exception {
        int idPerfil = new PerfilDAO().obtener().getId();
        CategoriaDAO categorias = new CategoriaDAO();
        int id = categorias.insertar("PRUEBA_CAT");
        categorias.renombrar(id, "PRUEBA_CAT_2");
        assertTrue(categorias.listar().stream().anyMatch(c -> c.getId() == id && c.getNombre().equals("PRUEBA_CAT_2")));

        CompraDAO compras = new CompraDAO();
        compras.insertar(new Compra("PRUEBA_CAT_COMPRA", 20, LocalDate.now(), EstadoCompra.COMPRADA,
                8.66, 139, null, id, idPerfil));
        compras.insertar(new Compra("PRUEBA_CAT_DESEO", 30, LocalDate.now(), EstadoCompra.DESEADA,
                8.66, 208, null, id, idPerfil));
        assertEquals(2, categorias.contarCompras(id));

        assertThrows(java.sql.SQLException.class, () -> categorias.eliminar(id), "Con compras, sin elegir adónde, no");
        assertEquals(2, categorias.contarCompras(id), "No se ha movido nada");

        int ocio = idDe(categorias.listar(), "Ocio");
        int enOcio = categorias.contarCompras(ocio);
        categorias.eliminarYReasignar(id, ocio);
        assertTrue(categorias.listar().stream().noneMatch(c -> c.getId() == id));
        assertEquals(enOcio + 2, categorias.contarCompras(ocio));
        assertEquals("Ocio", compras.buscar("PRUEBA_CAT_COMPRA", 0, EstadoCompra.COMPRADA).get(0).getNombreCategoria());
    }

    // Si algo falla a mitad (aquí, una categoría de destino que no existe), no se mueve ni se borra nada
    @Test
    void siReasignarFallaNoCambiaNada() throws Exception {
        int idPerfil = new PerfilDAO().obtener().getId();
        CategoriaDAO categorias = new CategoriaDAO();
        int ropa = idDe(categorias.listar(), "Ropa");
        new CompraDAO().insertar(new Compra("A", 10, LocalDate.now(), EstadoCompra.COMPRADA, 8.66, 69, null, ropa, idPerfil));
        assertThrows(java.sql.SQLException.class, () -> categorias.eliminarYReasignar(ropa, 999));
        assertTrue(categorias.listar().stream().anyMatch(c -> c.getId() == ropa), "Ropa sigue ahí");
        assertEquals(1, categorias.contarCompras(ropa), "Y su compra, también");
        assertThrows(java.sql.SQLException.class, () -> categorias.eliminarYReasignar(ropa, ropa), "A la misma, no");
    }

    // Siempre queda al menos una categoría
    @Test
    void noSePuedeBorrarLaUltimaCategoria() throws Exception {
        CategoriaDAO categorias = new CategoriaDAO();
        List<Categoria> todas = categorias.listar();
        for (int i = 1; i < todas.size(); i++) categorias.eliminar(todas.get(i).getId());
        assertEquals(1, categorias.listar().size());
        java.sql.SQLException e = assertThrows(java.sql.SQLException.class, () -> categorias.eliminar(todas.get(0).getId()));
        assertEquals(CategoriaDAO.MINIMO_UNA, e.getMessage());
        assertEquals(1, categorias.listar().size());
    }

    // Por orden alfabético del español (la «Á» con la «A») y «Otros» la última, aunque se cree después
    @Test
    void lasCategoriasVanPorOrdenAlfabeticoYOtrosLaUltima() throws Exception {
        CategoriaDAO categorias = new CategoriaDAO();
        categorias.insertar("Ámbar");
        categorias.insertar("Viajes");
        List<String> nombres = categorias.listar().stream().map(Categoria::getNombre).toList();
        assertEquals(List.of("Alimentación", "Ámbar", "Hogar", "Ocio", "Ropa", "Tecnología", "Viajes", "Otros"), nombres);
    }

    @Test
    void laBusquedaTrataElPorcentajeComoTextoNormal() throws Exception {
        int idPerfil = new PerfilDAO().obtener().getId();
        CompraDAO dao = new CompraDAO();
        dao.insertar(new Compra("Rebaja 50% zapatillas", 30, LocalDate.now(), EstadoCompra.COMPRADA, 8.66, 208, null, 1, idPerfil));
        dao.insertar(new Compra("Camiseta 50 euros", 50, LocalDate.now(), EstadoCompra.COMPRADA, 8.66, 346, null, 1, idPerfil));

        // Sin escapar, «50%» sería «50 seguido de cualquier cosa» y saldrían las dos
        List<Compra> encontradas = dao.buscar("50%", 0, EstadoCompra.COMPRADA);
        assertEquals(1, encontradas.size());
        assertEquals("Rebaja 50% zapatillas", encontradas.get(0).getNombre());
    }

        @Test
    void laBusquedaNoDistingueTildesNiMayusculas() throws Exception {
        int idPerfil = new PerfilDAO().obtener().getId();
        CompraDAO dao = new CompraDAO();
        dao.insertar(new Compra("Lámpara de pie", 40, LocalDate.now(), EstadoCompra.COMPRADA, 8.66, 277, null, 1, idPerfil));
        dao.insertar(new Compra("Año nuevo", 20, LocalDate.now(), EstadoCompra.COMPRADA, 8.66, 139, null, 1, idPerfil));

        for (String buscado : List.of("lampara", "LAMPARA", "Lámp", "LÁMPARA")) {
            List<Compra> encontradas = dao.buscar(buscado, 0, EstadoCompra.COMPRADA);
            assertEquals(1, encontradas.size(), buscado);
            assertEquals("Lámpara de pie", encontradas.get(0).getNombre());
        }
        assertEquals(1, dao.buscar("AÑO", 0, EstadoCompra.COMPRADA).size(), "La ñ, con mayúscula o minúscula");
        assertTrue(dao.buscar("ano", 0, EstadoCompra.COMPRADA).isEmpty(), "La ñ no es una n");
    }
    
    @Test
    void sumaLosMinutosEntreDosFechas() throws Exception {
        int idPerfil = new PerfilDAO().obtener().getId();
        int idCategoria = new CategoriaDAO().listar().get(0).getId();
        CompraDAO dao = new CompraDAO();
        LocalDate dia = LocalDate.of(2020, 3, 15);
        dao.insertar(new Compra("PRUEBA_FECHA", 10, dia, EstadoCompra.COMPRADA, 8.66, 69, null, idCategoria, idPerfil));

        assertEquals(69, dao.minutosEntre(dia, dia));                                    // el mismo día cuenta
        assertEquals(0, dao.minutosEntre(dia.plusDays(1), dia.plusDays(10)));            // fuera del rango
    }

    @Test
    void elResumenDeComprasSaleDeLaBaseDeDatosSinErroresDeDecimales() throws Exception {
        int idPerfil = new PerfilDAO().obtener().getId();
        int idCategoria = new CategoriaDAO().listar().get(0).getId();
        CompraDAO dao = new CompraDAO();
        LocalDate hoy = LocalDate.now();
        dao.insertar(new Compra("Café", 0.10, hoy, EstadoCompra.COMPRADA, 8.66, 1, null, idCategoria, idPerfil));
        dao.insertar(new Compra("Chicle", 0.20, hoy, EstadoCompra.COMPRADA, 8.66, 1, null, idCategoria, idPerfil));
        dao.insertar(new Compra("Antes", 5, hoy.minusMonths(2), EstadoCompra.COMPRADA, 8.66, 35, null, idCategoria, idPerfil));
        dao.insertar(new Compra("Deseo", 99, hoy, EstadoCompra.DESEADA, 8.66, 686, null, idCategoria, idPerfil));

        assertEquals(5.30, dao.eurosPorEstado(EstadoCompra.COMPRADA), 0.0001);      // los deseos no cuentan
        assertEquals(0.30, dao.gastoDelMes(java.time.YearMonth.now()), 0.0001);      // 0,1 + 0,2, no 0,30000000000000004
        assertEquals(2, dao.minutosDelMes(java.time.YearMonth.now()));
        assertEquals(3, dao.contarPorEstado(EstadoCompra.COMPRADA));
    }

    @Test
    void losDeseosSalenDelMasAntiguoAlMasReciente() throws Exception {
        int idPerfil = new PerfilDAO().obtener().getId();
        CompraDAO dao = new CompraDAO();
        LocalDateTime ahora = LocalDateTime.now().withNano(0);
        deseo(dao, idPerfil, "Reciente", ahora.minusHours(1));
        deseo(dao, idPerfil, "Antiguo", ahora.minusHours(100));
        deseo(dao, idPerfil, "Medio A", ahora.minusHours(5));
        deseo(dao, idPerfil, "Medio B", ahora.minusHours(5));          // misma hora que «Medio A»
        dao.insertar(new Compra("Comprada", 10, LocalDate.now(), EstadoCompra.COMPRADA, 8.66, 69, null, 1, idPerfil));

        List<String> nombres = dao.listarDeseos().stream().map(Compra::getNombre).toList();
        assertEquals(List.of("Antiguo", "Medio B", "Medio A", "Reciente"), nombres);

        // Mismo resultado que la forma anterior: buscar todos los deseos y ordenarlos en Java
        List<Compra> antes = new ArrayList<>(dao.buscar("", 0, EstadoCompra.DESEADA));
        antes.sort(Comparator.comparing(Compra::getCreadoEn));
        assertEquals(antes.stream().map(Compra::getNombre).toList(), nombres);
    }

    @Test
    void elMotivoYLaValoracionSeGuardanYSeLeenTambienSinValor() throws Exception {
        CompraDAO dao = new CompraDAO();
        int perfil = new PerfilDAO().obtener().getId();
        Compra con = new Compra("Juego", 30, LocalDate.now(), EstadoCompra.COMPRADA, 8.66, 208, null, 1, perfil);
        con.setIdMotivo(ABURRIMIENTO);
        con.setVolveria(false);
        dao.insertar(con);
        dao.insertar(new Compra("Pan", 2, LocalDate.now(), EstadoCompra.COMPRADA, 8.66, 14, null, 4, perfil));

        List<Compra> compras = dao.buscar("", 0, EstadoCompra.COMPRADA);
        Compra juego = compras.stream().filter(c -> c.getNombre().equals("Juego")).findFirst().orElseThrow();
        Compra pan = compras.stream().filter(c -> c.getNombre().equals("Pan")).findFirst().orElseThrow();
        assertEquals(ABURRIMIENTO, juego.getIdMotivo());
        assertEquals("Por aburrimiento", juego.getNombreMotivo(), "El nombre viene de la tabla motivo");
        assertEquals(Boolean.FALSE, juego.getVolveria());
        assertNull(pan.getIdMotivo(), "Sin motivo: NULL");
        assertNull(pan.getNombreMotivo());
        assertNull(pan.getVolveria(), "Sin valorar: NULL");

        pan.setIdMotivo(NECESIDAD);
        pan.setVolveria(true);
        dao.actualizar(pan);
        Compra leido = dao.buscar("Pan", 0, EstadoCompra.COMPRADA).get(0);
        assertEquals(NECESIDAD, leido.getIdMotivo());
        assertEquals(Boolean.TRUE, leido.getVolveria());
    }

    @Test
    void lasHorasPorMotivoYLasValoracionesSalenAgrupadas() throws Exception {
        CompraDAO dao = new CompraDAO();
        int perfil = new PerfilDAO().obtener().getId();
        Object[][] datos = {{"A", 120L, ANIMO, false}, {"B", 60L, ANIMO, true},
                            {"C", 30L, REGALO, true}, {"D", 10L, null, false}};
        for (Object[] d : datos) {
            Compra c = new Compra((String) d[0], 10, LocalDate.now(), EstadoCompra.COMPRADA, 8.66, (long) d[1], null, 1, perfil);
            c.setIdMotivo((Integer) d[2]);
            c.setVolveria((Boolean) d[3]);
            dao.insertar(c);
        }
        assertEquals(java.util.Map.of("Para animarme", 180L, "Es un regalo", 30L), dao.minutosPorMotivo());
        assertEquals(3, dao.comprasConMotivo());
        var valoraciones = dao.valoracionesPorMotivo();
        assertEquals(new com.timpact.model.Valoraciones(1, 1, 120, 60), valoraciones.get("Para animarme"),
                "Con los minutos de las que no (120) y de las que sí (60)");
        assertEquals(new com.timpact.model.Valoraciones(0, 1, 10, 0), valoraciones.get(null), "Las compras sin motivo, aparte");
    }

    @Test
    void alComprarUnDeseoSeConservaSuMotivo() throws Exception {
        CompraDAO dao = new CompraDAO();
        Compra d = new Compra("Bici", 300, LocalDate.now(), EstadoCompra.DESEADA, 8.66, 2078, null, 1,
                new PerfilDAO().obtener().getId());
        d.setIdMotivo(CAPRICHO);
        dao.insertar(d);
        int id = dao.listarDeseos().get(0).getId();
        dao.cambiarEstado(id, EstadoCompra.COMPRADA);
        assertEquals(CAPRICHO, dao.buscar("Bici", 0, EstadoCompra.COMPRADA).get(0).getIdMotivo());
    }

    @Test
    void lasHorasRecuperadasDelMesSonLasDeLosDescartesDecididosEseMes() throws Exception {
        CompraDAO dao = new CompraDAO();
        int perfil = new PerfilDAO().obtener().getId();
        java.time.YearMonth esteMes = java.time.YearMonth.now();
        dao.insertar(new Compra("Reloj", 100, esteMes.atDay(1), EstadoCompra.DESCARTADA, 8.66, 693, null, 1, perfil));
        dao.insertar(new Compra("Viejo", 50, esteMes.minusMonths(1).atDay(3), EstadoCompra.DESCARTADA, 8.66, 346, null, 1, perfil));
        dao.insertar(new Compra("Comprado", 20, esteMes.atDay(1), EstadoCompra.COMPRADA, 8.66, 139, null, 1, perfil));
        // un deseo de hace dos meses que se descarta hoy cuenta este mes: la fecha pasa a ser la de la decisión
        dao.insertar(new Compra("Bici", 300, esteMes.minusMonths(2).atDay(5), EstadoCompra.DESEADA, 8.66, 2078, null, 1, perfil));
        dao.cambiarEstado(dao.listarDeseos().get(0).getId(), EstadoCompra.DESCARTADA);

        assertEquals(693 + 2078, dao.minutosDescartadosDelMes(esteMes));
        assertEquals(2, dao.descartadosDelMes(esteMes));
    }

    @Test
    void lasHorasDeCadaCategoriaPorMesNoIncluyenLosDeseos() throws Exception {
        CompraDAO dao = new CompraDAO();
        CategoriaDAO categorias = new CategoriaDAO();
        int perfil = new PerfilDAO().obtener().getId();
        int ropa = idDe(categorias, "Ropa"), ocio = idDe(categorias, "Ocio");
        int otros = idDe(categorias, "Otros");
        java.time.YearMonth octubre = java.time.YearMonth.of(2026, 10);
        dao.insertar(new Compra("Abrigo", 90, octubre.atDay(2), EstadoCompra.COMPRADA, 8.66, 600, null, ropa, perfil));
        dao.insertar(new Compra("Jersey", 30, octubre.atDay(9), EstadoCompra.COMPRADA, 8.66, 120, null, ropa, perfil));
        dao.insertar(new Compra("Cine", 9, octubre.atDay(5), EstadoCompra.COMPRADA, 8.66, 60, null, ocio, perfil));
        dao.insertar(new Compra("Suelta", 9, octubre.atDay(6), EstadoCompra.COMPRADA, 8.66, 60, null, otros, perfil));
        dao.insertar(new Compra("Deseo", 99, octubre.atDay(7), EstadoCompra.DESEADA, 8.66, 900, null, ocio, perfil));
        dao.insertar(new Compra("Antes", 9, octubre.minusMonths(3).atDay(1), EstadoCompra.COMPRADA, 8.66, 60, null, ocio, perfil));

        var porMes = dao.horasPorMesYCategoria(octubre.minusMonths(2));
        assertEquals(java.util.Set.of("2026-10"), porMes.keySet(), "Solo desde el mes pedido");
        assertEquals(java.util.Map.of("Ropa", 12.0, "Ocio", 1.0, "Otros", 1.0), porMes.get("2026-10"),
                "Todas las categorías, también «Otros», y sin los deseos");
    }

    private static int idDe(CategoriaDAO categorias, String nombre) throws Exception {
        return categorias.listar().stream().filter(c -> c.getNombre().equals(nombre)).findFirst().orElseThrow().getId();
    }

    // Ids de los motivos de partida (01_crear_tablas.sql)
    private static final int NECESIDAD = 1, CAPRICHO = 2, REGALO = 3, ABURRIMIENTO = 4, ANIMO = 5;

    private static void deseo(CompraDAO dao, int idPerfil, String nombre, LocalDateTime creadoEn) throws Exception {
        Compra c = new Compra(nombre, 10, LocalDate.now(), EstadoCompra.DESEADA, 8.66, 69, null, 1, idPerfil);
        c.setCreadoEn(creadoEn);
        dao.insertar(c);
    }
}
