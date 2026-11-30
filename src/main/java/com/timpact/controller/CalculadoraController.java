package com.timpact.controller;

import com.timpact.dao.CategoriaDAO;
import com.timpact.dao.CompraDAO;
import com.timpact.dao.MotivoDAO;
import com.timpact.dao.PerfilDAO;
import com.timpact.model.Categoria;
import com.timpact.model.Compra;
import com.timpact.model.EstadoCalculadora;
import com.timpact.model.EstadoCompra;
import com.timpact.model.Motivo;
import com.timpact.model.PerfilLaboral;
import com.timpact.services.CalculadoraService;
import com.timpact.services.CategoriaService;
import com.timpact.services.DeseosService;
import com.timpact.services.EquivalenciasService;
import com.timpact.util.Alertas;
import com.timpact.util.Animacion;
import com.timpact.util.Aviso;
import com.timpact.util.EscalaTexto;
import com.timpact.util.Formato;
import com.timpact.util.Hitos;
import com.timpact.util.Pantalla;
import com.timpact.util.Validador;
import java.sql.SQLException;
import java.util.List;
import java.time.LocalDate;
import java.util.Random;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Pantalla Calculadora: convierte un precio en tiempo de trabajo (RN-01 y RN-02) y guarda la decisión.
 *
 * @author Irene Guerrero Recio
 */
public class CalculadoraController {

    private static final double ANCHO_ENTRADA_EN_UNA_FILA = 640;   // con letra de 14 px

    @FXML private TextField txtProducto, txtPrecio;
    @FXML private ComboBox<Categoria> cbCategoria;
    @FXML private Label lblErrorProducto, lblErrorPrecio, lblCampoCategoria;
    @FXML private GridPane gridEntrada;
    @FXML private HBox filaCategoria;
    @FXML private Button btnCalcular;
    @FXML private VBox panelVacio, panelResultado, panelReflexion;
    @FXML private Label lblTiempo, lblDias, lblEquivalencia;
    @FXML private Label lblPorcentajeMes, lblExplicacion, lblCompraGrande;
    @FXML private HBox avisoCompraGrande;
    @FXML private ProgressBar barraMes;
    @FXML private Label lblPregunta, lblComprarTexto, lblDesearTexto, lblDescartarTexto;
    @FXML private Button btnComprar, btnDesear, btnDescartar;
    @FXML private FlowPane filaMotivos;
    private final ToggleGroup motivos = new ToggleGroup();
    // Lo que hay en la pantalla, para encontrarlo igual al volver de otra pantalla
    private final EstadoCalculadora estado = EstadoCalculadora.ACTUAL;

    private final PerfilDAO perfilDAO = new PerfilDAO();
    private final CompraDAO compraDAO = new CompraDAO();
    private final DeseosService deseosService = new DeseosService();
    private final CategoriaDAO categoriaDAO = new CategoriaDAO();
    private final MotivoDAO motivoDAO = new MotivoDAO();
    private final CalculadoraService calc = new CalculadoraService();
    private final CategoriaService categoriaService = new CategoriaService();
    private final EquivalenciasService equivalencias = new EquivalenciasService();
    private final Random azar = new Random();

    private boolean entradaEnDosFilas;
    // Datos del último cálculo: se guardan al pulsar uno de los tres botones
    private boolean primeraDecision;         // aún no hay compras ni descartes: se ven las ayudas
    private PerfilLaboral perfil;
    private String producto;
    private double precio, valorHora;
    private long minutos;

