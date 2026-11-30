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
import com.timpact.services.AvisoComprasService;
import com.timpact.services.CalculadoraService;
import com.timpact.services.CategoriaService;
import com.timpact.services.EdicionCompraService;
import com.timpact.services.FiltrosService;
import com.timpact.services.ResumenService;
import com.timpact.services.ValoracionService;
import com.timpact.util.Alertas;
import com.timpact.util.Aviso;
import com.timpact.util.EscalaTexto;
import com.timpact.util.ExportadorCsv;
import com.timpact.util.Formato;
import com.timpact.util.Pantalla;
import com.timpact.util.Tablas;
import com.timpact.util.Tema;
import com.timpact.util.Validador;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

/**
 * Pantalla Compras: historial con búsqueda, filtros, alta, edición, borrado y exportación a CSV.
 *
 * @author Irene Guerrero Recio
 */
public class ComprasController {

    // Ancho mínimo del contenido para poner el formulario AL LADO de la tabla: mínimos de las
    // columnas (≈ 560 px) + formulario + separación. Con menos, el formulario baja debajo.
    private static final double ANCHO_LADO_A_LADO = 940;
    private static final double ANCHO_FORMULARIO = 280;
    private static final double ANCHO_FORMULARIO_ABAJO = 560;
    // Formulario: lo mínimo que se ven los campos (unos dos) y el margen que se deja por encima, a 14 px
    private static final double ALTO_MINIMO_CAMPOS = 120;
    private static final double ESPACIO_SOBRE_FORMULARIO = 16;
    private static final String CLAVE_VALORAR_POSPUESTA = ValoracionService.CLAVE_POSPUESTA;
    private static final String CLAVE_AVISO_OCULTO = AvisoComprasService.CLAVE_OCULTO;
    private static final String TEXTO_MES_LARGO = "de trabajo este mes · ";
    private static final String TEXTO_MES_CORTO = "este mes · ";

    @FXML private VBox panelVacio, panelContenido, formulario;
    @FXML private ScrollPane desplazamientoFormulario;
    @FXML private HBox pieFormulario;
    @FXML private HBox filaTabla;
    @FXML private Label lblNumCompras, lblNumComprasTexto, lblHorasTotal, lblHorasTotalTexto, lblEurosTotal, lblHorasMes, lblHorasMesTexto;
    @FXML private Label lblTotalTexto, lblTotalEuros, lblTotalTiempo;
    @FXML private TextField txtBuscar, txtNombre, txtPrecio, txtNotas;
    @FXML private FlowPane filtros;
    @FXML private FlowPane resumenCompras;      // las cuatro cifras de arriba
    private String eurosDelMes;                 // «59,90 €»: va en la línea de apoyo de la cuarta cifra
    @FXML private TableView<Compra> tabla;
    @FXML private TableColumn<Compra, String> colNombre, colCategoria;
    @FXML private TableColumn<Compra, Double> colPrecio;
    @FXML private TableColumn<Compra, Long> colTiempo;
    @FXML private TableColumn<Compra, LocalDate> colFecha;
    @FXML private TableColumn<Compra, Void> colEliminar;
    @FXML private Label lblTituloDetalle, lblTextoDetalle, lblError;
    @FXML private DatePicker dpFecha;
    @FXML private ComboBox<Categoria> cbCategoria;
    @FXML private ComboBox<Motivo> cbMotivo;
    @FXML private ComboBox<Boolean> cbVolveria;
    @FXML private HBox cajaValorar;
    @FXML private Label lblValorar;
    @FXML private HBox cajaAviso;
    @FXML private Label lblAviso;
    @FXML private Button btnGuardar, btnEliminar, btnAviso;

    private final CompraDAO compraDAO = new CompraDAO();
    private final CategoriaService categoriaService = new CategoriaService();
    private final CategoriaDAO categoriaDAO = new CategoriaDAO();
    private final MotivoDAO motivoDAO = new MotivoDAO();
    private final PerfilDAO perfilDAO = new PerfilDAO();
    private final CalculadoraService calc = new CalculadoraService();
    private final ResumenService resumen = new ResumenService();
    private final ToggleGroup grupoFiltros = new ToggleGroup();
    private final EdicionCompraService edicion = new EdicionCompraService();
    private final ValoracionService valoracion = new ValoracionService();
    private final AvisoComprasService avisoCompras = new AvisoComprasService();
    private Compra porValorar;                       // la compra de «¿Volverías a comprar…?»

