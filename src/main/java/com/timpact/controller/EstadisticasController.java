package com.timpact.controller;

import com.timpact.dao.CategoriaDAO;
import com.timpact.dao.CompraDAO;
import com.timpact.dao.PerfilDAO;
import com.timpact.model.Categoria;
import com.timpact.model.EstadoCompra;
import com.timpact.model.PerfilLaboral;
import com.timpact.model.Valoraciones;
import com.timpact.services.AprendizajeService;
import com.timpact.services.CategoriasGraficoService.Porcion;
import com.timpact.services.CategoriasGraficoService;
import com.timpact.services.DescubrimientoService.Conclusion;
import com.timpact.services.DescubrimientoService.Tono;
import com.timpact.services.DescubrimientoService.Trozo;
import com.timpact.services.DescubrimientoService;
import com.timpact.services.HorasPorMesService.Diferencia;
import com.timpact.services.HorasPorMesService.Mes;
import com.timpact.services.HorasPorMesService;
import com.timpact.services.ReflexionService;
import com.timpact.services.ValoracionService;
import com.timpact.util.Alertas;
import com.timpact.util.Formato;
import com.timpact.util.Iconos;
import com.timpact.util.Pantalla;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javafx.beans.InvalidationListener;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.scene.text.TextFlow;

/**
 * Pantalla Estadísticas: indicadores, balance y gráficos del tiempo gastado y recuperado.
 *
 * @author Irene Guerrero Recio
 */
public class EstadisticasController {

    // Colores del gráfico circular: clases .serie-1 a .serie-6 de base.css, por orden de horas, que
    // reparte CategoriasGraficoService (con más de 6 categorías, la sexta porción es «Otras», en gris)
    private static final double DONUT_TAMANO = 184;         // diámetro exterior
    private static final double DONUT_GROSOR = 34;          // ancho del anillo
    private static final double DONUT_RESALTE = 6;          // el sector bajo el ratón se ensancha 3 px por lado
    private static final PseudoClass RESALTADA = PseudoClass.getPseudoClass("resaltada");
    private static final String FLECHA_ABAJO = "M6 1.5v9M2.5 7L6 10.5L9.5 7";    // flechas de la tendencia (12 × 12)
    private static final double LADO_FLECHA = 12;
    private static final String FLECHA_ARRIBA = "M6 10.5v-9M2.5 5L6 1.5L9.5 5";
    // Ancho (con letra de 14 px) por debajo del cual cada fila de tarjetas se apila en una columna
    // Las columnas por mes, con sus etiquetas sin recortar, necesitan unos 790 px entre las dos tarjetas
    private static final double APILAR_GRAFICOS = 800;
    // «Por qué compras» (motivo, barra y horas sin recortar) necesita unos 306 px y ocupa el 29,4 %
    // (1,4 : 1 : 1): las tres tarjetas no caben en menos de unos 1040 px
    private static final double APILAR_APRENDIZAJE = 1060;
    private static final double BARRA_MINIMA = 0.08;        // un motivo con pocas horas sigue viéndose
    private static final double ALTO_COLUMNAS = 140;        // alto de la columna del mes con más horas
    private static final double BARRA_MINIMA_BALANCE = 0.02; // una barra del balance con horas nunca desaparece
    private static final double ALTO_COLUMNA_MINIMO = 4;    // ningún mes desaparece de la gráfica
    private static final double ANCHO_COLUMNA = 48;
    private static final double PARTE_COLUMNA_MES = 100.0 / HorasPorMesService.MESES;   // % del ancho de cada mes
    // Clase CSS de lo destacado en «Lo que destaca» según su significado
    private static final Map<Tono, String> CLASE_TONO = Map.of(
            Tono.GASTO, "trozo-gasto", Tono.RECUPERADO, "trozo-recuperado", Tono.MARCA, "trozo-marca");

