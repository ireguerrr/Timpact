package com.timpact.services;

import com.timpact.dao.ConexionBD;
import com.timpact.dao.DatosDAO;
import com.timpact.model.EstadoCalculadora;
import com.timpact.util.Hitos;
import com.timpact.util.Tema;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;

/**
 * «Tus datos» (Perfil): copia de seguridad y borrado de todo. Borrar deja Timpact como el primer día:
 * la base de datos sin perfil ni registros, con las categorías y motivos de partida, y sin lo que la
 * app recuerda de esos datos (hitos ya enseñados, preguntas aplazadas, la Calculadora a medias). El
 * tema, el tamaño de la letra y la ventana no son datos tuyos y se quedan como estaban.
 *
 * @author Irene Guerrero Recio
 */
public class DatosService {

    /** La palabra que hay que escribir para confirmar el borrado. */
    public static final String PALABRA_BORRAR = "BORRAR";

    private final DatosDAO dao = new DatosDAO();

    /** Dónde se guardan los datos, para «Acerca de Timpact»: la carpeta real de la base de datos. */
    public String dondeSeGuardan() {
        return "Tus datos se guardan solo en este equipo, en " + ConexionBD.archivo().getAbsoluteFile().getParent() + ".";
    }

    /** Nombre que se propone para la copia: «timpact-copia-2026-11-27.db». */
    public String nombreCopia(LocalDate hoy) {
        return "timpact-copia-" + hoy + ".db";
    }

    /** Guarda una copia completa de la base de datos en {@code destino}. */
    public void exportarCopia(File destino) throws SQLException, IOException {
        dao.exportarCopia(destino);
    }

    /** Borra todos los datos y deja la app como el primer día (ver la descripción de la clase). */
    public void borrarTodo() throws SQLException {
        dao.borrarTodo();
        Hitos.olvidar();
        Tema.preferencias().remove(ValoracionService.CLAVE_POSPUESTA);
        Tema.preferencias().remove(AvisoComprasService.CLAVE_OCULTO);
        Tema.preferencias().remove(DeseosService.CLAVE_NOTA_PAUSA_VISTA);      // la nota de la pausa vuelve a salir entera
        EstadoCalculadora.ACTUAL.vaciar();
    }
}