    private int idCategoriaFiltro = 0;       // 0 = todas
    private boolean soloSinValorar;          // «Valorar ahora»: la tabla enseña solo las compras sin valorar
    private final List<ToggleButton> chips = new ArrayList<>();     // «Todas» y una por categoría
    private final MenuButton botonMas = new MenuButton("Más");                // las que no caben en la fila
    private final FiltrosService filtrosService = new FiltrosService();
    private Compra seleccionada;             // null = se está creando una compra nueva
    private boolean creandoPrimera;          // ha pulsado «Añadir compra» cuando aún no tenía ninguna
    private boolean seleccionandoDesdeCodigo; // la fila la elige el programa (recargar, volver atrás): sin preguntar

    /** Prepara la pantalla al cargar el FXML. */
    @FXML
    public void initialize() {
        Aviso.bannersDePagina(cajaValorar, cajaAviso);   // a la bandeja de avisos, debajo del subtítulo
        configurarTabla();
        configurarFormulario();
        txtBuscar.textProperty().addListener((obs, antes, ahora) -> cargarTabla());
        botonMas.getStyleClass().setAll("chip", "chip-mas");
        botonMas.setId("btnMasCategorias");
        botonMas.setAccessibleText("Más categorías");
        filtros.widthProperty().addListener((obs, antes, ahora) -> colocarChips());
        panelContenido.widthProperty().addListener((obs, antes, ahora) -> colocarFormulario());
        resumenCompras.widthProperty().addListener((obs, antes, ahora) -> ajustarApoyoDelMes());
        formulario.sceneProperty().addListener((obs, antes, escena) -> {
            if (escena != null) Platform.runLater(this::limitarFormulario);
        });
        colocarFormulario();
        cargarCategorias(null);
        cargarTabla();
    }

    private void configurarTabla() {
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colCategoria.setCellValueFactory(new PropertyValueFactory<>("nombreCategoria"));
        colFecha.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        // Precio y tiempo ordenan por su número y van a la derecha; se abre por fecha, de la más reciente
        Tablas.columnaEuros(colPrecio);
        Tablas.columnaTiempo(colTiempo);
        Tablas.ordenarPor(tabla, colFecha, TableColumn.SortType.DESCENDING);
        Tablas.textoConAyuda(colNombre);
        Tablas.filasConMotivo(tabla);
        configurarAtajosTabla();
        mostrarPreguntaValorar();
        colFecha.setCellFactory(columna -> new TableCell<>() {
            @Override protected void updateItem(LocalDate fecha, boolean vacia) {
                super.updateItem(fecha, vacia);
                setText(vacia ? null : Formato.fecha(fecha));
            }
        });
        Tablas.columnaEliminar(colEliminar, this::eliminar);   // la «×» y Supr
        List<TableColumn<Compra, ?>> columnas = List.of(colNombre, colCategoria, colFecha, colPrecio, colTiempo);
        Tablas.anchosColumnas(tabla, columnas, 0.29, 0.20, 0.19, 0.14, 0.18);
        // Si no cabe todo (ventana pequeña o escalado al 150 %) se oculta Categoría: sigue a la vista
        // en el formulario y en los filtros
        Tablas.ocultarSiNoCabe(tabla, columnas, colCategoria);
        tabla.setPlaceholder(new Label("Ninguna compra coincide con estos filtros. Prueba a limpiarlos."));
        alinearFilaTotales();
        // Al elegir otra fila con cambios sin guardar se pregunta; si sigue editando, vuelve a la fila de antes
        tabla.getSelectionModel().selectedItemProperty().addListener((obs, antes, ahora) -> {
            if (ahora == null || ahora == seleccionada) return;
            if (!seleccionandoDesdeCodigo && !puedeSalir()) {
                Platform.runLater(() -> elegirDesdeCodigo(antes));
                return;
            }
            rellenarFormulario(ahora);
        });
    }

    // Atajos de la tabla: Intro o doble clic editan la fila; Esc deja de editarla (formulario de compra nueva)
    private void configurarAtajosTabla() {
        tabla.addEventHandler(KeyEvent.KEY_PRESSED, tecla -> {
            if (tecla.getCode() == KeyCode.ENTER && tabla.getSelectionModel().getSelectedItem() != null) {
                editar();
                tecla.consume();
            } else if (tecla.getCode() == KeyCode.ESCAPE) {
                nuevaCompra();
                tecla.consume();
            }
        });
        tabla.setOnMouseClicked(clic -> {
            if (clic.getClickCount() == 2 && tabla.getSelectionModel().getSelectedItem() != null) editar();
        });
    }

    // Fila de totales: el texto ocupa lo que Producto + Categoría + Fecha; los euros, lo que Precio; el
    // tiempo empieza bajo Tiempo y usa también el hueco de la «×», para que su equivalencia quepa entera
    private void alinearFilaTotales() {
        Tablas.alinearConColumnas(lblTotalTexto, List.of(colNombre, colCategoria, colFecha));
        Tablas.alinearConColumnas(lblTotalEuros, List.of(colPrecio));
        Tablas.alinearConColumnas(lblTotalTiempo, List.of(colTiempo, colEliminar));
    }

