package com.timpact.dao;

import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.Motivo;
import com.timpact.model.PerfilLaboral;
import com.timpact.util.Validador;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Los motivos se crean, renombran y eliminan como las categorías, con un máximo de 10. Siempre en una
// carpeta temporal.
class MotivoDAOTest {

    @TempDir
    Path carpeta;
    private String carpetaAnterior;
    private final MotivoDAO dao = new MotivoDAO();

    @BeforeEach
    void baseDeDatosNueva() throws Exception {
        carpetaAnterior = System.getProperty(ConexionBD.PROPIEDAD_CARPETA);
        System.setProperty(ConexionBD.PROPIEDAD_CARPETA, carpeta.toString());
        InicializadorBD.inicializar();
    }

    @AfterEach
    void dejarLaPropiedadComoEstaba() {
        if (carpetaAnterior == null) System.clearProperty(ConexionBD.PROPIEDAD_CARPETA);
        else System.setProperty(ConexionBD.PROPIEDAD_CARPETA, carpetaAnterior);
    }

    @Test
    void sePuedeCrearYRenombrarUnMotivo() throws Exception {
        int id = dao.insertar("Navidad");
        assertEquals("Navidad", nombre(id));
        dao.renombrar(id, "Cumpleaños");
        assertEquals("Cumpleaños", nombre(id));
        assertEquals(6, dao.listar().size());
    }

    @Test
    void noSePuedenTenerMasDeDiezMotivos() throws Exception {
        for (int i = dao.listar().size(); i < Validador.MAX_MOTIVOS; i++) dao.insertar("Motivo " + i);
        assertEquals(10, dao.listar().size());
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> dao.insertar("Uno más"));
        assertEquals("Puedes tener como máximo 10 motivos. Elimina o renombra uno para hacer sitio.", e.getMessage());
    }

    @Test
    void dosMotivosNoPuedenLlamarseIgualNiConOtrasMayusculas() {
        assertThrows(SQLException.class, () -> dao.insertar("me APETECE"));
    }

    @Test
    void alEliminarUnMotivoSusComprasQuedanSinIndicar() throws Exception {
        new PerfilDAO().guardar(new PerfilLaboral(1500, 40, 8));
        int perfil = new PerfilDAO().obtener().getId();
        int id = dao.insertar("Gimnasio");
        Compra c = new Compra("Esterilla", 25, LocalDate.now(), EstadoCompra.COMPRADA, 8.66, 173, null, 1, perfil);
        c.setIdMotivo(id);
        CompraDAO compras = new CompraDAO();
        compras.insertar(c);
        assertEquals(1, dao.contarCompras(id));

        dao.eliminar(id);

        Compra leida = compras.buscar("", 0, EstadoCompra.COMPRADA).get(0);
        assertEquals("Esterilla", leida.getNombre(), "La compra no se borra");
        assertNull(leida.getIdMotivo(), "Se queda «Sin indicar»");
        assertEquals(5, dao.listar().size());
    }

    private String nombre(int id) throws Exception {
        return dao.listar().stream().filter(m -> m.getId() == id).map(Motivo::getNombre).findFirst().orElseThrow();
    }
}