    @FXML private VBox panelVacio, panelContenido;
    @FXML private VBox seccionDescubrimiento, conclusiones;   // la frase de «Lo que destaca»
    @FXML private Label lblBalanceRecuperadas, lblBalanceGastadas;
    @FXML private Label lblBalanceProgreso, lblRecuperadasDatos, lblGastadasDatos;
    @FXML private ProgressBar barraRecuperadas, barraGastadas, barraDescartes;
    @FXML private Label lblHorasMes, lblTendencia;
    @FXML private Label lblRecuperadas, lblRecuperadasTexto, lblTendenciaRecuperadas;
    @FXML private Label lblComprasMes, lblComprasTexto;
    // «Lo que aprendes»: cada tarjeta, sus datos y su estado vacío («Te faltan 2 compras…» y una barra corta)
    @FXML private VBox tarjetaDescartes, datosDescartes, vacioDescartes;
    @FXML private VBox tarjetaPorQue, datosPorQue, vacioPorQue;
    @FXML private VBox tarjetaValio, datosValio, vacioValio;
    @FXML private Label lblFaltanDescartes, lblFaltanPorQue, lblFaltanValio;
    @FXML private ProgressBar barraFaltanDescartes, barraFaltanPorQue, barraFaltanValio;
    @FXML private Label lblReflexion, lblPulsaCategoria, lblAlcanceCategorias;
    @FXML private FlowPane zonaDonut;      // gráfico + leyenda (la leyenda baja si falta sitio)
    @FXML private GridPane columnasMes;
    @FXML private Label lblFraseMeses;
    @FXML private GridPane filaGraficos, filaAprendizaje, barrasMotivo;
    @FXML private Label lblPorcentajeDescartes, lblDecisiones, lblFraseDescartes, lblFrasePorQue, lblMotivosDatos, lblPorQueVacio;
    @FXML private Label lblPorcentajeVolverias, lblVolveriasTexto, lblFraseValio;
    @FXML private Label lblPorcentajeNoVolverias, lblNoVolveriasTexto, lblValoradas;
    @FXML private ProgressBar barraVolverias, barraNoVolverias;

    private final CompraDAO compraDAO = new CompraDAO();
    private final CategoriaDAO categoriaDAO = new CategoriaDAO();
    private final PerfilDAO perfilDAO = new PerfilDAO();
    private final ReflexionService reflexion = new ReflexionService();
    private final AprendizajeService aprendizaje = new AprendizajeService();
    private final DescubrimientoService descubrimientos = new DescubrimientoService();
    private final HorasPorMesService horasPorMes = new HorasPorMesService();
    private final CategoriasGraficoService categoriasGrafico = new CategoriasGraficoService();
    private final ValoracionService valoracion = new ValoracionService();
    private final Random azar = new Random();
    private PerfilLaboral perfil;          // para decir los tiempos en días, semanas, meses o años

    /** Prepara la pantalla al cargar el FXML. */
    @FXML
    public void initialize() {
        // Con la ventana estrecha (portátil con escalado al 150 %), los paneles se apilan
        Pantalla.columnasAdaptables(filaGraficos, APILAR_GRAFICOS);
        Pantalla.columnasAdaptables(filaAprendizaje, APILAR_APRENDIZAJE);
        try {
            long gastados = compraDAO.minutosPorEstado(EstadoCompra.COMPRADA);
            long recuperados = compraDAO.minutosPorEstado(EstadoCompra.DESCARTADA);   // RN-08

            // Sin compras ni descartes -> estado vacío en lugar de gráficos en blanco
            boolean hayDatos = gastados > 0 || recuperados > 0;
            Pantalla.mostrar(panelVacio, !hayDatos);
            Pantalla.mostrar(panelContenido, hayDatos);
            if (!hayDatos) return;

            perfil = perfilDAO.obtener();
            YearMonth esteMes = YearMonth.now();
            long minutosMes = compraDAO.minutosDelMes(esteMes);
            Map<String, Double> porCategoria = compraDAO.horasPorCategoria();

            cargarBalance(recuperados, gastados, perfil);
            cargarIndicadores(esteMes, minutosMes, perfil);
            lblReflexion.setText(reflexion.elegir(azar));
            List<Mes> meses = horasPorMes.ultimosMeses(compraDAO.horasPorMes(), esteMes);
            mostrarDescubrimiento(porCategoria, recuperados, gastados);
            dibujarDonut(porCategoria, idsPorNombre());
            lblAlcanceCategorias.setText(categoriasGrafico.alcance(compraDAO.contarPorEstado(EstadoCompra.COMPRADA)));
            dibujarMeses(perfil, meses, compraDAO.horasPorMesYCategoria(meses.get(0).mes()));
            cargarAprendizaje();
        } catch (SQLException e) {
            Alertas.errorBD("No se han podido cargar las estadísticas", e);
        }
    }