    /** Prepara la pantalla al cargar el FXML. */
    @FXML
    public void initialize() {
        // Lo que había antes de entrar: preparar la pantalla lo borra, así que se lee primero
        boolean calculado = estado.isCalculado();
        Integer idMotivo = estado.getIdMotivo();
        // Ventana estrecha (portátil con el escalado al 150 %): la entrada pasa a dos filas
        gridEntrada.widthProperty().addListener((obs, antes, ahora) ->
                colocarEntrada(ahora.doubleValue() > 0 && ahora.doubleValue() < ANCHO_ENTRADA_EN_UNA_FILA * EscalaTexto.factor()));
        cargarCategorias(estado.getIdCategoria());
        Pantalla.mostrar(lblErrorProducto, false);
        Pantalla.mostrar(lblErrorPrecio, false);
        mostrarResultado(false);
        lblDesearTexto.setText("Tendrá " + DeseosService.HORAS_PAUSA + " horas de pausa de reflexión para que decidas con calma.");
        cargarMotivos(null);
        motivos.selectedToggleProperty().addListener((obs, antes, ahora) -> estado.setIdMotivo(motivoElegido()));
        cbCategoria.valueProperty().addListener((obs, antes, ahora) -> {
            if (ahora == null || ahora.getId() != DialogoLista.ID_ANADIR) estado.setIdCategoria(ahora == null ? null : ahora.getId());
        });
        DialogoLista.alElegirAnadir(cbCategoria, () -> DialogoLista.categorias().crear(), this::cargarCategorias);

        // Si cambia el producto o el precio, el resultado anterior ya no vale
        txtProducto.textProperty().addListener((obs, antes, ahora) -> {
            estado.setProducto(ahora);
            Pantalla.quitarError(txtProducto, lblErrorProducto);
            mostrarResultado(false);
        });
        txtPrecio.textProperty().addListener((obs, antes, ahora) -> {
            estado.setPrecio(ahora);
            Pantalla.quitarError(txtPrecio, lblErrorPrecio);
            mostrarResultado(false);
        });
        restaurar(calculado, idMotivo);
    }

    // Al volver de otra pantalla, todo como estaba. El orden importa: escribir en los campos borra el
    // resultado y el motivo, así que el motivo se marca después y el resultado se calcula al final
    // (con el perfil de ahora: si ha cambiado, sale el cálculo nuevo)
    private void restaurar(boolean calculado, Integer idMotivo) {
        txtProducto.setText(estado.getProducto());
        txtPrecio.setText(estado.getPrecio());
        seleccionarMotivo(idMotivo);
        if (calculado) onCalcular();
    }

    @FXML
    private void onCalcular() {
        try {
            perfil = perfilDAO.obtener();
            if (perfil == null) {                                    // RN-04
                Alertas.info("Configura tu perfil", "Para calcular las horas de trabajo hace falta saber cuánto vale tu hora. "
                        + "Te llevamos a Perfil.");
                MainController.navegar("perfil.fxml");
                return;
            }
            primeraDecision = deseosService.mostrarAyudasDeDecision(compraDAO.contarPorEstado(EstadoCompra.COMPRADA),
                    compraDAO.contarPorEstado(EstadoCompra.DESCARTADA));
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido leer el perfil", e);
            return;
        }
        if (!validar()) {
            mostrarResultado(false);
            return;
        }
        estado.setCalculado(true);
        valorHora = calc.valorHora(perfil.getIngresoMensual(), perfil.getHorasSemanales());   // RN-01
        minutos = calc.minutosDeTrabajo(precio, valorHora);                                   // RN-02
        mostrarCalculo();
        mostrarResultado(true);
    }

    // Comprueba los dos campos a la vez para enseñar cada error bajo su campo
    private boolean validar() {
        boolean correcto = true;
        try {
            producto = Validador.texto(txtProducto.getText(), "Producto", Validador.MAX_PRODUCTO);
        } catch (IllegalArgumentException e) {
            Pantalla.marcarError(txtProducto, lblErrorProducto, e.getMessage());
            correcto = false;
        }
        try {
            precio = Validador.precio(txtPrecio.getText());   // RN-05
        } catch (IllegalArgumentException e) {
            Pantalla.marcarError(txtPrecio, lblErrorPrecio, e.getMessage());
            correcto = false;
        }
        return correcto;
    }

    private void mostrarCalculo() {
        String tiempo = Formato.tiempo(minutos);
        double porcentaje = calc.porcentajeDelMes(minutos, perfil.getHorasSemanales());

        // Las horas, protagonistas; al lado de la equivalencia, el tiempo en la unidad que le toca por su
        // tamaño (horas, días, semanas...), nunca «≈ 0 días» (Formato.enTrabajo)
        Animacion.contar(lblTiempo, 0, minutos, Formato::tiempo);        // cuenta hacia arriba (300 ms)
        lblDias.setText(Formato.conMayuscula(Formato.enTrabajo(minutos, perfil)));
        lblEquivalencia.setText(equivalencias.elegir(minutos, perfil, azar).frase());   // concreta, al azar
        lblPorcentajeMes.setText(calc.textoPorcentajeDelMes(porcentaje));
        barraMes.setProgress(Pantalla.progreso(porcentaje));      // llena si cuesta un mes o más
        lblExplicacion.setText(calc.textoParteDelMes(minutos, perfil.getHorasSemanales()));
        // con más de 10.000 €, una sugerencia tranquila: no bloquea nada
        lblCompraGrande.setText(CalculadoraService.TEXTO_COMPRA_GRANDE);
        Pantalla.mostrar(avisoCompraGrande, calc.esCompraGrande(precio));

        lblPregunta.setText("¿Trabajarías " + tiempo + " por esto?");
        lblDescartarTexto.setText("Sumarás " + tiempo + " a tus horas recuperadas.");
        btnDescartar.setText(calc.textoDescartar(minutos));               // la recompensa, a la vista
        mostrarAyudas();
    }