    private void configurarFormulario() {
        cargarMotivos(null);
        // «Añadir nueva…» / «Añadir nuevo…» al final de los desplegables abre el diálogo de crear
        DialogoLista.alElegirAnadir(cbCategoria, () -> DialogoLista.categorias().crear(), this::cargarCategorias);
        DialogoLista.alElegirAnadir(cbMotivo, () -> DialogoLista.motivos().crear(), this::cargarMotivos);
        Pantalla.desplegableOpcional(cbVolveria, "Sin valorar", List.of(true, false), si -> si ? "Sí" : "No");
        dpFecha.setConverter(new StringConverter<>() {
            @Override public String toString(LocalDate fecha) { return Formato.fecha(fecha); }
            @Override public LocalDate fromString(String texto) { return Formato.leerFecha(texto); }   // mal escrita: null
        });
        // El error del formulario se oculta en cuanto el usuario vuelve a escribir (los avisos de la
        // bandeja se quedan hasta que se cierran). Enter en un campo guarda
        Pantalla.mostrar(lblError, false);
        for (TextField campo : List.of(txtNombre, txtPrecio, txtNotas)) {
            campo.textProperty().addListener((obs, antes, ahora) -> Pantalla.mostrar(lblError, false));
            campo.setOnAction(e -> onGuardar());
        }
    }

    // El panel «Modificar compra» nunca es más alto que la parte visible de la ventana: si sus campos no
    // caben, se desplazan dentro del panel y el pie con «Guardar cambios» sigue a la vista
    private void limitarFormulario() {
        ScrollPane pagina = null;
        for (Parent p = formulario.getParent(); p != null; p = p.getParent()) {
            if (p instanceof ScrollPane sp) { pagina = sp; break; }
        }
        if (pagina == null) return;
        ScrollPane visible = pagina;
        Runnable ajustar = () -> {
            double resto = formulario.getHeight() - desplazamientoFormulario.getHeight();   // título, pie y márgenes
            double alto = visible.getViewportBounds().getHeight() - resto - ESPACIO_SOBRE_FORMULARIO;
            desplazamientoFormulario.setMaxHeight(Math.max(ALTO_MINIMO_CAMPOS * EscalaTexto.factor(), alto));
        };
        visible.viewportBoundsProperty().addListener((obs, antes, ahora) -> ajustar.run());
        ajustar.run();
    }

    // Ventana ancha: formulario a la derecha. Estrecha: debajo, para que la tabla no corte textos.
    // Las medidas están pensadas para letra de 14 px y crecen con la letra (EscalaTexto.factor).
    private void colocarFormulario() {
        double factor = EscalaTexto.factor();
        boolean estaAlLado = filaTabla.getChildren().contains(formulario);
        // Antes de mostrarse el ancho es 0: se deja donde está (al lado, como en el FXML)
        boolean alLado = panelContenido.getWidth() == 0 ? estaAlLado
                : panelContenido.getWidth() >= ANCHO_LADO_A_LADO * factor;
        if (alLado && !estaAlLado) {
            panelContenido.getChildren().remove(formulario);
            filaTabla.getChildren().add(formulario);
        } else if (!alLado && estaAlLado) {
            filaTabla.getChildren().remove(formulario);
            panelContenido.getChildren().add(formulario);
        }
        double ancho = ANCHO_FORMULARIO * factor;
        formulario.setMinWidth(alLado ? ancho : 0);
        formulario.setPrefWidth(ancho);
        formulario.setMaxWidth(alLado ? ancho : ANCHO_FORMULARIO_ABAJO * factor);
    }

    // Rellena el desplegable y los chips de filtro. Si la categoría del filtro
    // se ha borrado, el filtro vuelve a «Todas».
    private void cargarCategorias(Integer idSeleccionar) {
        try {
            List<Categoria> categorias = categoriaDAO.listar();
            Integer preferida = idSeleccionar != null ? idSeleccionar : EstadoCalculadora.ACTUAL.getUltimaCategoria();
            DialogoLista.llenarCombo(cbCategoria, categorias, categoriaService.porDefecto(categorias, preferida));
            DialogoLista.anadirOpcion(cbCategoria, new Categoria(DialogoLista.ID_ANADIR, "Añadir nueva…"));

            if (categorias.stream().noneMatch(c -> c.getId() == idCategoriaFiltro)) {
                idCategoriaFiltro = 0;
            }
            grupoFiltros.getToggles().clear();
            chips.clear();
            chips.add(chip("Todas", 0));
            for (Categoria categoria : categorias) {
                chips.add(chip(categoria.getNombre(), categoria.getId()));
            }
            colocarChips();
        } catch (SQLException e) {
            Alertas.errorBD("No se han podido cargar las categorías", e);
        }
    }

