package com.timpact.controller;

import com.timpact.dao.CompraDAO;
import com.timpact.dao.ConexionBD;
import com.timpact.dao.PerfilDAO;
import com.timpact.model.Compra;
import com.timpact.model.ModoTema;
import com.timpact.services.DeseosService;
import com.timpact.util.Alertas;
import com.timpact.util.Aviso;
import com.timpact.util.BandejaAvisos;
import com.timpact.util.EscalaTexto;
import com.timpact.util.NotificacionWindows;
import com.timpact.util.Pantalla;
import com.timpact.util.Tema;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.Preferences;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;

/**
 * Ventana principal: menú lateral, cambio de tema, carga de cada pantalla en la zona central
 * y aviso de los deseos que ya han terminado su pausa de reflexión.
 *
 * @author Irene Guerrero Recio
 */
public class MainController {

    private static final String ICONO_LUNA = "M6.5 1.62a3.45 3.45 0 0 0 4.88 4.88 4.88 4.88 0 1 1-4.88-4.88z";
    // Automático: círculo partido por la mitad (mitad claro, mitad oscuro)
    private static final String ICONO_AUTO = "M1.08 6.5a5.42 5.42 0 1 0 10.84 0a5.42 5.42 0 1 0-10.84 0M6.5 1.08v10.84";
    private static final String ICONO_SOL  = "M4.33 6.5a2.17 2.17 0 0 0 4.33 0a2.17 2.17 0 0 0-4.33 0M6.5 1.08v1.08M6.5 10.83v1.08"
            + "M2.67 2.67l.76.76M9.57 9.57l.76.76M1.08 6.5h1.08M10.83 6.5h1.08M3.43 9.57l-.76.76M10.33 2.67l-.76.76";
    private static final double ALTO_MENU_COMPACTO = 600;     // por debajo, el menú lateral junta sus bloques
    private static final double ANCHO_ESTRECHO = 900;         // contenido más estrecho: modo .estrecho (horas de 28 px)
    // Atajos de teclado de la ventana (se muestran en los tooltips de los botones)
    private static final KeyCombination CTRL_N = new KeyCodeCombination(KeyCode.N, KeyCombination.SHORTCUT_DOWN);
    private static final KeyCombination CTRL_F = new KeyCodeCombination(KeyCode.F, KeyCombination.SHORTCUT_DOWN);

    // Solo hay una ventana principal: así otras pantallas pueden pedir navegar con MainController.navegar()
    private static MainController instancia;

    @FXML private StackPane contenido;
    @FXML private Button btnCalculadora, btnCompras, btnDeseos, btnEstadisticas, btnPerfil;
    @FXML private Button btnCerrarAviso;
    @FXML private Label lblDeseosListos;
    @FXML private MenuButton btnTema;
    @FXML private RadioMenuItem itemTemaAutomatico, itemTemaClaro, itemTemaOscuro;
    @FXML private SVGPath iconoTema;
    @FXML private ScrollPane desplazamiento, desplazamientoLateral;
    @FXML private VBox lateral, envoltorio;
    @FXML private HBox avisoDeseos;
    @FXML private Label lblAvisoDeseosTitulo, lblAvisoDeseos;

    private final CompraDAO compraDAO = new CompraDAO();
    private final Random azar = new Random();
    private final DeseosService deseosService = new DeseosService();
    private final BandejaAvisos bandeja = new BandejaAvisos();   // la única bandeja; va a cada pantalla
    private Map<String, Button> botones;       // botón del menú de cada pantalla
    private int listosAvisados;                // deseos listos que había la última vez que se miró
    private String pantallaActual;
    private Object controladorActual;          // el de la pantalla abierta (para atajos y cambios sin guardar)

