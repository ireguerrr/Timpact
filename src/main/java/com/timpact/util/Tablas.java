package com.timpact.util;

import com.timpact.model.Compra;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;

/**
 * Las tablas de Compras y Deseos: alto según sus filas, anchos de columna que no cortan textos,
 * fila de totales alineada con sus columnas y la columna de la «×» para eliminar.
 *
 * @author Irene Guerrero Recio
 */
public class Tablas {

    /** Ancho fijo de la columna con la «×» de eliminar. */
    public static final double ANCHO_COLUMNA_ELIMINAR = 46;
    /** Ancho reservado para la barra de desplazamiento vertical de una tabla. */
    public static final double ANCHO_BARRA_TABLA = 14;

    // Medidas de las tablas: las mismas que fixedCellSize en los FXML y -fx-size en base.css
    // Cabecera y filas en em, como en base.css (-fx-size y -fx-cell-size): 37 y 38 px con la letra de 14,
    // la más pequeña, y más altas con una letra mayor
    private static final double ALTO_CABECERA_EM = 37 / 14.0;
    private static final double ALTO_FILA_EM = 38 / 14.0;
    private static final double BORDE_TABLA = 2;
    /**
     * Número máximo de filas visibles de las tablas de Compras y Deseos (el mismo en las dos).
     * Con más filas aparece la barra de desplazamiento de la tabla.
     */
    public static final int MAX_FILAS_TABLA = 10;

    private static final String MINIMO_DISENO = "minimoDiseno";      // minWidth del FXML, a 14 px

    private Tablas() {
    }

    /**
     * Oculta {@code ocultable} cuando la tabla es demasiado estrecha para todas sus columnas: así el
     * resto se ve entero, sin barra horizontal. Los mínimos se leen en cada cambio porque crecen con la letra.
     */
    public static void ocultarSiNoCabe(TableView<Compra> tabla, List<TableColumn<Compra, ?>> columnas,
                                       TableColumn<Compra, ?> ocultable) {
        tabla.widthProperty().addListener((obs, antes, ahora) -> {
            double minimos = columnas.stream().mapToDouble(TableColumn::getMinWidth).sum();
            ocultable.setVisible(ahora.doubleValue() >= minimos + ANCHO_COLUMNA_ELIMINAR + ANCHO_BARRA_TABLA + BORDE_TABLA);
        });
    }

    /**
     * Ajusta la altura de la tabla a sus filas: con 3 filas, mide 3 filas (sin hueco vacío debajo)
     * y, con más de {@link #MAX_FILAS_TABLA}, se queda en ese número y aparece su barra de desplazamiento.
     * Sin filas se reserva una, para el texto de «no hay nada». La altura es exacta porque la
     * cabecera (-fx-size) y las filas (fixedCellSize) miden un número fijo de em: crecen con la letra.
     * Mínimo, preferido y máximo son iguales: así ningún contenedor la estira ni la encoge.
     */
    public static void ajustarAltura(TableView<Compra> tabla, int filas) {
        tabla.setFixedCellSize(Math.round(ALTO_FILA_EM * EscalaTexto.tamano()));
        double alto = altoTabla(filas);
        tabla.setMinHeight(alto);
        tabla.setPrefHeight(alto);
        tabla.setMaxHeight(alto);
    }

    /**
     * Alto de una tabla con ese número de filas y la letra actual: cabecera, filas visibles (de 1 a
     * {@link #MAX_FILAS_TABLA}) y borde. Con la letra de 14 px y 3 filas: 37 + 3 × 38 + 2 = 153 px.
     */
    public static double altoTabla(int filas) {
        double letra = EscalaTexto.tamano();
        int visibles = Math.max(1, Math.min(filas, MAX_FILAS_TABLA));
        return Math.round(ALTO_CABECERA_EM * letra) + visibles * Math.round(ALTO_FILA_EM * letra) + BORDE_TABLA;
    }

    /**
     * Hace que una celda de la fila de totales mida lo mismo que la suma de unas columnas de la
     * tabla (las ocultas cuentan 0): así los totales quedan justo debajo de su columna.
     */
    public static void alinearConColumnas(Region celda, List<? extends TableColumn<?, ?>> columnas) {
        List<Observable> dependencias = new ArrayList<>();
        for (TableColumn<?, ?> col : columnas) {
            dependencias.add(col.widthProperty());
            dependencias.add(col.visibleProperty());
        }
        DoubleBinding ancho = Bindings.createDoubleBinding(
                () -> columnas.stream().filter(TableColumn::isVisible).mapToDouble(TableColumn::getWidth).sum(),
                dependencias.toArray(Observable[]::new));
        celda.minWidthProperty().bind(ancho);
        celda.prefWidthProperty().bind(ancho);
        celda.maxWidthProperty().bind(ancho);
    }