    // Una sola fila de chips: los que caben y el resto en «Más» (FiltrosService); «Todas» y la categoría
    // elegida siempre a la vista. Se vuelve a calcular al cambiar el ancho y al elegir otra categoría
    private void colocarChips() {
        double disponible = filtros.getWidth();
        if (disponible <= 0 || filtros.getScene() == null) {        // aún sin medir: todos, y se recoloca al medirse
            filtros.getChildren().setAll(chips);
            return;
        }
        filtros.getChildren().setAll(chips);
        filtros.getChildren().add(botonMas);
        filtros.applyCss();
        double[] anchos = chips.stream().mapToDouble(c -> c.prefWidth(-1)).toArray();
        int elegido = -1;
        for (int i = 0; i < chips.size(); i++) {
            if (chips.get(i).isSelected()) elegido = i;
        }
        List<Integer> visibles = filtros.getChildren().isEmpty() ? List.of()
                : filtrosService.visibles(anchos, filtros.getHgap(), botonMas.prefWidth(-1), disponible, elegido);
        List<Node> fila = new ArrayList<>();
        botonMas.getItems().clear();
        for (int i = 0; i < chips.size(); i++) {
            ToggleButton chip = chips.get(i);
            if (visibles.contains(i)) {
                fila.add(chip);
            } else {
                MenuItem opcion = new MenuItem(chip.getText());
                opcion.setOnAction(evento -> {
                    chip.setSelected(true);
                    chip.fire();                    // lo mismo que pulsar el chip: filtra la tabla
                    colocarChips();                 // y la elegida pasa a verse en la fila
                });
                botonMas.getItems().add(opcion);
            }
        }
        if (!botonMas.getItems().isEmpty()) fila.add(botonMas);
        filtros.getChildren().setAll(fila);
    }

    // setOnAction solo salta cuando el usuario pulsa el chip, no cuando el código lo marca al crearlo
    private ToggleButton chip(String texto, int idCategoria) {
        ToggleButton chip = new ToggleButton(texto);
        chip.getStyleClass().setAll("chip");
        chip.setToggleGroup(grupoFiltros);
        chip.setSelected(!soloSinValorar && idCategoria == idCategoriaFiltro);
        chip.setOnAction(evento -> {
            chip.setSelected(true);                  // pulsar el chip ya marcado no lo desmarca
            idCategoriaFiltro = idCategoria;
            soloSinValorar = false;               // cualquier chip vuelve a la vista normal
            cargarTabla();
        });
        return chip;
    }

    private void cargarTabla() {
        cargarTabla(null);
    }

    // Carga las compras con los filtros actuales y vuelve a seleccionar la fila indicada (null: la primera)
    private void cargarTabla(Integer idSeleccionar) {
        try {
            seleccionarFila(cargarFilas(), idSeleccionar);
        } catch (SQLException e) {
            Alertas.errorBD("No se han podido cargar las compras", e);
        }
    }

    // Actualiza la tabla, la fila de totales y el resumen sin tocar la selección ni el formulario
    private List<Compra> cargarFilas() throws SQLException {
        List<Compra> compras = compraDAO.buscar(txtBuscar.getText(), idCategoriaFiltro, EstadoCompra.COMPRADA);
        if (soloSinValorar) compras = avisoCompras.sinValorar(compras, LocalDate.now());
        Tablas.ponerFilas(tabla, compras);
        Tablas.ajustarAltura(tabla, compras.size());
        PerfilLaboral perfil = perfilDAO.obtener();      // sus horas dan la unidad de los tiempos grandes
        mostrarTotales(compras, perfil);
        mostrarResumen(perfil);
        mostrarAviso();                                 // al categorizar o valorar, el número baja o el aviso se va
        return compras;
    }

    // Fila de totales: suma de lo que se está mostrando (con la búsqueda y el filtro aplicados)
    private void mostrarTotales(List<Compra> visibles, PerfilLaboral perfil) {
        lblTotalTexto.setText("Total de " + Formato.cantidad(visibles.size(), "compra", "compras"));
        lblTotalEuros.setText(Formato.euros(resumen.totalEuros(visibles)));
        // «16 h 30 min» y, si pasa de una jornada, debajo y en gris «≈ 2,1 días»
        Pantalla.totalDestacado(lblTotalTiempo, resumen.totalMinutos(visibles), perfil);
    }


