package com.timpact.controller;

import com.timpact.dao.CompraDAO;
import com.timpact.dao.PerfilDAO;
import com.timpact.model.Compra;
import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import com.timpact.services.DeseosService;
import com.timpact.services.EquivalenciasService;
import com.timpact.services.ResumenService;
import com.timpact.util.Alertas;
import com.timpact.util.Animacion;
import com.timpact.util.Aviso;
import com.timpact.util.Formato;
import com.timpact.util.Iconos;
import com.timpact.util.Hitos;
import com.timpact.util.Pantalla;
import com.timpact.util.Tablas;
import com.timpact.util.Tema;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;
import javafx.fxml.FXML;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;

/**
 * Pantalla Deseos: lista de deseos con la pausa de reflexión y las horas recuperadas.
 *
 * @author Irene Guerrero Recio
 */
public class DeseosController {

    private static final int MAX_DESCARTADOS = 3;           // cuántos se ven en «Descartados recientemente»
    private static final double TAMANO_ICONO_ESTADO = 12;
    private static final double ANCHO_AYUDA_PAUSA = 360;   // la ayuda del (i) de la pausa, en líneas cómodas
    private static final double MARGEN_CELDA = 16;          // margen interior de una celda: 8 px a cada lado (base.css)
    private static final String ICONO_CHECK = "M3 6.2l2 2 4-4.4";
    private static final String ICONO_RELOJ = "M2.5 6a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0-7 0M6 4v2l1.3 0.9";

    @FXML private Label lblRecuperadas, lblRecuperadasDias, lblRecuperadoFrase, lblFrase, lblPausaTitulo, lblPausaExplicacion;
    @FXML private VBox cajaRecuperado, recuperadoVacio;
    @FXML private Label lblTotalTexto, lblTotalEuros, lblTotalTiempo, lblCompreTexto, lblDescartarTexto;
    @FXML private VBox panelVacio, panelContenido;
    @FXML private TableView<Compra> tabla;
    @FXML private TableColumn<Compra, String> colNombre, colCategoria;
    @FXML private TableColumn<Compra, Double> colPrecio;
    @FXML private TableColumn<Compra, Long> colTiempo;
    @FXML private TableColumn<Compra, LocalDateTime> colDecision;
    @FXML private TableColumn<Compra, Void> colEliminar;
    @FXML private Button btnComprado, btnDescartar;
    @FXML private HBox listaDescartados, notaPausa;
    @FXML private VBox panelDescartados, decisionComprar, decisionDescartar;
    @FXML private Hyperlink enlacePausa;

    private static final Tooltip AYUDA_SIN_SELECCION = new Tooltip("Selecciona un deseo");
    private static final String TITULO_PAUSA = "Cada deseo tiene " + DeseosService.HORAS_PAUSA + " horas para pensarlo con calma.";
    private static final String EXPLICACION_PAUSA = "Cuando termine, el deseo aparecerá como «Listo para decidir». "
            + "La pausa es solo una sugerencia: si ya lo tienes claro, puedes decidir antes.";
    // El (i) de información, el mismo trazo que el botón de Perfil, a 13 px

    private final CompraDAO compraDAO = new CompraDAO();
    private final PerfilDAO perfilDAO = new PerfilDAO();
    private final DeseosService deseosService = new DeseosService();
    private final ResumenService resumen = new ResumenService();
    private final EquivalenciasService equivalencias = new EquivalenciasService();
    private final Random azar = new Random();
    private long recuperadasVistas = -1;       // lo que enseñaba «Has recuperado» (para que suba al descartar)