    // Balance: tiempo conservado (descartados) frente a tiempo gastado (compras). La mayor ocupa toda la barra.
    // Las horas en grande y, si pasan de una jornada, su equivalencia debajo, en gris.
    private void cargarBalance(long recuperados, long gastados, PerfilLaboral perfil) {
        double mayor = Math.max(recuperados, gastados);
        Pantalla.tiempoDestacado(lblBalanceRecuperadas, recuperados, perfil);
        Pantalla.tiempoDestacado(lblBalanceGastadas, gastados, perfil);
        // escala real, pero una barra con horas nunca desaparece: como mínimo, un trozo que se vea
        barraRecuperadas.setProgress(recuperados == 0 ? 0 : Math.max(BARRA_MINIMA_BALANCE, recuperados / mayor));
        barraGastadas.setProgress(gastados == 0 ? 0 : Math.max(BARRA_MINIMA_BALANCE, gastados / mayor));

        // Una línea de datos bajo cada columna («de 9 deseos descartados», «de 10 compras») y, en positivo,
        // qué parte de lo gastado has recuperado (o que ya has recuperado más)
        try {
            lblRecuperadasDatos.setText("de " + Formato.cantidad(compraDAO.contarPorEstado(EstadoCompra.DESCARTADA),
                    "deseo descartado", "deseos descartados"));
            lblGastadasDatos.setText("de " + Formato.cantidad(compraDAO.contarPorEstado(EstadoCompra.COMPRADA),
                    "compra", "compras"));
        } catch (SQLException e) {
            Alertas.errorBD("No se han podido contar tus decisiones", e);
        }
        lblBalanceProgreso.setText(aprendizaje.fraseBalance(recuperados, gastados));
    }

    // La tarjeta del mes: tres columnas con la cifra del mes y una sola línea de apoyo cada una. Horas
    // gastadas (con la comparación con el mes anterior), horas recuperadas (deseos descartados este mes: al
    // descartar, la fecha del registro pasa a ser la de la decisión) y compras registradas. Sin
    // equivalencias ni euros: los totales están en el Balance y los euros del mes, en Compras
    private void cargarIndicadores(YearMonth esteMes, long minutosMes, PerfilLaboral perfil) throws SQLException {
        Pantalla.tiempoDestacado(lblHorasMes, minutosMes, perfil);       // y debajo «≈ 1,2 días de trabajo»

        Pantalla.tiempoDestacado(lblRecuperadas, compraDAO.minutosDescartadosDelMes(esteMes), perfil);
        int descartadosMes = compraDAO.descartadosDelMes(esteMes);
        lblRecuperadasTexto.setText(descartadosMes == 0 ? "Aún no has descartado ningún deseo este mes."
                : "de " + Formato.cantidad(descartadosMes, "deseo descartado", "deseos descartados"));

        lblComprasMes.setText(String.valueOf(compraDAO.comprasDelMes(esteMes)));
        lblComprasTexto.setText("de " + compraDAO.contarPorEstado(EstadoCompra.COMPRADA) + " en todo tu historial");

        // Comparación con el MISMO PERIODO del mes anterior: si hoy es día 10, se compara
        // del 1 al 10 de este mes con del 1 al 10 del mes pasado (un mes a medias contra
        // un mes completo saldría casi siempre a la baja). Lo favorable (menos gasto, más recuperado), en
        // verde; lo desfavorable, en naranja; con su flecha del mismo color (base.css). Sin datos o igual,
        // en gris y sin flecha. El rojo queda solo para borrar y para los errores
        YearMonth mesAnterior = esteMes.minusMonths(1);
        int dia = Math.min(LocalDate.now().getDayOfMonth(), mesAnterior.lengthOfMonth());   // 31 -> 30 en meses cortos
        long gastadoAntes = compraDAO.minutosEntre(mesAnterior.atDay(1), mesAnterior.atDay(dia));
        ponerTendencia(lblTendencia, horasPorMes.tendencia(minutosMes, gastadoAntes, false,
                "Sin compras en esos días del mes anterior para comparar"));
        long recuperadoAntes = compraDAO.minutosDescartadosEntre(mesAnterior.atDay(1), mesAnterior.atDay(dia));
        long recuperadoAhora = compraDAO.minutosDescartadosEntre(esteMes.atDay(1), LocalDate.now());
        // la de lo recuperado, solo si hay algo que comparar; si no, su línea de siempre basta
        Pantalla.mostrar(lblTendenciaRecuperadas, recuperadoAntes > 0);
        if (recuperadoAntes > 0) {
            ponerTendencia(lblTendenciaRecuperadas, horasPorMes.tendencia(recuperadoAhora, recuperadoAntes, true, null));
        }
    }