    // Resumen de arriba: TODO el historial, sin filtros (los totales de lo filtrado van bajo la tabla).
    // Lo suma la base de datos: no hace falta traer todas las compras para contarlas
    private void mostrarResumen(PerfilLaboral perfil) throws SQLException {
        int numCompras = compraDAO.contarPorEstado(EstadoCompra.COMPRADA);
        lblNumCompras.setText(String.valueOf(numCompras));
        lblNumComprasTexto.setText(numCompras == 1 ? "compra registrada" : "compras registradas");
        // Las horas en «h min»; si pasan de una jornada, la equivalencia («≈ 1,7 semanas») en la explicación
        long total = compraDAO.minutosPorEstado(EstadoCompra.COMPRADA);
        lblHorasTotal.setText(Formato.tiempo(total));
        lblHorasTotalTexto.setText(Formato.esTiempoGrande(total, perfil)
                ? Formato.tiempoGrande(total, perfil) + " en total" : "de trabajo en total");
        lblEurosTotal.setText(Formato.euros(compraDAO.eurosPorEstado(EstadoCompra.COMPRADA)));
        YearMonth mes = YearMonth.now();
        long delMes = compraDAO.minutosDelMes(mes);
        lblHorasMes.setText(Formato.tiempo(delMes));
        eurosDelMes = Formato.euros(compraDAO.gastoDelMes(mes));
        ajustarApoyoDelMes();

        // Estado vacío: no hay ninguna compra guardada y no se está creando la primera
        boolean verVacio = numCompras == 0 && !creandoPrimera;
        Pantalla.mostrar(panelVacio, verVacio);
        Pantalla.mostrar(panelContenido, !verVacio);
    }

    // Línea de apoyo de la cuarta cifra: «de trabajo este mes · 59,90 €». Si con ella las cuatro cifras no
    // caben en una fila del resumen, la corta «este mes · 59,90 €» (si ni así caben, bajan a otra fila)
    private void ajustarApoyoDelMes() {
        if (eurosDelMes == null) return;
        lblHorasMesTexto.setText(TEXTO_MES_LARGO + eurosDelMes);
        double disponible = resumenCompras.getWidth() - resumenCompras.snappedLeftInset() - resumenCompras.snappedRightInset();
        double necesario = resumenCompras.getChildren().stream().mapToDouble(n -> n.prefWidth(-1)).sum();
        if (disponible > 0 && necesario > disponible) lblHorasMesTexto.setText(TEXTO_MES_CORTO + eurosDelMes);
    }

    // Sin filas, el formulario queda en modo «nueva compra»
    private void seleccionarFila(List<Compra> compras, Integer idSeleccionar) {
        // la primera de la tabla tal como está ordenada (no la primera de la consulta)
        Compra elegir = tabla.getItems().isEmpty() ? null : tabla.getItems().get(0);
        for (Compra compra : compras) {
            if (idSeleccionar != null && compra.getId() == idSeleccionar) {
                elegir = compra;
            }
        }
        if (elegir != null) {
            elegirDesdeCodigo(elegir);
            tabla.scrollTo(elegir);
        } else {
            prepararNueva();
        }
    }

    // Selecciona una fila (o ninguna) sin preguntar por cambios: la elige el programa, no el usuario
    private void elegirDesdeCodigo(Compra compra) {
        seleccionandoDesdeCodigo = true;
        try {
            if (compra == null) tabla.getSelectionModel().clearSelection();
            else tabla.getSelectionModel().select(compra);
        } finally {
            seleccionandoDesdeCodigo = false;
        }
    }

    /**
     * true si se puede salir del formulario (cambiar de fila o de pantalla): no hay cambios sin guardar
     * o el usuario decide descartarlos. MainController lo pregunta antes de cambiar de pantalla.
     */
    public boolean puedeSalir() {
        Categoria cat = cbCategoria.getValue();
        boolean cambios = edicion.hayCambios(seleccionada, txtNombre.getText(), txtPrecio.getText(),
                dpFecha.getValue(), txtNotas.getText(), cat == null ? null : cat.getId(), idMotivoElegido(),
                cbVolveria.getValue());
        return !cambios || Alertas.confirmar("¿Descartar los cambios?",
                "Has cambiado «" + lblTituloDetalle.getText() + "» y no lo has guardado.",
                "Descartar cambios", "Seguir editando", false);
    }

    // Editar la fila elegida: el formulario ya la enseña; el foco va a su primer campo
    private void editar() {
        enfocarNombre();
        txtNombre.selectAll();
    }

    // El foco en el nombre, ahora y otra vez en cuanto se dibuje la pantalla: el panel de los campos es un
    // ScrollPane, que al montarse por primera vez vuelve a colocar su contenido y le quitaría el foco
    private void enfocarNombre() {
        txtNombre.requestFocus();
        Platform.runLater(txtNombre::requestFocus);
    }

