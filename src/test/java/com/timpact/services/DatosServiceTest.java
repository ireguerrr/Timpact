package com.timpact.services;

import com.timpact.dao.CategoriaDAO;
import com.timpact.dao.CompraDAO;
import com.timpact.dao.ConexionBD;
import com.timpact.dao.InicializadorBD;
import com.timpact.dao.MotivoDAO;
import com.timpact.dao.PerfilDAO;
import com.timpact.model.Categoria;
import com.timpact.model.Compra;
import com.timpact.model.EstadoCalculadora;
import com.timpact.model.EstadoCompra;
import com.timpact.model.Motivo;
import com.timpact.model.PerfilLaboral;
import com.timpact.util.Tema;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.prefs.Preferences;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

// «Tus datos»: la copia de seguridad y borrar todo. Siempre en una carpeta temporal y con un nodo de
// preferencias de prueba, nunca con los datos reales.
class DatosServiceTest {

    private static final String NODO = "/com/timpact/pruebas-datos";

    @TempDir
    Path carpeta;
    private String carpetaAnterior;
    private final DatosService servicio = new DatosService();
    private final CompraDAO compraDAO = new CompraDAO();

    @BeforeEach
    void baseDeDatosConDatos() throws Exception {
        carpetaAnterior = System.getProperty(ConexionBD.PROPIEDAD_CARPETA);
        System.setProperty(ConexionBD.PROPIEDAD_CARPETA, carpeta.resolve("bd").toString());
        System.setProperty(Tema.PROPIEDAD_PREFERENCIAS, NODO);
        InicializadorBD.inicializar();
        new PerfilDAO().guardar(new PerfilLaboral(1500, 40, 8));
        int perfil = new PerfilDAO().obtener().getId();
        int yoga = new MotivoDAO().insertar("Yoga");
        new CategoriaDAO().insertar("Deporte");
        Compra c = new Compra("Esterilla", 25, LocalDate.now(), EstadoCompra.COMPRADA, 8.66, 173, null, 1, perfil);
        c.setIdMotivo(yoga);
        compraDAO.insertar(c);
        compraDAO.insertar(new Compra("Reloj", 199, LocalDate.now(), EstadoCompra.DESCARTADA, 8.66, 1379, null, 2, perfil));
    }

    @AfterEach
    void dejarloComoEstaba() throws Exception {
        Preferences.userRoot().node(NODO).removeNode();
        System.clearProperty(Tema.PROPIEDAD_PREFERENCIAS);
        if (carpetaAnterior == null) System.clearProperty(ConexionBD.PROPIEDAD_CARPETA);
        else System.setProperty(ConexionBD.PROPIEDAD_CARPETA, carpetaAnterior);
    }

    @Test
    void laCopiaTieneTodosLosDatosYSePuedeAbrir() throws Exception {
        File copia = carpeta.resolve(servicio.nombreCopia(LocalDate.of(2026, 11, 27))).toFile();
        assertEquals("timpact-copia-2026-11-27.db", copia.getName());

        servicio.exportarCopia(copia);

        assertEquals(2, contar(copia, "SELECT COUNT(*) FROM compra"));
        assertEquals(1, contar(copia, "SELECT COUNT(*) FROM motivo WHERE nombre = 'Yoga'"));
        assertEquals(1, contar(copia, "SELECT COUNT(*) FROM perfil_laboral"));
        assertFalse(new File(copia.getPath() + ".tmp").exists(), "No queda el archivo temporal");
    }

    @Test
    void laCopiaReemplazaUnArchivoAnteriorPeroNuncaLaPropiaBaseDeDatos() throws Exception {
        File copia = carpeta.resolve("copia.db").toFile();
        Files.writeString(copia.toPath(), "un archivo viejo");
        servicio.exportarCopia(copia);
        assertEquals(2, contar(copia, "SELECT COUNT(*) FROM compra"));

        assertThrows(IllegalArgumentException.class, () -> servicio.exportarCopia(ConexionBD.archivo()));
    }

    @Test
    void borrarTodoDejaLaAppComoElPrimerDia() throws Exception {
        Tema.preferencias().put("hitosMostrados", "JORNADA");
        Tema.preferencias().put(ValoracionService.CLAVE_POSPUESTA, "2026-11-27");
        Tema.preferencias().put(AvisoComprasService.CLAVE_OCULTO, "2026-11-27");
        Tema.preferencias().put(DeseosService.CLAVE_NOTA_PAUSA_VISTA, "2026-11-27");
        Tema.preferencias().put("modoTema", "OSCURO");
        EstadoCalculadora.ACTUAL.setProducto("Auriculares");

        servicio.borrarTodo();

        assertNull(new PerfilDAO().obtener(), "Sin perfil");
        assertEquals(0, compraDAO.contarPorEstado(EstadoCompra.COMPRADA));
        assertEquals(0, compraDAO.contarPorEstado(EstadoCompra.DESCARTADA));
        assertEquals(List.of("Ocio", "Tecnología", "Ropa", "Alimentación", "Hogar", "Otros"),
                new CategoriaDAO().listar().stream().sorted(Comparator.comparingInt(Categoria::getId))
                        .map(Categoria::getNombre).toList(), "Las categorías de partida, y «Deporte» ya no está");
        assertEquals(List.of(InicializadorBD.MOTIVOS_DE_PARTIDA),
                new MotivoDAO().listar().stream().map(Motivo::getNombre).toList());
        assertNull(Tema.preferencias().get("hitosMostrados", null), "Los hitos vuelven a salir");
        assertNull(Tema.preferencias().get(ValoracionService.CLAVE_POSPUESTA, null));
        assertNull(Tema.preferencias().get(AvisoComprasService.CLAVE_OCULTO, null));
        assertNull(Tema.preferencias().get(DeseosService.CLAVE_NOTA_PAUSA_VISTA, null), "La nota de la pausa vuelve a salir entera");
        assertEquals("OSCURO", Tema.preferencias().get("modoTema", null), "El tema no es un dato tuyo: se queda");
        assertEquals("", EstadoCalculadora.ACTUAL.getProducto());

        // y se puede volver a usar con normalidad: los ids empiezan otra vez por 1
        new PerfilDAO().guardar(new PerfilLaboral(1200, 40, 8));
        assertEquals(1, new PerfilDAO().obtener().getId());
    }

    private static long contar(File base, String sql) throws Exception {
        try (Connection con = DriverManager.getConnection("jdbc:sqlite:" + base.getPath());
             Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.getLong(1);
        }
    }
}