    // La línea de la comparación en su color y con su flecha: verde si es favorable, naranja si no
    private void ponerTendencia(Label linea, HorasPorMesService.Tendencia t) {
        linea.getStyleClass().removeAll("tendencia-favorable", "tendencia-desfavorable");
        linea.setText(t.texto());
        linea.setGraphic(null);
        if (t.signo() == 0) return;
        linea.getStyleClass().add(t.favorable() ? "tendencia-favorable" : "tendencia-desfavorable");
        linea.setGraphic(flecha(t.signo() < 0 ? FLECHA_ABAJO : FLECHA_ARRIBA));
    }

    // Flecha SVG de la tendencia; su color sale del CSS (.tendencia-favorable / .tendencia-desfavorable)
    private static Group flecha(String trazo) {
        return Iconos.enCaja(trazo, LADO_FLECHA, "flecha-tendencia");
    }

    // Lo que destaca: una sola frase (DescubrimientoService.destacada). Por orden: la categoría con nombre
    // propio con más horas, el motivo con más horas, lo recuperado frente a lo gastado y, si no hay nada,
    // «Cuando registres compras, aquí verás lo que más destaca.»
    private void mostrarDescubrimiento(Map<String, Double> porCategoria, long recuperados, long gastados)
            throws SQLException {
        Conclusion principal = descubrimientos.destacada(porCategoria, compraDAO.minutosPorMotivo(), recuperados, gastados, perfil);
        conclusiones.getChildren().setAll(textoConDestacados(principal));
    }

    // La frase en 18 px y en el color de texto; sus cifras y nombres, en el color de su significado
    private TextFlow textoConDestacados(Conclusion conclusion) {
        TextFlow flujo = new TextFlow();
        flujo.getStyleClass().add("frase-descubrimiento");
        for (Trozo trozo : descubrimientos.trozos(conclusion)) {
            Text texto = new Text(trozo.texto());
            texto.getStyleClass().add("descubrimiento-trozo");
            if (trozo.destacado()) texto.getStyleClass().add(CLASE_TONO.get(conclusion.tono()));
            flujo.getChildren().add(texto);
        }
        return flujo;
    }

    // «Lo que aprendes de tus compras»: tres tarjetas, cada una con su estado vacío si faltan datos
    private void cargarAprendizaje() throws SQLException {
        int compradas = compraDAO.contarPorEstado(EstadoCompra.COMPRADA);
        cargarDescartes(compradas);
        cargarPorQue(compradas);
        cargarValio();
    }

    // Métrica principal: qué parte de tus decisiones son descartes
    private void cargarDescartes(int compradas) throws SQLException {
        int descartadas = compraDAO.contarPorEstado(EstadoCompra.DESCARTADA);
        Integer descartes = aprendizaje.porcentajeDescartados(compradas, descartadas);
        if (descartes != null) {
            lblPorcentajeDescartes.setText(descartes + " %");
            barraDescartes.setProgress(descartes / 100.0);
            lblDecisiones.setText("de " + Formato.cantidad(compradas + descartadas, "decisión", "decisiones") + ": "
                    + Formato.cantidad(descartadas, "descartada", "descartadas") + " y "
                    + Formato.cantidad(compradas, "comprada", "compradas"));
            lblFraseDescartes.setText(aprendizaje.fraseDescartes(descartes, azar));
        }
        estadoTarjeta(tarjetaDescartes, datosDescartes, vacioDescartes, descartes != null, compradas + descartadas,
                lblFaltanDescartes, barraFaltanDescartes, "decisión", "decisiones");
    }

    // Por qué compras: horas por motivo y una frase sobre el que más horas se lleva
    private void cargarPorQue(int compradas) throws SQLException {
        Map<String, Long> porMotivo = compraDAO.minutosPorMotivo();
        int conMotivo = compraDAO.comprasConMotivo();
        boolean hayMotivos = aprendizaje.hayMotivosSuficientes(conMotivo);
        barrasMotivo.getChildren().clear();
        if (hayMotivos) {
            dibujarBarrasMotivo(porMotivo);
            lblMotivosDatos.setText(Formato.cantidad(conMotivo, "compra con motivo", "compras con motivo")
                    + " y " + (compradas - conMotivo) + " sin indicar");
            lblFrasePorQue.setText(fraseMotivos(porMotivo));
        }
        estadoTarjeta(tarjetaPorQue, datosPorQue, vacioPorQue, hayMotivos, conMotivo,
                lblFaltanPorQue, barraFaltanPorQue, "compra con motivo", "compras con motivo");
    }