    /** Prepara la pantalla al cargar el FXML. */
    @FXML
    public void initialize() {
        configurarTabla();
        // Los botones dicen sobre qué deseo actúan; sin fila seleccionada, desactivados
        tabla.getSelectionModel().selectedItemProperty().addListener((obs, antes, ahora) -> actualizarBotones(ahora));
        actualizarBotones(null);
        // Atajos de la tabla: Esc quita la selección (y los botones se desactivan)
        tabla.addEventHandler(KeyEvent.KEY_PRESSED, tecla -> {
            if (tecla.getCode() == KeyCode.ESCAPE) {
                tabla.getSelectionModel().clearSelection();
                tecla.consume();
            }
        });
        // La cuenta atrás de la pausa avanza mientras la pantalla está abierta
        Pantalla.cadaMinuto(tabla, tabla::refresh);

        lblPausaTitulo.setText(TITULO_PAUSA);
        lblPausaExplicacion.setText(EXPLICACION_PAUSA);
        prepararNotaPausa();
        cargarDatos();
    }

    // «Lo compré: Teclado mecánico» y «Descartar: Teclado mecánico · +13 h 44 min»; el nombre completo,
    // en la ayuda. Sin deseo elegido, desactivados y con «Selecciona un deseo» en su caja
    private void actualizarBotones(Compra deseo) {
        boolean sinSeleccion = deseo == null;
        btnComprado.setDisable(sinSeleccion);
        btnDescartar.setDisable(sinSeleccion);
        btnComprado.setText(deseosService.textoComprado(sinSeleccion ? null : deseo.getNombre()));
        btnDescartar.setText(deseosService.textoDescartar(sinSeleccion ? null : deseo.getNombre(),
                sinSeleccion ? 0 : deseo.getMinutosTrabajo()));
        btnComprado.setTooltip(sinSeleccion ? null : ayudaBoton("Lo compré: " + deseo.getNombre(), lblCompreTexto));
        btnDescartar.setTooltip(sinSeleccion ? null : ayudaBoton("Descartar: " + deseo.getNombre(), lblDescartarTexto));
        for (VBox caja : List.of(decisionComprar, decisionDescartar)) {
            Tooltip.uninstall(caja, AYUDA_SIN_SELECCION);
            if (sinSeleccion) Tooltip.install(caja, AYUDA_SIN_SELECCION);
        }
    }

    // La ayuda de un botón: el nombre completo del deseo y, cuando la ayuda de debajo ya no se ve (después
    // de la primera decisión), también ese texto
    private static Tooltip ayudaBoton(String accion, Label ayuda) {
        return new Tooltip(ayuda.isVisible() ? accion : accion + "\n" + ayuda.getText());
    }

    private void configurarTabla() {
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colCategoria.setCellValueFactory(new PropertyValueFactory<>("nombreCategoria"));
        // Precio y tiempo ordenan por su número y van a la derecha; se abre por la pausa: primero los que
        // menos tiempo de pausa les queda (los que se añadieron antes)
        Tablas.columnaEuros(colPrecio);
        Tablas.columnaTiempo(colTiempo);
        colDecision.setCellValueFactory(new PropertyValueFactory<>("creadoEn"));
        Tablas.textoConAyuda(colNombre);
        Tablas.filasConMotivo(tabla);
        colDecision.setCellFactory(columna -> new TableCell<>() {
            @Override protected void updateItem(LocalDateTime creadoEn, boolean vacia) {
                super.updateItem(creadoEn, vacia);
                setText(null);
                setGraphic(vacia || creadoEn == null ? null : estadoDecision(creadoEn));
            }
        });
        Tablas.columnaEliminar(colEliminar, this::eliminar);
        Tablas.ordenarPor(tabla, colDecision, TableColumn.SortType.ASCENDING);
        List<TableColumn<Compra, ?>> columnas = List.of(colNombre, colCategoria, colPrecio, colTiempo, colDecision);
        Tablas.anchosColumnas(tabla, columnas, 0.24, 0.14, 0.12, 0.20, 0.30);
        // Fila de totales: el texto ocupa lo que Producto + Categoría (si se ve); euros bajo Precio y horas
        // bajo Tiempo, con el hueco de las columnas sin total para que su equivalencia quepa entera
        Tablas.alinearConColumnas(lblTotalTexto, List.of(colNombre, colCategoria));
        Tablas.alinearConColumnas(lblTotalEuros, List.of(colPrecio));
        Tablas.alinearConColumnas(lblTotalTiempo, List.of(colTiempo, colDecision, colEliminar));

        // Si no cabe todo, se oculta Categoría, la menos importante aquí: el estado del deseo y la «×» se ven siempre
        Tablas.ocultarSiNoCabe(tabla, columnas, colCategoria);
    }