    // En una fila: producto · precio · categoría · Calcular (31/14/39/16 %).
    // En dos (ventana estrecha): producto · precio arriba y categoría · Calcular abajo (60/40 %)
    private void colocarEntrada(boolean dosFilas) {
        if (dosFilas == entradaEnDosFilas) return;
        entradaEnDosFilas = dosFilas;
        double[] anchos = dosFilas ? new double[]{60, 40} : new double[]{31, 14, 39, 16};
        gridEntrada.getColumnConstraints().clear();
        for (double ancho : anchos) {
            ColumnConstraints columna = new ColumnConstraints();
            columna.setPercentWidth(ancho);
            gridEntrada.getColumnConstraints().add(columna);
        }
        GridPane.setConstraints(lblErrorPrecio, 1, 2, dosFilas ? 1 : 2, 1);
        GridPane.setConstraints(lblCampoCategoria, dosFilas ? 0 : 2, dosFilas ? 3 : 0);
        GridPane.setConstraints(filaCategoria, dosFilas ? 0 : 2, dosFilas ? 4 : 1);
        GridPane.setConstraints(btnCalcular, dosFilas ? 1 : 3, dosFilas ? 4 : 1);
    }

    // Las ayudas de las decisiones, debajo de los botones solo hasta la primera decisión (DeseosService)
    private void mostrarAyudas() {
        Pantalla.ayudaPrimeraVez(lblComprarTexto, btnComprar, primeraDecision);
        Pantalla.ayudaPrimeraVez(lblDesearTexto, btnDesear, primeraDecision);
        Pantalla.ayudaPrimeraVez(lblDescartarTexto, btnDescartar, primeraDecision);
    }

    // Una píldora por motivo y, al final, «+ Nueva» y «Editar» como en las categorías. En un
    // ToggleGroup, pulsar la elegida otra vez la desmarca; con el teclado: Tab y espacio
    private void cargarMotivos(Integer idSeleccionar) {
        filaMotivos.getChildren().clear();
        motivos.getToggles().clear();
        try {
            for (Motivo motivo : motivoDAO.listar()) {
                ToggleButton pildora = new ToggleButton(motivo.getNombre());
                pildora.setUserData(motivo.getId());
                pildora.setToggleGroup(motivos);
                pildora.getStyleClass().add("chip");
                pildora.setId("motivo" + motivo.getId());
                filaMotivos.getChildren().add(pildora);
            }
        } catch (SQLException e) {
            Alertas.errorBD("No se han podido cargar los motivos", e);
        }
        filaMotivos.getChildren().addAll(botonMotivos("btnNuevoMotivo", "+ Nuevo motivo", "Crear un motivo nuevo", this::onNuevoMotivo),
                                         botonMotivos("btnEditarMotivos", "Editar", "Renombrar o eliminar motivos", this::onModificarMotivos));
        seleccionarMotivo(idSeleccionar);
    }

    // «+ Nuevo motivo» y «Editar» al final de los motivos: enlaces discretos, para que no parezcan un motivo más
    private Button botonMotivos(String id, String texto, String ayuda, Runnable accion) {
        Button boton = new Button(texto);
        boton.setId(id);
        boton.getStyleClass().setAll("enlace", "enlace-pequeno");
        boton.setMinWidth(Region.USE_PREF_SIZE);
        boton.setTooltip(new Tooltip(ayuda));
        boton.setOnAction(e -> accion.run());
        return boton;
    }

    private void seleccionarMotivo(Integer id) {
        motivos.getToggles().stream().filter(t -> id != null && id.equals(t.getUserData()))
               .findFirst().ifPresentOrElse(motivos::selectToggle, () -> motivos.selectToggle(null));
    }