    // ¿Valió la pena?: de las compras valoradas, las que volverías a hacer y las que no (suman 100 %)
    private void cargarValio() throws SQLException {
        Map<String, Valoraciones> valoraciones = compraDAO.valoracionesPorMotivo();
        Valoraciones total = aprendizaje.total(valoraciones);
        int[] porcentajes = aprendizaje.porcentajesValoradas(total);
        if (porcentajes != null) {
            PerfilLaboral perfil = perfilDAO.obtener();
            lblPorcentajeVolverias.setText(porcentajes[0] + " %");
            lblPorcentajeNoVolverias.setText(porcentajes[1] + " %");
            barraVolverias.setProgress(porcentajes[0] / 100.0);
            barraNoVolverias.setProgress(porcentajes[1] / 100.0);
            lblVolveriasTexto.setText(comprasYTiempo(total.si(), total.minutosSi(), perfil));
            lblNoVolveriasTexto.setText(comprasYTiempo(total.no(), total.minutosNo(), perfil));
            // las mismas «sin valorar» que cuenta el aviso de Compras: las de 7 días o más
            int sinValorar = compraDAO.comprasSinValorar(valoracion.hasta(LocalDate.now()));
            lblValoradas.setText(Formato.cantidad(total.total(), "compra valorada", "compras valoradas")
                    + " y " + sinValorar + " sin valorar");
            lblFraseValio.setText(aprendizaje.fraseValio(total, perfil));
        }
        estadoTarjeta(tarjetaValio, datosValio, vacioValio, porcentajes != null, total.total(),
                lblFaltanValio, barraFaltanValio, "compra valorada", "compras valoradas");
    }

    // Una tarjeta de «Lo que aprendes» con datos o en su estado vacío: apagada (.tarjeta-vacia), con
    // «Te faltan 2 compras con motivo para ver esto.» y una barra corta con lo que ya tienes. La fila
    // reserva el alto mínimo común (.fila-aprendizaje), así que cambiar de estado no mueve la página
    private void estadoTarjeta(VBox tarjeta, VBox datos, VBox vacio, boolean hayDatos, int tienes,
                               Label faltan, ProgressBar barra, String singular, String plural) {
        Pantalla.mostrar(datos, hayDatos);
        Pantalla.mostrar(vacio, !hayDatos);
        tarjeta.getStyleClass().remove("tarjeta-vacia");
        if (hayDatos) return;
        tarjeta.getStyleClass().add("tarjeta-vacia");
        faltan.setText(aprendizaje.textoFaltan(tienes, singular, plural));
        barra.setProgress(aprendizaje.progresoHastaElMinimo(tienes));
    }

    // «3 compras · ≈ 1,2 semanas de trabajo»: el tiempo, en días, semanas, meses o años (nunca en horas), la
    // misma unidad que la frase final de la tarjeta (sin tiempo, solo las compras)
    private static String comprasYTiempo(int compras, long minutos, PerfilLaboral perfil) {
        String cuantas = Formato.cantidad(compras, "compra", "compras");
        if (minutos <= 0) return cuantas;
        String tiempo = Formato.enDiasOMas(minutos, perfil);
        return cuantas + " · " + (tiempo == null ? Formato.tiempo(minutos) : tiempo);
    }

    // Frase sobre el motivo con más horas (null si aún no hay compras con motivo suficientes)
    private String fraseMotivos(Map<String, Long> porMotivo) throws SQLException {
        String principal = aprendizaje.motivoPrincipal(porMotivo);
        if (principal == null || !aprendizaje.hayMotivosSuficientes(compraDAO.comprasConMotivo())) return null;
        long total = porMotivo.values().stream().mapToLong(Long::longValue).sum();
        long minutos = porMotivo.get(principal);
        return aprendizaje.frasePorQue(principal, minutos, (int) Math.round(minutos * 100.0 / total), perfil, azar);
    }

    // Una fila por motivo (como mucho 5 y el resto en «Otros»): su nombre, de ancho fijo y con «…» y su
    // ayuda si no cabe; la barra (la mayor, llena) y el tiempo con su porcentaje: «≈ 2,1 días · 42 %» desde
    // una jornada (con la cifra exacta en la ayuda) o «7 h 30 min · 12 %» por debajo
    private void dibujarBarrasMotivo(Map<String, Long> porMotivo) {
        List<AprendizajeService.FilaMotivo> filas = aprendizaje.filasMotivo(porMotivo);
        long mayor = filas.stream().mapToLong(AprendizajeService.FilaMotivo::minutos).max().orElse(1);
        int fila = 0;
        for (AprendizajeService.FilaMotivo f : filas) {
            Label motivo = new Label(f.nombre());
            motivo.getStyleClass().add("etiqueta-motivo");
            ayudaSiNoCabe(motivo);
            ProgressBar barra = new ProgressBar(Math.max(BARRA_MINIMA, (double) f.minutos() / mayor));
            barra.getStyleClass().add("barra-motivo");
            barra.setMaxWidth(Double.MAX_VALUE);
            Label horas = new Label(Formato.tiempoGrandeCorto(f.minutos(), perfil) + " · " + f.porcentaje() + " %");
            horas.getStyleClass().add("cifra-motivo");
            ayudaConLaCifraExacta(horas, f.minutos());
            horas.setMinWidth(Region.USE_PREF_SIZE);
            barrasMotivo.addRow(fila++, motivo, barra, horas);
        }
    }