    private void cargarDatos() {
        try {
            cargarRecuperadas();
            cargarTabla();
            cargarDescartados();
            boolean primeraVez = deseosService.mostrarAyudasDeDecision(
                    compraDAO.contarPorEstado(EstadoCompra.COMPRADA), compraDAO.contarPorEstado(EstadoCompra.DESCARTADA));
            Pantalla.ayudaPrimeraVez(lblCompreTexto, btnComprado, primeraVez);
            Pantalla.ayudaPrimeraVez(lblDescartarTexto, btnDescartar, primeraVez);
            actualizarBotones(tabla.getSelectionModel().getSelectedItem());   // con el nombre del deseo en la ayuda
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido cargar la lista de deseos", e);
        }
    }

    // RN-08: las horas recuperadas son la suma de los deseos DESCARTADOS. Con horas, la caja con las
    // horas, su equivalencia en días y lo que da de sí ese tiempo; sin descartes, el estado vacío
    private void cargarRecuperadas() throws SQLException {
        long recuperados = compraDAO.minutosPorEstado(EstadoCompra.DESCARTADA);
        // solo visibilidad (las dos siguen ocupando su sitio en el StackPane): así no salta la página
        cajaRecuperado.setVisible(recuperados > 0);
        recuperadoVacio.setVisible(recuperados == 0);
        if (recuperados == 0) {
            recuperadasVistas = 0;
            return;
        }
        // Al descartar, la cifra sube desde lo que enseñaba
        long desde = recuperadasVistas >= 0 && recuperadasVistas < recuperados ? recuperadasVistas : recuperados;
        Animacion.contar(lblRecuperadas, desde, recuperados, Formato::tiempo);
        recuperadasVistas = recuperados;
        PerfilLaboral perfil = perfilDAO.obtener();
        String enTrabajo = Formato.enTrabajo(recuperados, perfil);
        lblRecuperadasDias.setText(enTrabajo);
        Pantalla.mostrar(lblRecuperadasDias, enTrabajo != null);
        // A la derecha, en qué se convierte ese tiempo: «7 tardes libres enteras. De esas sin planes...»
        lblRecuperadoFrase.setText(equivalencias.elegir(recuperados, perfil, azar).frase());
    }

    private void cargarTabla() throws SQLException {
        List<Compra> deseos = compraDAO.listarDeseos();
        Tablas.ponerFilas(tabla, deseos);
        Tablas.ajustarAltura(tabla, deseos.size());
        lblTotalTexto.setText("Total de " + Formato.cantidad(deseos.size(), "deseo", "deseos"));
        lblTotalEuros.setText(Formato.euros(resumen.totalEuros(deseos)));
        Pantalla.totalDestacado(lblTotalTiempo, resumen.totalMinutos(deseos), perfilDAO.obtener());
        Pantalla.mostrar(panelVacio, deseos.isEmpty());
        Pantalla.mostrar(panelContenido, !deseos.isEmpty());
        if (!deseos.isEmpty()) {
            tabla.getSelectionModel().selectFirst();
        }
    }