    /**
     * Reparte el ancho de la tabla entre sus columnas: cada una recibe su minWidth (puesto en
     * el FXML para que nada se corte con «…») y lo que sobra se reparte según los porcentajes.
     * Se vuelve a repartir cuando cambia el ancho de la tabla, se oculta alguna columna o
     * cambia el tamaño de la letra: los mínimos del FXML están medidos con letra de 14 px y,
     * con la tabla en pantalla, se multiplican por {@link EscalaTexto#factor()}.
     */
    public static void anchosColumnas(TableView<Compra> tabla, List<TableColumn<Compra, ?>> columnas,
                                      double... porcentajes) {
        for (TableColumn<Compra, ?> col : columnas) {
            col.setReorderable(false);
            col.setResizable(false);
            col.getProperties().put(MINIMO_DISENO, col.getMinWidth());
            col.visibleProperty().addListener((obs, antes, ahora) -> repartirAnchos(tabla, columnas, porcentajes));
        }
        tabla.widthProperty().addListener((obs, antes, ahora) -> repartirAnchos(tabla, columnas, porcentajes));
        // El tamaño de letra es global: se escucha con un listener «débil» para que las tablas de las
        // pantallas ya cerradas se puedan liberar. La tabla guarda la referencia fuerte mientras exista.
        InvalidationListener alCambiarLetra = obs -> {
            repartirAnchos(tabla, columnas, porcentajes);
            ajustarAltura(tabla, tabla.getItems().size());
        };
        tabla.getProperties().put("alCambiarLetra", alCambiarLetra);
        EscalaTexto.tamanoProperty().addListener(new WeakInvalidationListener(alCambiarLetra));
        repartirAnchos(tabla, columnas, porcentajes);
    }

    // ancho de cada columna = su mínimo + su porcentaje del sitio libre (repartido entre las visibles)
    private static void repartirAnchos(TableView<Compra> tabla, List<TableColumn<Compra, ?>> columnas,
                                       double[] porcentajes) {
        double factor = tabla.getScene() == null ? 1 : EscalaTexto.factor();
        for (TableColumn<Compra, ?> col : columnas) {
            col.setMinWidth((double) col.getProperties().get(MINIMO_DISENO) * factor);
        }
        double ocupado = ANCHO_BARRA_TABLA;
        for (TableColumn<Compra, ?> col : tabla.getColumns()) {
            if (!columnas.contains(col)) {
                ocupado += col.getPrefWidth();            // columnas fijas, como la de eliminar
            }
        }
        double porcentajeVisible = 0;
        for (int i = 0; i < columnas.size(); i++) {
            if (columnas.get(i).isVisible()) {
                ocupado += columnas.get(i).getMinWidth();
                porcentajeVisible += porcentajes[i];
            }
        }
        if (porcentajeVisible == 0) {
            return;
        }
        double libre = Math.max(0, tabla.getWidth() - ocupado);
        for (int i = 0; i < columnas.size(); i++) {
            TableColumn<Compra, ?> col = columnas.get(i);
            col.setPrefWidth(col.getMinWidth() + libre * porcentajes[i] / porcentajeVisible);
        }
    }

    /**
     * Columna de texto que enseña el texto completo al pasar el ratón (Tooltip).
     * Para nombres de producto muy largos que, con la ventana estrecha, no caben en la celda.
     */
    public static void textoConAyuda(TableColumn<Compra, String> columna) {
        columna.setCellFactory(c -> new TableCell<>() {
            private final Tooltip ayuda = new Tooltip();
            @Override protected void updateItem(String texto, boolean vacia) {
                super.updateItem(texto, vacia);
                setText(vacia ? null : texto);
                // el nombre completo y, si tiene, el motivo (la ayuda de la celda tapa la de la fila)
                Compra compra = vacia ? null : getTableRow().getItem();
                String motivo = compra == null ? null : textoMotivo(compra);
                ayuda.setText(motivo == null ? texto : texto + "\n" + motivo);
                setTooltip(vacia || texto == null || texto.isEmpty() ? null : ayuda);
            }
        });
    }