    // Si el tiempo se enseña como equivalencia («≈ 2,1 días»), la cifra exacta va en su ayuda
    private void ayudaConLaCifraExacta(Label etiqueta, long minutos) {
        if (Formato.esTiempoGrande(minutos, perfil)) etiqueta.setTooltip(new Tooltip(Formato.tiempo(minutos)));
    }

    // Si el nombre no cabe en su ancho fijo, sale con «…» y entero en su ayuda al pasar el ratón
    private static void ayudaSiNoCabe(Label etiqueta) {
        Tooltip ayuda = new Tooltip(etiqueta.getText());
        etiqueta.widthProperty().addListener((obs, antes, ancho) -> {
            boolean cortado = ancho.doubleValue() > 0 && etiqueta.prefWidth(-1) > ancho.doubleValue() + 0.5;
            etiqueta.setTooltip(cortado ? ayuda : null);
        });
    }

    // Gráfico circular tipo «donut»: un arco por categoría, empezando arriba y en el sentido del reloj
    private void dibujarDonut(Map<String, Double> porCategoria, Map<String, Integer> ids) {
        zonaDonut.getChildren().clear();
        double total = porCategoria.values().stream().mapToDouble(Double::doubleValue).sum();
        Pantalla.mostrar(lblPulsaCategoria, false);
        if (total == 0) {
            Label nada = new Label("Aún no hay compras registradas.");
            nada.getStyleClass().add("explicacion");
            zonaDonut.getChildren().add(nada);
            return;
        }

        Pane anillo = deTamanoFijo(new Pane());   // si un sector se ensancha, el anillo no se mueve
        VBox leyenda = new VBox();
        leyenda.getStyleClass().add("leyenda");

        // Hasta 6 sectores (las más pequeñas, juntas en «Otras») con un color por orden: así dos sectores
        // seguidos siempre se distinguen (CategoriasGraficoService)
        double angulo = 90;                                     // 90° = arriba (JavaFX mide desde la derecha)
        for (Porcion porcion : categoriasGrafico.porciones(porCategoria)) {
            String serie = "serie-" + porcion.serie();
            double grados = porcion.horas() / total * 360;
            Arc tramo = arco(angulo, grados, serie);
            anillo.getChildren().add(tramo);
            angulo -= grados;

            // «Otras» junta varias categorías pequeñas: no se puede filtrar por ella
            Integer id = porcion.otras() ? null : ids.get(porcion.nombre());
            long minutos = Math.round(porcion.horas() * 60);
            HBox fila = filaLeyenda(serie, porcion.nombre(),
                    categoriasGrafico.cifraLeyenda(porcion, Formato.tiempoGrandeCorto(minutos, perfil)), id != null);
            ayudaConLaCifraExacta((Label) fila.lookup(".leyenda-cifra"), minutos);
            leyenda.getChildren().add(fila);
            if (id != null) {
                hacerPulsable(tramo, fila, porcion.nombre(), id);
                Pantalla.mostrar(lblPulsaCategoria, true);
            }
        }

        zonaDonut.getChildren().addAll(deTamanoFijo(new StackPane(anillo, centroDonut(total))), leyenda);
    }

    // El donut mide siempre DONUT_TAMANO de lado
    private static <T extends Region> T deTamanoFijo(T zona) {
        zona.setMinSize(DONUT_TAMANO, DONUT_TAMANO);
        zona.setPrefSize(DONUT_TAMANO, DONUT_TAMANO);
        zona.setMaxSize(DONUT_TAMANO, DONUT_TAMANO);
        return zona;
    }

