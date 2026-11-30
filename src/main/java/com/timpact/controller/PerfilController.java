package com.timpact.controller;

import com.timpact.dao.PerfilDAO;
import com.timpact.model.PerfilLaboral;
import com.timpact.services.CalculadoraService;
import com.timpact.services.DatosService;
import com.timpact.util.Alertas;
import com.timpact.util.Aviso;
import com.timpact.util.Formato;
import com.timpact.util.Pantalla;
import com.timpact.util.Validador;
import com.timpact.util.Version;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

/**
 * Pantalla Perfil: datos de la jornada laboral y valor de la hora (RN-01).
 * Comprueba cada campo mientras se escribe y la jornada completa (RN-05) al guardar.
 *
 * @author Irene Guerrero Recio
 */
public class PerfilController {

    @FXML private TextField txtNombre, txtIngreso, txtHorasSemana, txtHorasDia;
    @FXML private Label lblErrorIngreso, lblErrorHorasSemana, lblErrorHorasDia;
    @FXML private Label lblSaludo;
    @FXML private Label lblValorHoraTitulo, lblValorHora, lblValorHoraNota;
    @FXML private Label lblVersion, lblCarpetaDatos;
    @FXML private Button btnComoSeCalcula, btnExportarCopia;

    private final PerfilDAO perfilDAO = new PerfilDAO();
    private final CalculadoraService calc = new CalculadoraService();
    private final DatosService datos = new DatosService();
    private PerfilLaboral perfil;   // null = aún no existe

    /** Prepara la pantalla al cargar el FXML. */
    @FXML
    public void initialize() {
        // Al empezar no se ve ningún error (el aviso de «guardado» lo oculta MainController al abrir la pantalla)
        Pantalla.mostrar(lblErrorIngreso, false);
        Pantalla.mostrar(lblErrorHorasSemana, false);
        Pantalla.mostrar(lblErrorHorasDia, false);

        // El nombre no deja escribir más de Validador.MAX_NOMBRE caracteres
        Pantalla.limitarLongitud(txtNombre, Validador.MAX_NOMBRE);
        cargarPerfil();
        actualizarNombre();
        validarAlEscribir();
        lblVersion.setText(Version.nombreConVersion());
        lblCarpetaDatos.setText(datos.dondeSeGuardan());
    }

    // Rellena el formulario con el perfil guardado (si lo hay) y su valor de la hora
    private void cargarPerfil() {
        try {
            perfil = perfilDAO.obtener();
            if (perfil != null) {
                txtNombre.setText(perfil.getNombre() == null ? "" : perfil.getNombre());
                txtIngreso.setText(Formato.numero(perfil.getIngresoMensual()));
                txtHorasSemana.setText(Formato.numero(perfil.getHorasSemanales()));
                txtHorasDia.setText(Formato.numero(perfil.getHorasDiarias()));
                mostrarValorHora();
            } else {
                lblValorHoraNota.setText("Guarda tu perfil para calcularlo.");
                btnComoSeCalcula.setDisable(true);      // sin perfil aún no hay nada que explicar
            }
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido cargar el perfil", e);
        }
    }

    // Cada campo se comprueba mientras se escribe
    private void validarAlEscribir() {
        txtNombre.textProperty().addListener((obs, antes, ahora) -> actualizarNombre());
        txtIngreso.textProperty().addListener((obs, antes, ahora) -> leerIngreso());
        txtHorasSemana.textProperty().addListener((obs, antes, ahora) -> leerHorasSemana());
        txtHorasDia.textProperty().addListener((obs, antes, ahora) -> leerHorasDia());
    }

    @FXML
    private void onGuardar() {
        // Se comprueban los tres campos para enseñar todos los errores a la vez
        Double ingreso  = leerIngreso();
        Double horasSem = leerHorasSemana();
        Double horasDia = leerHorasDia();
        if (ingreso == null || horasSem == null || horasDia == null) {
            return;   // hay algún error: ya se está mostrando debajo de su campo
        }
        // Cada campo está bien por separado; falta ver que la jornada diaria encaja con la semanal
        String errorJornada = calc.errorJornada(horasSem, horasDia);
        if (errorJornada != null) {
            Pantalla.marcarError(txtHorasDia, lblErrorHorasDia, errorJornada);
            return;
        }

        try {
            if (perfil == null) {
                perfil = new PerfilLaboral(ingreso, horasSem, horasDia);
            } else {
                perfil.setIngresoMensual(ingreso);
                perfil.setHorasSemanales(horasSem);
                perfil.setHorasDiarias(horasDia);
            }
            String nombre = txtNombre.getText().trim();
            perfil.setNombre(nombre.isEmpty() ? null : nombre);

            perfilDAO.guardar(perfil);
            perfil = perfilDAO.obtener();      // se vuelve a leer para tener el id
            mostrarValorHora();
            Aviso.exito("Perfil guardado.");
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido guardar el perfil", e);
        }
    }