    /** Ctrl+N: formulario de compra nueva (preguntando antes si hay cambios sin guardar). */
    public void nuevaCompra() {
        if (puedeSalir()) {
            empezarNueva();
        }
    }

    /** Ctrl+F: lleva el foco al buscador. */
    public void enfocarBuscador() {
        Pantalla.mostrar(panelVacio, false);
        Pantalla.mostrar(panelContenido, true);
        txtBuscar.requestFocus();
        txtBuscar.selectAll();
    }

    /** Desde el gráfico de Estadísticas: enseña solo las compras de esa categoría. */
    public void filtrarPorCategoria(int idCategoria) {
        idCategoriaFiltro = idCategoria;
        soloSinValorar = false;
        cargarCategorias(null);                  // marca el chip de esa categoría
        cargarTabla();
    }

    private void rellenarFormulario(Compra compra) {
        seleccionada = compra;
        lblTituloDetalle.setText("Modificar compra");
        lblTextoDetalle.setText("Cambia lo que necesites y guarda.");
        btnGuardar.setText("Guardar cambios");
        btnEliminar.setDisable(false);
        txtNombre.setText(compra.getNombre());
        txtPrecio.setText(Formato.numero(compra.getPrecio()));
        dpFecha.setValue(compra.getFecha());
        txtNotas.setText(compra.getNotas() == null ? "" : compra.getNotas());
        cbCategoria.getItems().stream().filter(cat -> cat.getId() == compra.getIdCategoria())
                   .findFirst().ifPresent(cbCategoria::setValue);
        elegirMotivo(compra.getIdMotivo());
        cbVolveria.setValue(compra.getVolveria());
        Pantalla.mostrar(lblError, false);
    }

    private void prepararNueva() {
        seleccionada = null;
        tabla.getSelectionModel().clearSelection();
        lblTituloDetalle.setText("Nueva compra");
        lblTextoDetalle.setText("Registra una compra que ya has hecho.");
        btnGuardar.setText("Guardar compra");
        btnEliminar.setDisable(true);
        txtNombre.clear();
        txtPrecio.clear();
        txtNotas.clear();
        dpFecha.setValue(LocalDate.now());
        // una compra nueva propone la última categoría usada en la sesión o, si no hay, «Otros»
        Integer propuesta = categoriaService.porDefecto(cbCategoria.getItems(), EstadoCalculadora.ACTUAL.getUltimaCategoria());
        cbCategoria.getItems().stream().filter(c -> propuesta != null && c.getId() == propuesta).findFirst()
                   .ifPresent(cbCategoria::setValue);
        cbMotivo.setValue(null);
        cbVolveria.setValue(null);
        Pantalla.mostrar(lblError, false);
    }

    @FXML
    private void onNueva() {
        nuevaCompra();
    }

    private void empezarNueva() {
        creandoPrimera = tabla.getItems().isEmpty();
        Pantalla.mostrar(panelVacio, false);
        Pantalla.mostrar(panelContenido, true);
        prepararNueva();
        enfocarNombre();
    }

    @FXML
    private void onGuardar() {
        try {
            boolean esNueva = seleccionada == null;
            Compra datos = leerFormulario();
            Integer idSeleccionar = guardar(datos);
            EstadoCalculadora.ACTUAL.setUltimaCategoria(datos.getIdCategoria());   // la próxima vez se propone esta
            creandoPrimera = false;
            cargarTabla(idSeleccionar);           // si era una modificación, la fila sigue seleccionada
            Aviso.exito(esNueva ? "Compra guardada." : "Cambios guardados.");
        } catch (IllegalArgumentException e) {
            lblError.setText(e.getMessage());
            Pantalla.mostrar(lblError, true);
        } catch (SQLException e) {
            Alertas.errorBD("No se han podido guardar los datos", e);
        }
    }

    // Valida el formulario y lanza IllegalArgumentException con el motivo si algo está mal.
    // El valor de la hora, los minutos y el perfil se rellenan después, en guardar().
    private Compra leerFormulario() {
        String nombre = Validador.texto(txtNombre.getText(), "Producto", Validador.MAX_PRODUCTO);
        double precio = Validador.precio(txtPrecio.getText());                                       // RN-05
        LocalDate fecha = dpFecha.getValue();
        if (fecha == null) {
            throw new IllegalArgumentException("Escribe una fecha válida (dd/mm/aaaa)");
        }
        if (fecha.isAfter(LocalDate.now())) {                                                      // RN-07
            throw new IllegalArgumentException("Elige la fecha de hoy o una anterior");
        }
        Categoria cat = cbCategoria.getValue();
        if (cat == null) {
            throw new IllegalArgumentException("Elige una categoría");
        }
        String notas = Validador.textoOpcional(txtNotas.getText(), "Notas", Validador.MAX_NOTAS);
        Compra compra = new Compra(nombre, precio, fecha, EstadoCompra.COMPRADA, 0, 0, notas, cat.getId(), 0);
        compra.setIdMotivo(idMotivoElegido());
        compra.setVolveria(cbVolveria.getValue());
        return compra;
    }