    // Una fila de la leyenda: color, nombre, horas con su % («27 h · 58 %») y «›». Si no se puede pulsar
    // va sin flecha, pero con su hueco, para que las cifras sigan alineadas
    private static HBox filaLeyenda(String serie, String categoria, String textoCifra, boolean pulsable) {
        Region cuadrado = new Region();
        cuadrado.getStyleClass().addAll("leyenda-color", serie);
        Label nombre = new Label(categoria);
        Label cifra = new Label(textoCifra);
        cifra.getStyleClass().add("leyenda-cifra");
        Label flecha = new Label("›");
        flecha.getStyleClass().add("leyenda-flecha");
        flecha.setVisible(pulsable);
        sinRecortar(nombre, cifra, flecha);
        nombre.setMaxWidth(Double.MAX_VALUE);               // así las cifras quedan alineadas a la derecha
        HBox.setHgrow(nombre, Priority.ALWAYS);
        HBox fila = new HBox(cuadrado, nombre, cifra, flecha);
        fila.getStyleClass().add("leyenda-fila");
        return fila;
    }

    // Pulsar la categoría, en su sector o en su fila de la leyenda, abre Compras filtrada por ella.
    // Al pasar el ratón por uno de los dos se resaltan ambos: la fila con fondo suave y el sector, más ancho
    private static void hacerPulsable(Arc tramo, HBox fila, String categoria, int id) {
        InvalidationListener resaltar = obs -> {
            boolean encima = tramo.isHover() || fila.isHover();
            fila.pseudoClassStateChanged(RESALTADA, encima);
            tramo.setStrokeWidth(encima ? DONUT_GROSOR + DONUT_RESALTE : DONUT_GROSOR);
        };
        for (Node nodo : List.of(tramo, fila)) {
            nodo.getStyleClass().add("categoria-pulsable");
            nodo.setOnMouseClicked(clic -> MainController.abrirComprasDeCategoria(id));
            nodo.hoverProperty().addListener(resaltar);
            Tooltip.install(nodo, new Tooltip("Ver compras de " + categoria));
        }
    }

    // Un tramo del anillo. Los grados van en negativo para dibujarlo en el sentido del reloj
    private static Arc arco(double inicio, double grados, String serie) {
        double radio = (DONUT_TAMANO - DONUT_GROSOR) / 2;       // radio del centro del anillo
        Arc arco = new Arc(DONUT_TAMANO / 2, DONUT_TAMANO / 2, radio, radio, inicio, -grados);
        arco.setType(ArcType.OPEN);
        arco.getStyleClass().addAll("sector", serie);       // el color, del CSS
        arco.setStrokeWidth(DONUT_GROSOR);
        arco.setStrokeLineCap(StrokeLineCap.BUTT);
        return arco;
    }

    // Total de horas en el hueco del anillo
    private static VBox centroDonut(double total) {
        Label lblTotal = new Label(Formato.horas(total));
        lblTotal.getStyleClass().add("donut-total");
        Label lblNota = new Label("en total");
        lblNota.getStyleClass().add("donut-nota");
        VBox centro = new VBox(lblTotal, lblNota);
        centro.setAlignment(Pos.CENTER);
        return centro;
    }

    // Columnas verticales que parten de cero: encima, las horas; debajo, el mes, sus jornadas, la categoría
    // con más horas («Top: Ropa · 45 %») y, dentro de la misma columna, la diferencia con el mes anterior
    // («+10 h respecto a Sep»). El mes en curso, en lugar de diferencia, lleva «en curso» junto a su nombre
    private void dibujarMeses(PerfilLaboral perfil, List<Mes> meses, Map<String, Map<String, Double>> porMesYCategoria) {
        double maximo = meses.stream().mapToDouble(Mes::horas).max().orElse(0);
        columnasMes.getChildren().clear();
        columnasMes.getColumnConstraints().clear();
        for (int i = 0; i < meses.size(); i++) {
            Mes mes = meses.get(i);
            columnasMes.getColumnConstraints().add(columnaDeAncho(PARTE_COLUMNA_MES));
            // Debajo de cada columna, cuatro filas fijas, las mismas en todos los meses: (1) el mes, con «en
            // curso» a su lado si es el actual, (2) su equivalencia, (3) la categoría con más horas y (4) la
            // diferencia con el mes anterior. Cada fila es una fila del GridPane: si un mes no tiene ese dato,
            // su celda queda vacía y las de los demás meses siguen alineadas
            columnasMes.add(columna(mes, maximo), i, 0);
            columnasMes.add(nombreDelMes(mes), i, 1);
            // la unidad según el tamaño (nunca «≈ 0 jornadas»); un mes sin compras lo dice
            String equivalencia = mes.horas() == 0 ? "sin compras" : Formato.enTrabajoCorto(Math.round(mes.horas() * 60), perfil);
            if (equivalencia != null) columnasMes.add(etiqueta(equivalencia, "mes-detalle"), i, 2);
            // sin compras, sin Top; si el nombre de la categoría es largo, baja de línea dentro de su columna
            String top = horasPorMes.top(porMesYCategoria.get(mes.mes().toString()), mes.horas());
            if (top != null) columnasMes.add(etiquetaQueBaja(top, "mes-top"), i, 3);
            // solo con compras en los dos meses y si no son iguales
            Diferencia diferencia = i == 0 ? null : horasPorMes.diferencia(meses.get(i - 1), mes);
            if (diferencia != null) columnasMes.add(etiquetaQueBaja(diferencia.texto(), claseDiferencia(diferencia)), i, 4);
        }
        lblFraseMeses.setText(horasPorMes.frase(meses, perfil, azar));
    }