    private void onNuevoMotivo() {
        Integer id = DialogoLista.motivos().crear();
        if (id != null) cargarMotivos(id);
    }

    private void onModificarMotivos() {
        if (DialogoLista.motivos().modificar()) cargarMotivos(motivoElegido());
    }

    private Integer motivoElegido() {
        Toggle elegido = motivos.getSelectedToggle();
        return elegido == null ? null : (Integer) elegido.getUserData();
    }

    @FXML private void onLoCompro() { guardarCon(EstadoCompra.COMPRADA); }
    @FXML private void onLoPienso() { guardarCon(EstadoCompra.DESEADA); }
    @FXML private void onLoDejo()   { guardarCon(EstadoCompra.DESCARTADA); }

    // El aviso de lo que se ha hecho va a la bandeja, debajo del subtítulo
    private void guardarCon(EstadoCompra decision) {
        Categoria categoria = cbCategoria.getValue();
        if (categoria == null) {
            Alertas.error("Falta la categoría", "Elige una categoría para guardar el producto.");
            return;
        }
        try {
            Compra compra = new Compra(producto, precio, LocalDate.now(), decision, valorHora, minutos,
                                  null, categoria.getId(), perfil.getId());
            compra.setIdMotivo(calc.motivoAGuardar(decision, motivoElegido()));
            compraDAO.insertar(compra);
            estado.setUltimaCategoria(categoria.getId());   // la próxima vez se propone esta
            estado.vaciar();                // decidido: al volver, la Calculadora empieza de cero

            // Aviso breve y claro; al descartar, debajo, en qué se convierte ese tiempo (o el hito, si lo hay)
            String aviso = switch (decision) {
                case COMPRADA   -> "Compra guardada.";
                case DESEADA    -> "Añadido a tu lista de deseos, con " + DeseosService.HORAS_PAUSA + " horas de pausa.";
                case DESCARTADA -> "Descartado: +" + Formato.tiempo(minutos) + " recuperadas.";
            };
            if (decision != EstadoCompra.DESCARTADA) {
                Aviso.exito(aviso);
            } else {
                String hito = Hitos.nuevoHito(compraDAO.minutosPorEstado(EstadoCompra.DESCARTADA), perfil);
                if (hito != null) Aviso.hito(hito, aviso, true);
                else Aviso.recuperado(aviso, equivalencias.queSigueSiendoTuyaFrase(equivalencias.elegir(minutos, perfil, azar)));
            }
            botonesActivos(false);          // evita guardar dos veces el mismo cálculo
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido guardar", e);
        }
    }


    // Renombrar o eliminar categorías; después se recarga el desplegable conservando la elegida
    @FXML
    private void onModificarCategorias() {
        if (DialogoLista.categorias().modificar()) {
            Categoria actual = cbCategoria.getValue();
            cargarCategorias(actual == null ? null : actual.getId());
        }
    }

    // La elegida si la hay; si no, la última usada en la sesión o «Otros» (CategoriaService)
    private void cargarCategorias(Integer idSeleccionar) {
        try {
            List<Categoria> categorias = categoriaDAO.listar();
            Integer preferida = idSeleccionar != null ? idSeleccionar : estado.getUltimaCategoria();
            DialogoLista.llenarCombo(cbCategoria, categorias, categoriaService.porDefecto(categorias, preferida));
            DialogoLista.anadirOpcion(cbCategoria, new Categoria(DialogoLista.ID_ANADIR, "Añadir nueva…"));
        } catch (SQLException e) {
            Alertas.errorBD("No se han podido cargar las categorías", e);
        }
    }

    /** Ctrl+N desde Deseos: el foco en el producto, para escribir el deseo nuevo. */
    public void enfocarProducto() {
        txtProducto.requestFocus();
        txtProducto.selectAll();
    }

    // Antes de calcular se ve el estado vacío; después, el resultado y la reflexión
    private void mostrarResultado(boolean visible) {
        Pantalla.mostrar(panelVacio, !visible);
        Pantalla.mostrar(panelResultado, visible);
        Pantalla.mostrar(panelReflexion, visible);
        botonesActivos(true);
        if (!visible) {                                // otro producto: su motivo se elige de nuevo
            motivos.selectToggle(null);
            estado.setCalculado(false);
        }
    }

    private void botonesActivos(boolean activos) {
        btnComprar.setDisable(!activos);
        btnDesear.setDisable(!activos);
        btnDescartar.setDisable(!activos);
    }
}