    // Cada campo con su nombre y sus límites (todos en Validador)
    private Double leerIngreso() {
        return comprobar(txtIngreso, lblErrorIngreso, "Ingreso mensual neto",
                Validador.INGRESO_MIN, Validador.INGRESO_MAX);
    }

    private Double leerHorasSemana() {
        return comprobar(txtHorasSemana, lblErrorHorasSemana, "Horas por semana",
                Validador.HORAS_MIN, Validador.HORAS_SEMANA_MAX);
    }

    private Double leerHorasDia() {
        return comprobar(txtHorasDia, lblErrorHorasDia, "Horas por día",
                Validador.HORAS_MIN, Validador.HORAS_DIA_MAX);
    }

    // Valida un campo numérico. Si está mal, lo marca en rojo y enseña el motivo debajo.
    // Devuelve el número, o null si no es válido.
    private Double comprobar(TextField campo, Label error, String nombre, double min, double max) {
        try {
            double valor = Validador.decimal(campo.getText(), nombre, min, max);
            Pantalla.quitarError(campo, error);
            return valor;
        } catch (IllegalArgumentException e) {
            Pantalla.marcarError(campo, error, e.getMessage());
            return null;
        }
    }

    // El saludo y el título del valor de la hora cambian con el nombre
    private void actualizarNombre() {
        String nombre = txtNombre.getText().trim();
        if (nombre.isEmpty()) {
            lblSaludo.setText("Hola, te damos la bienvenida");
            lblValorHoraTitulo.setText("Tu hora de trabajo vale");
        } else {
            lblSaludo.setText("Hola, " + nombre);
            lblValorHoraTitulo.setText(nombre + ", tu hora de trabajo vale");
        }
    }

    private void mostrarValorHora() {
        double vh = calc.valorHora(perfil.getIngresoMensual(), perfil.getHorasSemanales());
        lblValorHora.setText(Formato.euros(vh));
        Pantalla.mostrar(lblValorHoraNota, false);       // la nota solo hace falta mientras no hay perfil
        btnComoSeCalcula.setDisable(false);
    }

    // «¿Cómo se calcula?»: un diálogo pequeño con la fórmula y el resultado con tus datos. Se cierra
    // con Enter o Esc, como todos los avisos
    @FXML
    private void onComoSeCalcula() {
        Alertas.explicar("¿Cómo se calcula el valor de tu hora?", calc.explicacionValorHora(perfil));
    }

    // Copia de seguridad: el usuario elige dónde guardarla (el selector pregunta si reemplaza un archivo)
    @FXML
    private void onExportarCopia() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Exportar copia de seguridad");
        selector.setInitialFileName(datos.nombreCopia(LocalDate.now()));
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("Copia de Timpact (*.db)", "*.db"));
        File destino = selector.showSaveDialog(btnExportarCopia.getScene().getWindow());
        if (destino == null) return;                       // ha cancelado
        try {
            datos.exportarCopia(destino);
            Aviso.exito("Copia guardada en «" + destino.getName() + "».");
        } catch (IllegalArgumentException e) {
            Alertas.error("No se ha podido guardar la copia", e.getMessage());
        } catch (SQLException | IOException e) {
            Alertas.error("No se ha podido guardar la copia",
                    "Comprueba que puedes escribir en esa carpeta y vuelve a intentarlo. Tus datos siguen como estaban.", e);
        }
    }

    // Borrar todo, en dos pasos: primero qué supone; después, escribir BORRAR. Al terminar, la app
    // queda como el primer día y se abre Perfil vacío
    @FXML
    private void onBorrarDatos() {
        boolean seguir = Alertas.confirmar("¿Borrar todos tus datos?",
                "Se borrarán tu perfil, todas tus compras, deseos y descartes, y las categorías y motivos que hayas "
                + "creado. No se puede deshacer.\n\nSi quieres conservarlos, exporta antes una copia de seguridad.",
                "Continuar", true);
        if (!seguir) return;
        boolean confirmado = Alertas.confirmarEscribiendo("Escribe " + DatosService.PALABRA_BORRAR + " para confirmar",
                "Escribe " + DatosService.PALABRA_BORRAR + " en mayúsculas:", DatosService.PALABRA_BORRAR,
                "Borrar todo");
        if (!confirmado) return;
        try {
            datos.borrarTodo();
            MainController.navegar("perfil.fxml");
            Aviso.exito("Datos borrados.", "Timpact está como el primer día.");
        } catch (SQLException e) {
            Alertas.errorBD("No se han podido borrar tus datos", e);
        }
    }
}