    // Alta o modificación. Devuelve el id de la fila a seleccionar después (null: la primera).
    // La tabla no se toca hasta que la base de datos confirma que se ha guardado.
    private Integer guardar(Compra compra) throws SQLException {
        if (seleccionada == null) {
            PerfilLaboral perfil = perfilDAO.obtener();
            if (perfil == null) {                                                                  // RN-04
                throw new IllegalArgumentException("Configura tu perfil para poder guardar compras");
            }
            compra.setValorHoraAplicado(calc.valorHora(perfil.getIngresoMensual(), perfil.getHorasSemanales()));
            compra.setMinutosTrabajo(calc.minutosDeTrabajo(compra.getPrecio(), compra.getValorHoraAplicado()));
            compra.setIdPerfil(perfil.getId());
            compraDAO.insertar(compra);
            return null;
        }
        // RN-03: al modificar, los minutos se recalculan con el valor de la hora QUE TENÍA esa compra
        compra.setId(seleccionada.getId());
        compra.setValorHoraAplicado(seleccionada.getValorHoraAplicado());
        compra.setMinutosTrabajo(calc.minutosDeTrabajo(compra.getPrecio(), compra.getValorHoraAplicado()));
        compra.setIdPerfil(seleccionada.getIdPerfil());
        compraDAO.actualizar(compra);
        return compra.getId();
    }

    // «¿Volverías a comprar…?»: la compra sin valorar más antigua de entre 7 y 30 días, si hoy no se
    // ha dicho «Ahora no». Una sola a la vez
    private void mostrarPreguntaValorar() {
        porValorar = null;
        LocalDate hoy = LocalDate.now();
        String pospuesta = Tema.preferencias().get(CLAVE_VALORAR_POSPUESTA, null);
        if (valoracion.sePuedePreguntar(pospuesta == null ? null : LocalDate.parse(pospuesta), hoy)) {
            try {
                porValorar = compraDAO.pendienteDeValorar(valoracion.desde(hoy), valoracion.hasta(hoy));
            } catch (SQLException e) {
                Alertas.errorBD("No se han podido leer tus compras", e);
            }
        }
        if (porValorar != null) lblValorar.setText(valoracion.pregunta(porValorar.getNombre()));
        Pantalla.mostrar(cajaValorar, porValorar != null);
    }

    // Aviso para valorar las compras sin valorar («Tienes 3 compras sin valorar…»): solo si no se ve ya la
    // pregunta de valorar una compra concreta. La decisión y la frase son de AvisoComprasService
    private void mostrarAviso() {
        int sinValorar = 0;
        LocalDate hoy = LocalDate.now();
        try {
            sinValorar = compraDAO.comprasSinValorar(avisoCompras.valorablesHasta(hoy));
        } catch (SQLException e) {
            Alertas.errorBD("No se han podido leer tus compras", e);
        }
        String oculto = Tema.preferencias().get(CLAVE_AVISO_OCULTO, null);
        String aviso = avisoCompras.aviso(sinValorar, oculto == null ? null : LocalDate.parse(oculto), hoy,
                cajaValorar.isVisible());
        if (aviso != null) lblAviso.setText(aviso);
        Pantalla.mostrar(cajaAviso, aviso != null);
    }

    // «Valorar ahora»: la tabla enseña solo las que están sin valorar, para responder en el formulario
    @FXML
    private void onAvisoAccion() {
        soloSinValorar = true;
        idCategoriaFiltro = 0;
        grupoFiltros.selectToggle(null);      // ningún chip marcado: no es un filtro de categoría
        cargarTabla();
    }

    // «Ahora no»: el aviso se aparta 7 días
    @FXML
    private void onAvisoLuego() {
        Tema.preferencias().put(CLAVE_AVISO_OCULTO, LocalDate.now().toString());
        Pantalla.mostrar(cajaAviso, false);
    }

    @FXML private void onVolveriaSi() { valorar(true); }
    @FXML private void onVolveriaNo() { valorar(false); }

    private void valorar(boolean volveria) {
        try {
            compraDAO.valorar(porValorar.getId(), volveria);
            Pantalla.mostrar(cajaValorar, false);           // y, si toca, ahora sí el aviso de completar
            Compra elegida = tabla.getSelectionModel().getSelectedItem();
            cargarTabla(elegida == null ? null : elegida.getId());     // el formulario enseña la respuesta
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido guardar tu respuesta", e);
        }
    }