    /**
     * Columna Precio: el valor es el número (así ordena de verdad: 9 € antes que 10 €), se enseña como
     * «89,99 €» alineado a la derecha ({@code .col-numero}) y, si no cabe, con «…» y el valor completo
     * en la ayuda.
     */
    public static void columnaEuros(TableColumn<Compra, Double> columna) {
        columna.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPrecio()));
        columna.getStyleClass().add("col-numero");
        columna.setCellFactory(c -> celdaNumero(Formato::euros));
    }

    /** Columna Tiempo: el valor son los minutos (ordena de verdad) y se enseña «10 h 23 min», a la derecha. */
    public static void columnaTiempo(TableColumn<Compra, Long> columna) {
        columna.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getMinutosTrabajo()));
        columna.getStyleClass().add("col-numero");
        columna.setCellFactory(c -> celdaNumero(Formato::tiempo));
    }

    // Celda de una cifra: el texto formateado y, si se recorta, el completo en la ayuda
    private static <T> TableCell<Compra, T> celdaNumero(Function<T, String> formato) {
        return new TableCell<>() {
            private final Tooltip ayuda = new Tooltip();
            @Override protected void updateItem(T valor, boolean vacia) {
                super.updateItem(valor, vacia);
                String texto = vacia || valor == null ? null : formato.apply(valor);
                setText(texto);
                ayuda.setText(texto);
                setTooltip(texto == null ? null : ayuda);
            }
        };
    }

    /**
     * Pone las filas en la tabla de forma que se puedan ordenar pulsando las cabeceras: una SortedList
     * que sigue el orden que elige la persona y que se mantiene al recargar.
     */
    public static void ponerFilas(TableView<Compra> tabla, List<Compra> filas) {
        SortedList<Compra> ordenadas =
                new SortedList<>(FXCollections.observableArrayList(filas));
        ordenadas.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenadas);
    }

    /** El orden con el que se abre la tabla (la persona lo puede cambiar pulsando otra cabecera). */
    public static void ordenarPor(TableView<Compra> tabla, TableColumn<Compra, ?> columna, TableColumn.SortType tipo) {
        columna.setSortType(tipo);
        tabla.getSortOrder().setAll(List.of(columna));
    }

    /**
     * Filas de la tabla con la ayuda del motivo de la compra («Motivo: Me apetece») al pasar el ratón,
     * si lo tiene.
     */
    public static void filasConMotivo(TableView<Compra> tabla) {
        tabla.setRowFactory(t -> new TableRow<>() {
            private final Tooltip ayuda = new Tooltip();
            @Override protected void updateItem(Compra compra, boolean vacia) {
                super.updateItem(compra, vacia);
                String texto = vacia || compra == null ? null : textoMotivo(compra);
                ayuda.setText(texto);
                setTooltip(texto == null ? null : ayuda);
            }
        });
    }

    /** «Motivo: Me apetece», o null si la compra no tiene motivo. */
    public static String textoMotivo(Compra compra) {
        return compra.getNombreMotivo() == null ? null : "Motivo: " + compra.getNombreMotivo();
    }

    /**
     * Convierte una columna en la columna de eliminar: en cada fila, un botón con una «×»
     * que se puede usar con el ratón o con el teclado (Tab hasta el botón y Espacio).
     * Al pulsarlo llama a {@code alEliminar} con la compra DE ESA FILA (aunque no sea la seleccionada).
     */
    public static void columnaEliminar(TableColumn<Compra, Void> columna, Consumer<Compra> alEliminar) {
        columna.setText("");
        columna.setSortable(false);
        columna.setReorderable(false);
        columna.setResizable(false);
        columna.setMinWidth(ANCHO_COLUMNA_ELIMINAR);
        columna.setPrefWidth(ANCHO_COLUMNA_ELIMINAR);
        columna.setMaxWidth(ANCHO_COLUMNA_ELIMINAR);
        columna.getStyleClass().add("col-eliminar");
        columna.setCellFactory(c -> new CeldaEliminar(alEliminar));
        // Atajo de la «×»: Supr con una fila elegida y el foco en la tabla. Las columnas del FXML ya
        // tienen su tabla al llegar aquí; si no, se espera a que la tengan
        if (columna.getTableView() != null) {
            suprElimina(columna.getTableView(), alEliminar);
        } else {
            columna.tableViewProperty().addListener((obs, antes, tabla) -> {
                if (tabla != null) suprElimina(tabla, alEliminar);
            });
        }
    }

    private static void suprElimina(TableView<Compra> tabla, Consumer<Compra> alEliminar) {
        tabla.addEventHandler(KeyEvent.KEY_PRESSED, tecla -> {
            Compra elegida = tabla.getSelectionModel().getSelectedItem();
            if (tecla.getCode() == KeyCode.DELETE && elegida != null) {
                alEliminar.accept(elegida);
                tecla.consume();
            }
        });
    }

    // Celda con el botón de la «×»: texto de ayuda «Eliminar» y, para el lector de pantalla, qué fila borra
    private static class CeldaEliminar extends TableCell<Compra, Void> {

        private final Button boton = new Button();

        CeldaEliminar(Consumer<Compra> alEliminar) {
            boton.setGraphic(Iconos.aspa());
            boton.getStyleClass().setAll("boton-fila-eliminar");
            boton.setTooltip(new Tooltip("Eliminar (Supr)"));
            boton.setAccessibleText("Eliminar");
            boton.setOnAction(evento -> {
                Compra fila = compraDeLaFila();
                if (fila != null) alEliminar.accept(fila);
            });
        }

        @Override protected void updateItem(Void nada, boolean vacia) {
            super.updateItem(nada, vacia);
            Compra fila = vacia ? null : compraDeLaFila();
            if (fila == null) {
                setGraphic(null);
            } else {
                boton.setAccessibleText("Eliminar «" + fila.getNombre() + "»");
                setGraphic(boton);
            }
        }

        private Compra compraDeLaFila() {
            return getTableRow() == null ? null : getTableRow().getItem();
        }
    }
}