    /** Prepara la ventana al cargar el FXML y abre la primera pantalla. */
    @FXML
    public void initialize() {
        instancia = this;
        botones = Map.of(
            "calculadora.fxml",  btnCalculadora,
            "compras.fxml",      btnCompras,
            "deseos.fxml",       btnDeseos,
            "estadisticas.fxml", btnEstadisticas,
            "perfil.fxml",       btnPerfil);

        prepararBotonTema();
        adaptarAlAlto();

        btnCerrarAviso.setAccessibleText("Cerrar aviso");
        Aviso.registrar(bandeja);
        // El aviso de deseos listos es de la ventana: va en la bandeja de cada pantalla, oculto si no hay
        Pantalla.mostrar(avisoDeseos, false);
        bandeja.ponerFijo(avisoDeseos);
        // Cada minuto: deseos que han terminado su pausa y, en modo Automático, el tema de Windows
        Pantalla.cadaMinuto(contenido, () -> {
            comprobarDeseosListos();
            Tema.seguirWindows(contenido.getScene());
        });

        abrirPrimeraPantalla();
        NotificacionWindows.iniciar(this::abrirDeseosDesdeNotificacion);
        comprobarDeseosListos();
    }

    /** Abre otra pantalla desde cualquier controlador, por ejemplo navegar("perfil.fxml"). */
    public static void navegar(String fxml) {
        instancia.cargarVista(fxml);
    }

    /**
     * Ctrl+N: lo nuevo de la pantalla abierta. En Deseos, un deseo nuevo, que se añade desde la Calculadora
     * (con el foco en el producto); en el resto, una compra nueva en Compras.
     */
    public static void nuevo() {
        if (instancia.controladorActual instanceof DeseosController) {
            instancia.cargarVista("calculadora.fxml");
            if (instancia.controladorActual instanceof CalculadoraController calculadora) calculadora.enfocarProducto();
        } else {
            nuevaCompra();
        }
    }

    /** Abre Compras con el formulario de compra nueva (Ctrl+N). */
    public static void nuevaCompra() {
        ComprasController compras = instancia.abrirCompras();
        if (compras != null) compras.nuevaCompra();
    }

    /** Abre Compras con el foco en el buscador (Ctrl+F). */
    public static void buscarCompras() {
        ComprasController compras = instancia.abrirCompras();
        if (compras != null) compras.enfocarBuscador();
    }

    /** Abre Compras filtrada por una categoría (al pulsarla en el gráfico de Estadísticas). */
    public static void abrirComprasDeCategoria(int idCategoria) {
        ComprasController compras = instancia.abrirCompras();
        if (compras != null) compras.filtrarPorCategoria(idCategoria);
    }

    // Compras abierta (si no lo estaba, la abre): su controlador, o null si no se ha podido salir de la actual
    private ComprasController abrirCompras() {
        if (!(controladorActual instanceof ComprasController)) {
            cargarVista("compras.fxml");
        }
        return controladorActual instanceof ComprasController compras ? compras : null;
    }

    /** Vuelve a contar los deseos listos (lo llaman las pantallas que cambian deseos). */
    public static void actualizarDeseosListos() {
        if (instancia != null) instancia.comprobarDeseosListos();
    }

    private void adaptarAlAlto() {
        // Letra según el tamaño de la ventana: en cuanto la vista está en una escena (App o pruebas)
        contenido.sceneProperty().addListener((obs, antes, escena) -> {
            if (escena != null && antes == null) {
                EscalaTexto.seguirVentana(escena);
                Pantalla.ignorarRuedaHorizontal(escena);
                escena.getAccelerators().put(CTRL_N, MainController::nuevo);
                escena.getAccelerators().put(CTRL_F, MainController::buscarCompras);
            }
        });
        // Contenido estrecho (portátil con el escalado de Windows al 150 %): clase .estrecho en el CSS
        contenido.widthProperty().addListener((obs, antes, ahora) -> {
            boolean estrecho = ahora.doubleValue() > 0 && ahora.doubleValue() < ANCHO_ESTRECHO * EscalaTexto.factor();
            Pantalla.ponerClase(contenido, "estrecho", estrecho);
        });
        // La zona central mide como mínimo el alto visible: lo que sobra lo aprovechan las tablas
        desplazamiento.viewportBoundsProperty().addListener((obs, antes, ahora) ->
                envoltorio.setMinHeight(ahora.getHeight()));
        // Ventana baja (escalado de Windows al 125 % o más): el menú junta sus bloques para caber sin barra
        desplazamientoLateral.viewportBoundsProperty().addListener((obs, antes, ahora) ->
                Pantalla.ponerClase(lateral, "lateral-compacto", ahora.getHeight() < ALTO_MENU_COMPACTO * EscalaTexto.factor()));
    }