    // «Ahora no»: no se vuelve a preguntar hasta mañana
    @FXML
    private void onAhoraNo() {
        Tema.preferencias().put(CLAVE_VALORAR_POSPUESTA, LocalDate.now().toString());
        Pantalla.mostrar(cajaValorar, false);
        mostrarAviso();
    }

    @FXML
    private void onEliminar() {
        Compra compra = tabla.getSelectionModel().getSelectedItem();
        if (compra != null) {
            eliminar(compra);
        }
    }

    // Lo usan el botón del formulario y la «×» de cada fila
    private void eliminar(Compra compra) {
        if (!Alertas.confirmar("¿Eliminar «" + compra.getNombre() + "»?",
                "Se eliminará de tu historial y no se puede deshacer.", "Eliminar", true)) {                          // RN-09
            return;
        }
        try {
            compraDAO.eliminar(compra.getId());
            if (seleccionada == null) {
                cargarFilas();                // estaba escribiendo una compra nueva: no se le borra el formulario
            } else {
                // si ha borrado otra fila, la que estaba editando sigue seleccionada
                cargarTabla(seleccionada.getId() == compra.getId() ? null : seleccionada.getId());
            }
            Aviso.exito("Compra eliminada.");
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido eliminar", e);
        }
    }


    // Al eliminar un motivo sus compras se quedan «Sin indicar»: hay que recargar también la tabla
    @FXML
    private void onModificarMotivos() {
        if (!DialogoLista.motivos().modificar()) return;
        cargarMotivos(idMotivoElegido());
        cargarTabla(seleccionada == null ? null : seleccionada.getId());
    }

    // Desplegable de motivos con «Sin indicar» primero, y el indicado elegido (si sigue existiendo)
    private void cargarMotivos(Integer idSeleccionar) {
        try {
            Pantalla.desplegableOpcional(cbMotivo, MotivoDAO.SIN_INDICAR, motivoDAO.listar(), Motivo::getNombre);
            DialogoLista.anadirOpcion(cbMotivo, new Motivo(DialogoLista.ID_ANADIR, "Añadir nuevo…"));
            elegirMotivo(idSeleccionar);
        } catch (SQLException e) {
            Alertas.errorBD("No se han podido cargar los motivos", e);
        }
    }

    private void elegirMotivo(Integer id) {
        cbMotivo.setValue(cbMotivo.getItems().stream().filter(m -> m != null && id != null && m.getId() == id)
                                  .findFirst().orElse(null));
    }

    private Integer idMotivoElegido() {
        return cbMotivo.getValue() == null ? null : cbMotivo.getValue().getId();
    }

    // Al eliminar una categoría sus compras pasan a la que se elija: hay que recargar también la tabla
    @FXML
    private void onModificarCategorias() {
        if (!DialogoLista.categorias().modificar()) {
            return;
        }
        Categoria actual = cbCategoria.getValue();
        Integer idSeleccionada = seleccionada == null ? null : seleccionada.getId();
        cargarCategorias(actual == null ? null : actual.getId());
        cargarTabla(idSeleccionada);
    }

    @FXML
    private void onLimpiarFiltros() {
        idCategoriaFiltro = 0;
        grupoFiltros.getToggles().get(0).setSelected(true);    // el primer chip es «Todas»
        txtBuscar.clear();
        cargarTabla();
    }

    @FXML
    private void onIrCalculadora() {
        MainController.navegar("calculadora.fxml");
    }

    // Exporta lo que se ve en la tabla (con los filtros aplicados)
    @FXML
    private void onExportarCsv() {
        if (tabla.getItems().isEmpty()) {
            Alertas.info("Nada que exportar", "No hay compras con estos filtros. Prueba a limpiarlos para exportar todo el historial.");
            return;
        }
        FileChooser selector = new FileChooser();
        selector.setTitle("Exportar compras");
        selector.setInitialFileName("Timpact_compras_" + LocalDate.now() + ".csv");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File destino = selector.showSaveDialog(tabla.getScene().getWindow());
        if (destino == null) {
            return;
        }
        try {
            ExportadorCsv.exportar(tabla.getItems(), destino);
            int filas = tabla.getItems().size();
            Alertas.info("Compras exportadas", (filas == 1 ? "Se ha guardado " : "Se han guardado ")
                    + Formato.cantidad(filas, "compra", "compras") + " en " + destino.getAbsolutePath());
        } catch (IOException e) {
            Alertas.error("No se ha podido exportar", "No se ha podido guardar el archivo. "
                    + "Comprueba que no está abierto en Excel y que tienes permiso en esa carpeta.", e);
        }
    }
}