    // «Nov» en seminegrita y, si es el mes actual, « en curso» a su lado, en cursiva y gris: la cursiva marca
    // que el dato es provisional. Van en un mismo TextFlow centrado: si no caben en una línea, «en curso» baja
    // entera a la siguiente, pegada al mes (el espacio entre «en» y «curso» no se parte)
    private static TextFlow nombreDelMes(Mes mes) {
        Text nombre = new Text(mes.nombreCorto());
        nombre.getStyleClass().add("mes-nombre");
        TextFlow flujo = new TextFlow(nombre);
        flujo.getStyleClass().add("mes-nombre-flujo");
        flujo.setTextAlignment(TextAlignment.CENTER);
        if (mes.enCurso()) {
            Text enCurso = new Text(" en curso");
            enCurso.getStyleClass().add("mes-en-curso");
            flujo.getChildren().add(enCurso);
        }
        return flujo;
    }

    // Más horas que el mes anterior, en el naranja de gasto; menos, en verde (las iguales no se enseñan)
    private static String claseDiferencia(Diferencia diferencia) {
        return diferencia.signo() > 0 ? "diferencia-mas" : "diferencia-menos";
    }

    // Las horas encima y la columna, alta en proporción al mes con más horas
    private static VBox columna(Mes mes, double maximo) {
        Region barra = new Region();
        barra.getStyleClass().add("columna-mes");
        // Todas miden al menos 4 px, también un mes sin compras: así ninguna desaparece
        double alto = maximo == 0 ? ALTO_COLUMNA_MINIMO : Math.max(ALTO_COLUMNA_MINIMO, ALTO_COLUMNAS * mes.horas() / maximo);
        barra.setMinSize(ANCHO_COLUMNA, alto);
        barra.setPrefSize(ANCHO_COLUMNA, alto);
        barra.setMaxSize(ANCHO_COLUMNA, alto);
        VBox celda = new VBox(etiqueta(Formato.horas(mes.horas()), "mes-valor"), barra);
        celda.getStyleClass().addAll("celda-columna", "eje");
        return celda;
    }

    // «+15 h respecto a Sep» puede bajar de línea dentro de su columna en vez de ensanchar la gráfica
    private static Label etiquetaQueBaja(String texto, String clase) {
        Label etiqueta = new Label(texto);
        etiqueta.getStyleClass().add(clase);
        etiqueta.setWrapText(true);
        etiqueta.setTextAlignment(TextAlignment.CENTER);
        etiqueta.setMinHeight(Region.USE_PREF_SIZE);
        return etiqueta;
    }

    private static ColumnConstraints columnaDeAncho(double porcentaje) {
        ColumnConstraints columna = new ColumnConstraints();
        columna.setPercentWidth(porcentaje);
        columna.setHalignment(HPos.CENTER);
        return columna;
    }

    private static Label etiqueta(String texto, String clase) {
        Label etiqueta = new Label(texto);
        etiqueta.getStyleClass().add(clase);
        etiqueta.setMinWidth(Region.USE_PREF_SIZE);
        return etiqueta;
    }

    @FXML
    private void onIrCalculadora() {
        MainController.navegar("calculadora.fxml");
    }

    // nombre -> id de cada categoría (los nombres no se repiten: UNIQUE en la BD)
    private Map<String, Integer> idsPorNombre() throws SQLException {
        Map<String, Integer> ids = new HashMap<>();
        for (Categoria categoria : categoriaDAO.listar()) {
            ids.put(categoria.getNombre(), categoria.getId());
        }
        return ids;
    }

    // Que estas etiquetas nunca se corten con «…»: si falta sitio, se encoge la barra o el hueco
    private static void sinRecortar(Label... etiquetas) {
        for (Label etiqueta : etiquetas) {
            etiqueta.setMinWidth(Region.USE_PREF_SIZE);
        }
    }
}