    // RN-04: sin perfil, lo primero es configurarlo
    private void abrirPrimeraPantalla() {
        try {
            cargarVista(new PerfilDAO().obtener() == null ? "perfil.fxml" : "calculadora.fxml");
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido leer el perfil", e);
        }
    }

    // Actualiza el menú y, si hay algún deseo listo NUEVO desde la última vez, enseña el aviso
    private void comprobarDeseosListos() {
        int listos;
        try {
            List<Compra> deseos = compraDAO.listarDeseos();
            LocalDateTime ahora = LocalDateTime.now();
            listos = deseosService.contarListos(deseos, ahora);
            notificarNuevosListos(deseos, ahora);
        } catch (SQLException e) {
            // Es una comprobación en segundo plano cada minuto: si falla, se registra sin molestar con ventanas
            Logger.getLogger("Timpact").log(Level.WARNING, "No se han podido contar los deseos listos", e);
            return;
        }
        // El distintivo «3 listos» junto a Deseos; la ayuda va en el botón (el distintivo no recoge el
        // ratón, para que el clic llegue siempre al botón)
        String distintivo = deseosService.textoDistintivo(listos);
        String ayuda = deseosService.ayudaDistintivo(listos);
        lblDeseosListos.setText(distintivo);
        lblDeseosListos.setVisible(distintivo != null);
        lblDeseosListos.setAccessibleText(ayuda);
        btnDeseos.setAccessibleText(ayuda == null ? "Deseos" : "Deseos, " + ayuda);
        btnDeseos.setTooltip(ayuda == null ? null : new Tooltip(ayuda));

        if (listos == 0) {
            Pantalla.mostrar(avisoDeseos, false);
        } else if (deseosService.hayQueAvisar(listos, listosAvisados) && !"deseos.fxml".equals(pantallaActual)) {
            mostrarTextosAviso(listos);
            Pantalla.mostrar(avisoDeseos, true);
        } else if (avisoDeseos.isVisible()) {
            mostrarTextosAviso(listos);                 // el número puede haber bajado
        }
        // Si ha decidido sobre alguno el contador baja: así el siguiente que esté listo vuelve a avisar
        listosAvisados = listos;
    }

    // Notificación de Windows de los deseos que acaban de terminar su pausa, una sola vez por deseo: los
    // ya avisados se guardan en Preferences con una clave propia de esta base de datos (DeseosService).
    // Al abrir la app con varios listos sin avisar, una sola notificación agrupada
    private void notificarNuevosListos(List<Compra> deseos, LocalDateTime ahora) {
        Preferences prefs = Tema.preferencias();
        String clave = deseosService.claveNotificados(ConexionBD.archivo().getPath());
        String guardado = prefs.get(clave, "");
        Set<Integer> notificados = deseosService.leerNotificados(guardado);
        List<Compra> nuevos = deseosService.sinNotificar(deseos, notificados, ahora);
        String texto = deseosService.textoNotificacionNuevos(nuevos);
        if (texto != null) NotificacionWindows.mostrar("Timpact", texto);
        nuevos.forEach(d -> notificados.add(d.getId()));
        String actualizado = deseosService.guardarNotificados(notificados, deseos);
        if (!actualizado.equals(guardado)) prefs.put(clave, actualizado);
    }

    // Al pulsar la notificación: la ventana vuelve al frente (aunque estuviera minimizada) con Deseos
    private void abrirDeseosDesdeNotificacion() {
        if (contenido.getScene() != null && contenido.getScene().getWindow() instanceof Stage ventana) {
            ventana.setIconified(false);
            ventana.toFront();
        }
        cargarVista("deseos.fxml");
    }

    // Una frase del repertorio (DeseosService): la primera parte en negrita y el resto debajo
    private void mostrarTextosAviso(int listos) {
        DeseosService.Aviso aviso = deseosService.avisoListos(listos, azar);
        lblAvisoDeseosTitulo.setText(aviso.titulo());
        lblAvisoDeseos.setText(aviso.detalle());
        Pantalla.mostrar(lblAvisoDeseos, !aviso.detalle().isEmpty());
    }