    private void cargarDescartados() throws SQLException {
        List<Compra> descartados = compraDAO.recientes(EstadoCompra.DESCARTADA, MAX_DESCARTADOS);
        if (!descartados.isEmpty()) {          // la frase puede nombrar el último descarte (el primero de la lista)
            lblFrase.setText(deseosService.fraseDescartados(descartados.get(0),
                    compraDAO.minutosPorEstado(EstadoCompra.DESCARTADA), perfilDAO.obtener(), azar));
        }
        listaDescartados.getChildren().clear();
        for (Compra deseo : descartados) {
            Label nombre = new Label(deseo.getNombre());
            Label cifra = new Label(Formato.tiempo(deseo.getMinutosTrabajo()) + " recuperadas");
            cifra.getStyleClass().add("descartado-cifra");
            nombre.setWrapText(true);          // con la ventana estrecha bajan de línea en vez de salirse
            cifra.setWrapText(true);
            VBox item = new VBox(nombre, cifra);
            item.getStyleClass().add("descartado");
            listaDescartados.getChildren().add(item);
        }
        Pantalla.mostrar(panelDescartados, !descartados.isEmpty());
    }

    // Columna «Momento de decisión»: listo, o en pausa con lo que falta
    private Node estadoDecision(LocalDateTime creadoEn) {
        LocalDateTime ahora = LocalDateTime.now();
        boolean listo = deseosService.estaListo(creadoEn, ahora);
        String texto = listo ? "Listo para decidir"
                             : "En pausa, " + deseosService.textoRestante(deseosService.minutosRestantes(creadoEn, ahora));

        SVGPath icono = new SVGPath();
        icono.setContent(listo ? ICONO_CHECK : ICONO_RELOJ);
        icono.getStyleClass().add("icono");
        Rectangle caja = new Rectangle(TAMANO_ICONO_ESTADO, TAMANO_ICONO_ESTADO, Color.TRANSPARENT);
        StackPane circulo = new StackPane(new Group(caja, icono));
        circulo.getStyleClass().add("estado-circulo");

        HBox estado = new HBox(circulo, new Label(texto));
        estado.getStyleClass().addAll("estado-deseo", listo ? "estado-listo" : "estado-pausa");
        if (listo) {
            estado.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);   // la píldora mide lo que su texto, no toda la celda
            return estado;
        }
        // En pausa: debajo, una barra con lo que ya ha pasado de las 72 horas (se actualiza cada minuto),
        // a todo el ancho de la celda: una celda de tabla dibuja su contenido a su ancho preferido
        ProgressBar barra = new ProgressBar(deseosService.progresoPausa(creadoEn, ahora));
        barra.getStyleClass().add("barra-pausa");
        barra.setMaxWidth(Double.MAX_VALUE);
        VBox celda = new VBox(estado, barra);
        celda.getStyleClass().add("pausa-celda");
        celda.prefWidthProperty().bind(colDecision.widthProperty().subtract(MARGEN_CELDA));
        return celda;
    }

    // La nota de las 72 horas: completa la primera vez que se abre Deseos; después, oculta, con el icono (i)
    // junto a «Momento de decisión» (su ayuda dice lo mismo) y el enlace «Cómo funciona la pausa»
    private void prepararNotaPausa() {
        boolean completa = deseosService.mostrarNotaPausa(Tema.preferencias().get(DeseosService.CLAVE_NOTA_PAUSA_VISTA, null));
        if (completa) Tema.preferencias().put(DeseosService.CLAVE_NOTA_PAUSA_VISTA, LocalDate.now().toString());
        Pantalla.mostrar(notaPausa, completa);
        Pantalla.mostrar(enlacePausa, !completa);

        // El mismo icono (i) que en Perfil, en la cabecera y delante de «Cómo funciona la pausa»
        Group informacion = Iconos.informacion();
        informacion.getStyleClass().add("info-columna");
        enlacePausa.setGraphic(Iconos.informacion());
        Tooltip ayuda = new Tooltip(TITULO_PAUSA + " " + EXPLICACION_PAUSA);
        ayuda.setWrapText(true);
        ayuda.setMaxWidth(ANCHO_AYUDA_PAUSA);
        Tooltip.install(informacion, ayuda);
        informacion.setAccessibleText(TITULO_PAUSA + " " + EXPLICACION_PAUSA);
        colDecision.setGraphic(informacion);
    }

    // «Cómo funciona la pausa»: vuelve a enseñar la nota completa, siempre que se quiera
    @FXML
    private void onVerNotaPausa() {
        Pantalla.mostrar(notaPausa, true);
        Pantalla.mostrar(enlacePausa, false);
    }

    @FXML
    private void onLoCompre() {
        Compra compra = tabla.getSelectionModel().getSelectedItem();      // el botón solo se activa con una fila elegida

        // Si aún está en pausa se avisa, pero la decisión es del usuario (aviso, no bloqueo)
        if (!deseosService.estaListo(compra.getCreadoEn(), LocalDateTime.now())) {
            LocalDateTime ahora = LocalDateTime.now();
            boolean comprarYa = Alertas.preguntarConEspera(
                    deseosService.tituloCompraAntesDeTiempo(compra.getNombre(), Duration.between(compra.getCreadoEn(), ahora).toMinutes()),
                    deseosService.textoCompraAntesDeTiempo(deseosService.minutosRestantes(compra.getCreadoEn(), ahora)),
                    "Comprarlo ya", "Esperar");
            if (!comprarYa) return;
        }
        // RN-06: un deseo solo puede pasar a COMPRADA o DESCARTADA
        cambiarEstado(compra, EstadoCompra.COMPRADA, "Deseo comprado: está en tu historial.", null);
    }

    @FXML
    private void onDescartar() {
        Compra compra = tabla.getSelectionModel().getSelectedItem();
        try {
            String aviso = "Deseo descartado: +" + Formato.tiempo(compra.getMinutosTrabajo()) + " recuperadas.";
            String detalle = equivalencias.queSigueSiendoTuyaFrase(equivalencias.elegir(compra.getMinutosTrabajo(), perfilDAO.obtener(), azar));
            cambiarEstado(compra, EstadoCompra.DESCARTADA, aviso, detalle);
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido leer tu perfil", e);
        }
    }

    // Lo usa la «×» de cada fila (con confirmación, RN-09)
    private void eliminar(Compra compra) {
        if (!Alertas.confirmar("¿Eliminar «" + compra.getNombre() + "»?",
                "Se eliminará de tu lista de deseos y no sumará horas recuperadas. No se puede deshacer.",
                "Eliminar", true)) {   // RN-09
            return;
        }
        try {
            compraDAO.eliminar(compra.getId());
            despuesDeCambiar("Deseo eliminado.", null, false);
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido eliminar", e);
        }
    }

    @FXML
    private void onIrCalculadora() {
        MainController.navegar("calculadora.fxml");
    }

    private void cambiarEstado(Compra compra, EstadoCompra nuevo, String aviso, String detalle) {
        try {
            compraDAO.cambiarEstado(compra.getId(), nuevo);
            despuesDeCambiar(aviso, detalle, nuevo == EstadoCompra.DESCARTADA);
        } catch (SQLException e) {
            Alertas.errorBD("No se ha podido actualizar", e);
        }
    }

    // Tras comprar, descartar o eliminar: se recarga la pantalla y el menú cuenta un deseo menos. El aviso
    // es breve y va a la bandeja, debajo del subtítulo. Si se ha llegado a un hito, el hito va primero y el
    // aviso debajo, en el mismo aviso
    private void despuesDeCambiar(String aviso, String detalle, boolean recuperado) {
        cargarDatos();
        MainController.actualizarDeseosListos();
        String hito = null;
        try {
            hito = Hitos.nuevoHito(compraDAO.minutosPorEstado(EstadoCompra.DESCARTADA), perfilDAO.obtener());
        } catch (SQLException e) {
            Alertas.errorBD("No se han podido leer tus horas recuperadas", e);
        }
        if (hito != null) Aviso.hito(hito, aviso, recuperado);
        else if (recuperado) Aviso.recuperado(aviso, detalle);
        else if (detalle != null) Aviso.exito(aviso, detalle);
        else Aviso.exito(aviso);
    }

}