    @FXML private void onIrCalculadora()  { cargarVista("calculadora.fxml"); }
    @FXML private void onIrCompras()      { cargarVista("compras.fxml"); }
    @FXML private void onIrDeseos()       { cargarVista("deseos.fxml"); }
    @FXML private void onIrEstadisticas() { cargarVista("estadisticas.fxml"); }
    @FXML private void onIrPerfil()       { cargarVista("perfil.fxml"); }
    @FXML private void onVerDeseosListos() { cargarVista("deseos.fxml"); }

    @FXML
    private void onCerrarAvisoDeseos() {
        Pantalla.mostrar(avisoDeseos, false);
    }

    @FXML private void onTemaAutomatico() { elegirTema(ModoTema.AUTOMATICO); }
    @FXML private void onTemaClaro()      { elegirTema(ModoTema.CLARO); }
    @FXML private void onTemaOscuro()     { elegirTema(ModoTema.OSCURO); }

    // Las tres opciones del menú de tema son excluyentes; se marca la guardada (App ya ha aplicado el tema)
    private void prepararBotonTema() {
        ToggleGroup grupo = new ToggleGroup();
        for (RadioMenuItem item : List.of(itemTemaAutomatico, itemTemaClaro, itemTemaOscuro)) {
            item.setToggleGroup(grupo);
        }
        actualizarBotonTema(Tema.modo());
    }

    private void elegirTema(ModoTema modo) {
        Tema.elegir(contenido.getScene(), modo);        // cambia el CSS y lo recuerda para la próxima vez
        actualizarBotonTema(modo);
    }

    // El botón dice el modo elegido, con su icono: medio círculo (Automático), sol (Claro) o luna (Oscuro).
    // Solo el modo («Automático»): con «Tema: » delante no cabe en la barra lateral; «Tema» va en el tooltip
    private void actualizarBotonTema(ModoTema modo) {
        btnTema.setText(modo.getTexto());
        btnTema.setAccessibleText("Tema de la aplicación: " + modo.getTexto() + ". Pulsa para cambiarlo");
        iconoTema.setContent(switch (modo) {
            case AUTOMATICO -> ICONO_AUTO;
            case CLARO -> ICONO_SOL;
            case OSCURO -> ICONO_LUNA;
        });
        itemTemaAutomatico.setSelected(modo == ModoTema.AUTOMATICO);
        itemTemaClaro.setSelected(modo == ModoTema.CLARO);
        itemTemaOscuro.setSelected(modo == ModoTema.OSCURO);
    }

    private void cargarVista(String fxml) {
        // Si Compras tiene cambios sin guardar, pregunta antes de salir
        if (controladorActual instanceof ComprasController compras && !compras.puedeSalir()) {
            return;
        }
        try {
            // Los avisos son de la pantalla anterior; se vacía antes de cargar, porque la nueva puede
            // avisar de un error o poner sus banners al iniciarse. Después, la bandeja va a la nueva
            bandeja.vaciarPagina();
            FXMLLoader cargador = new FXMLLoader(getClass().getResource("/com/timpact/view/" + fxml));
            Parent vista = cargador.load();
            bandeja.colocarEn(vista);
            contenido.getChildren().setAll(vista);
            controladorActual = cargador.getController();
            pantallaActual = fxml;
            desplazamiento.setVvalue(0);                // cada pantalla empieza arriba
            if ("deseos.fxml".equals(fxml)) {
                Pantalla.mostrar(avisoDeseos, false);   // ya está viendo sus deseos
            }

            botones.values().forEach(b -> b.getStyleClass().remove("activo"));
            Button activo = botones.get(fxml);
            if (activo != null) {
                activo.getStyleClass().add("activo");
            }
        } catch (IOException e) {      // FXML mal escrito o error dentro del initialize() de la pantalla
            Alertas.error("No se ha podido abrir la pantalla", "Ha habido un problema al abrir esta pantalla. "
                    + "Vuelve a intentarlo y, si continúa, reinicia la aplicación.", e);
        }
    }
}
